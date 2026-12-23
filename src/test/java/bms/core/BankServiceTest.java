package bms.core;

import static org.junit.jupiter.api.Assertions.*;

import bms.core.Models.AdditionalDetails;
import bms.core.Models.IssuedCard;
import bms.core.Models.LoginResult;
import bms.core.Models.PersonalDetails;
import bms.core.Models.Transaction;
import bms.db.ConnectionProvider;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.h2.tools.RunScript;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Runs the real schema.sql and BankService against H2 in MySQL compatibility mode. */
class BankServiceTest {

    private ConnectionProvider db;
    private BankService service;

    @BeforeEach
    void setUp() throws Exception {
        String url = "jdbc:h2:mem:" + UUID.randomUUID() + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        db = () -> DriverManager.getConnection(url, "sa", "");
        try (Connection c = db.getConnection();
                Reader schema = new InputStreamReader(
                        getClass().getResourceAsStream("/db/schema.sql"), StandardCharsets.UTF_8)) {
            RunScript.execute(c, schema);
        }
        service = new BankService(db, new PinHasher(1_000));
    }

    private IssuedCard openAccount(String formNo) throws Exception {
        service.savePersonalDetails(new PersonalDetails(formNo, "Abebe Kebede", "Kebede Alemu",
                LocalDate.of(1999, 5, 1), "Male", "abebe@example.com", "Unmarried",
                "Bole Road", "Addis Ababa", "1000", "Addis Ababa"));
        service.saveAdditionalDetails(new AdditionalDetails(formNo, "Other", "General", "<150000",
                "Graduate", "Salaried", "ABCDE1234F", "123456789012", "No", "No"));
        return service.openAccount(formNo, "Saving Account", "ATM Card, E-Statement");
    }

    @Test
    void openAccountStoresOnlyAHashOfThePin() throws Exception {
        IssuedCard card = openAccount("100001");
        assertTrue(Validation.isValidCardNumber(card.cardNumber()));
        try (Connection c = db.getConnection();
                PreparedStatement ps = c.prepareStatement("SELECT pin_hash FROM login WHERE cardno = ?")) {
            ps.setString(1, card.cardNumber());
            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                String stored = rs.getString(1);
                assertNotEquals(card.pin(), stored);
                assertTrue(stored.startsWith("pbkdf2$"));
            }
        }
    }

    @Test
    void loginSucceedsWithCorrectPinAndLocksAfterThreeFailures() throws Exception {
        IssuedCard card = openAccount("100002");
        String wrong = card.pin().equals("1111") ? "2222" : "1111";

        assertEquals(LoginResult.SUCCESS, service.authenticate(card.cardNumber(), card.pin()));
        assertEquals(LoginResult.INVALID, service.authenticate(card.cardNumber(), wrong));
        assertEquals(LoginResult.INVALID, service.authenticate(card.cardNumber(), wrong));
        assertEquals(LoginResult.LOCKED, service.authenticate(card.cardNumber(), wrong));
        // even the right PIN is refused once locked
        assertEquals(LoginResult.LOCKED, service.authenticate(card.cardNumber(), card.pin()));
        assertEquals(LoginResult.INVALID, service.authenticate("5040930000000000", card.pin()));
    }

    @Test
    void successfulLoginResetsFailureCounter() throws Exception {
        IssuedCard card = openAccount("100003");
        String wrong = card.pin().equals("1111") ? "2222" : "1111";
        service.authenticate(card.cardNumber(), wrong);
        service.authenticate(card.cardNumber(), wrong);
        assertEquals(LoginResult.SUCCESS, service.authenticate(card.cardNumber(), card.pin()));
        assertEquals(LoginResult.INVALID, service.authenticate(card.cardNumber(), wrong));
        assertEquals(LoginResult.SUCCESS, service.authenticate(card.cardNumber(), card.pin()));
    }

    @Test
    void depositWithdrawBalanceAndMiniStatement() throws Exception {
        String card = openAccount("100004").cardNumber();
        service.deposit(card, 5_000);
        service.withdraw(card, 1_200);
        service.deposit(card, 300);
        assertEquals(4_100, service.balance(card));

        ValidationException ex = assertThrows(ValidationException.class, () -> service.withdraw(card, 4_101));
        assertTrue(ex.getMessage().contains("Insufficient"));
        assertEquals(4_100, service.balance(card), "failed withdrawal must not change the balance");

        List<Transaction> stmt = service.miniStatement(card, 10);
        assertEquals(3, stmt.size());
        assertEquals(List.of(300L, 1_200L, 5_000L), stmt.stream().map(Transaction::amount).toList());
        assertEquals(2, service.miniStatement(card, 2).size());
    }

    @Test
    void accountsWithTheSamePinHaveSeparateBalances() throws Exception {
        // The original app keyed transactions by PIN, so two customers with equal PINs shared money.
        String a = openAccount("100005").cardNumber();
        String b = openAccount("100006").cardNumber();
        service.deposit(a, 1_000);
        assertEquals(1_000, service.balance(a));
        assertEquals(0, service.balance(b));
    }

    @Test
    void changePinRequiresMatchingFourDigitPins() throws Exception {
        IssuedCard card = openAccount("100007");
        assertThrows(ValidationException.class, () -> service.changePin(card.cardNumber(), "12", "12"));
        assertThrows(ValidationException.class, () -> service.changePin(card.cardNumber(), "1234", "4321"));
        String newPin = card.pin().equals("9876") ? "6789" : "9876";
        service.changePin(card.cardNumber(), newPin, newPin);
        assertEquals(LoginResult.SUCCESS, service.authenticate(card.cardNumber(), newPin));
        assertEquals(LoginResult.INVALID, service.authenticate(card.cardNumber(), card.pin()));
    }

    @Test
    void sqlInjectionInLoginIsHarmless() throws Exception {
        openAccount("100008");
        assertEquals(LoginResult.INVALID, service.authenticate("' OR '1'='1", "1234"));
        assertEquals(LoginResult.INVALID, service.authenticate("' OR '1'='1' -- ", "' OR '1'='1"));
    }

    @Test
    void invalidSignupInputIsRejected() {
        assertThrows(ValidationException.class, () -> service.savePersonalDetails(new PersonalDetails(
                "100009", "Kid", "Parent", LocalDate.now().minusYears(10), "Male", "kid@example.com",
                "Unmarried", "Addr", "City", "1000", "State")));
        assertThrows(ValidationException.class, () -> service.savePersonalDetails(new PersonalDetails(
                "100009", "Name", "Father", LocalDate.of(1990, 1, 1), "Male", "not-an-email",
                "Unmarried", "Addr", "City", "1000", "State")));
        assertThrows(ValidationException.class, () -> service.openAccount("100009", null, ""));
    }

    @Test
    void amountsOutsideLimitsAreRejected() throws Exception {
        String card = openAccount("100010").cardNumber();
        assertThrows(ValidationException.class, () -> service.deposit(card, 0));
        assertThrows(ValidationException.class, () -> service.deposit(card, -10));
        assertThrows(ValidationException.class, () -> service.deposit(card, Validation.MAX_TRANSACTION_AMOUNT + 1));
        assertThrows(ValidationException.class, () -> service.deposit("0000000000000000", 10));
    }
}
