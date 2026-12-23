package bms.core;

import static org.junit.jupiter.api.Assertions.*;

import bms.core.Models.AdditionalDetails;
import bms.core.Models.IssuedCard;
import bms.core.Models.LoginResult;
import bms.core.Models.PersonalDetails;
import bms.db.Database;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * End-to-end check against a real MySQL database that already has schema.sql loaded.
 * Skipped unless BMS_IT_DB_URL is set, for example:
 *
 * <pre>
 * BMS_IT_DB_URL=jdbc:mysql://localhost:3306/bms BMS_IT_DB_USER=bms_app BMS_IT_DB_PASSWORD=... mvn verify
 * </pre>
 */
@EnabledIfEnvironmentVariable(named = "BMS_IT_DB_URL", matches = ".+")
class MySqlIntegrationTest {

    @Test
    void fullCustomerJourneyOnMySql() throws Exception {
        Database db = new Database(System.getenv("BMS_IT_DB_URL"),
                System.getenv().getOrDefault("BMS_IT_DB_USER", "root"),
                System.getenv().getOrDefault("BMS_IT_DB_PASSWORD", ""));
        BankService service = new BankService(db, new PinHasher(1_000));
        String formNo = CardNumbers.newFormNumber();

        service.savePersonalDetails(new PersonalDetails(formNo, "Integration Test", "Father Name",
                LocalDate.of(1995, 1, 1), "Female", "it@example.com", "Married", "Street 1",
                "City", "1000", "State"));
        service.saveAdditionalDetails(new AdditionalDetails(formNo, "Other", "General", "Null",
                "Graduate", "Student", "", "123456789012", "No", "Yes"));
        IssuedCard card = service.openAccount(formNo, "Current Account", "ATM Card");

        assertEquals(LoginResult.SUCCESS, service.authenticate(card.cardNumber(), card.pin()));
        service.deposit(card.cardNumber(), 2_500);
        service.withdraw(card.cardNumber(), 500);
        assertEquals(2_000, service.balance(card.cardNumber()));
        assertThrows(ValidationException.class, () -> service.withdraw(card.cardNumber(), 2_001));
        assertEquals(2, service.miniStatement(card.cardNumber(), 10).size());
    }
}
