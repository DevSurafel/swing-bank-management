package bms.core;

import bms.core.Models.AdditionalDetails;
import bms.core.Models.IssuedCard;
import bms.core.Models.LoginResult;
import bms.core.Models.PersonalDetails;
import bms.core.Models.Transaction;
import bms.db.ConnectionProvider;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * All database work for the app. Every query is a {@link PreparedStatement}; money movements
 * run inside a transaction that locks the card's login row, so a balance check and the
 * withdrawal that follows cannot interleave with another withdrawal on the same card.
 */
public class BankService {

    /** Wrong PIN attempts allowed before a card is locked. */
    public static final int MAX_FAILED_ATTEMPTS = 3;

    public static final String DEPOSIT = "Deposit";
    public static final String WITHDRAWAL = "Withdrawal";

    private final ConnectionProvider db;
    private final PinHasher hasher;

    public BankService(ConnectionProvider db) {
        this(db, new PinHasher());
    }

    public BankService(ConnectionProvider db, PinHasher hasher) {
        this.db = db;
        this.hasher = hasher;
    }

    // ---------------------------------------------------------------- account opening

    public void savePersonalDetails(PersonalDetails p) throws SQLException {
        if (Validation.isBlank(p.name()) || Validation.isBlank(p.fatherName())
                || Validation.isBlank(p.address()) || Validation.isBlank(p.city())
                || Validation.isBlank(p.state()) || p.gender() == null || p.maritalStatus() == null) {
            throw new ValidationException("Please fill in all the required fields.");
        }
        if (!Validation.isAdult(p.dob(), LocalDate.now())) {
            throw new ValidationException("Please choose a valid date of birth (18 years or older).");
        }
        if (!Validation.isValidEmail(p.email())) {
            throw new ValidationException("Please enter a valid email address.");
        }
        if (!Validation.isValidPostalCode(p.postalCode())) {
            throw new ValidationException("Pin code must be 4 to 10 digits.");
        }
        String sql = "INSERT INTO signup (formno, name, father_name, dob, gender, email, marital, "
                + "address, city, pincode, state) VALUES (?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, p.formNo());
            ps.setString(2, p.name().trim());
            ps.setString(3, p.fatherName().trim());
            ps.setDate(4, Date.valueOf(p.dob()));
            ps.setString(5, p.gender());
            ps.setString(6, p.email().trim());
            ps.setString(7, p.maritalStatus());
            ps.setString(8, p.address().trim());
            ps.setString(9, p.city().trim());
            ps.setString(10, p.postalCode().trim());
            ps.setString(11, p.state().trim());
            ps.executeUpdate();
        }
    }

    public void saveAdditionalDetails(AdditionalDetails a) throws SQLException {
        if (!Validation.isValidAadhaar(a.aadhaar())) {
            throw new ValidationException("Aadhaar number must be 12 digits.");
        }
        if (!Validation.isValidPanOrEmpty(a.pan())) {
            throw new ValidationException("PAN must look like ABCDE1234F.");
        }
        if (a.seniorCitizen() == null || a.existingAccount() == null) {
            throw new ValidationException("Please answer the Senior Citizen and Existing Account questions.");
        }
        String sql = "INSERT INTO signup2 (formno, religion, category, income, education, occupation, "
                + "pan, aadhar, scitizen, eaccount) VALUES (?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = db.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, a.formNo());
            ps.setString(2, a.religion());
            ps.setString(3, a.category());
            ps.setString(4, a.income());
            ps.setString(5, a.education());
            ps.setString(6, a.occupation());
            ps.setString(7, Validation.isBlank(a.pan()) ? null : a.pan().trim().toUpperCase());
            ps.setString(8, a.aadhaar().replace(" ", ""));
            ps.setString(9, a.seniorCitizen());
            ps.setString(10, a.existingAccount());
            ps.executeUpdate();
        }
    }

    /**
     * Issues a new Luhn-valid card number and random PIN for the form, storing only the PIN hash.
     * The plain PIN is returned once so the UI can show it to the customer.
     */
    public IssuedCard openAccount(String formNo, String accountType, String facilities) throws SQLException {
        if (Validation.isBlank(accountType)) {
            throw new ValidationException("Please select an account type.");
        }
        String pin = CardNumbers.newPin();
        String pinHash = hasher.hash(pin);
        for (int attempt = 0; attempt < 5; attempt++) {
            String card = CardNumbers.newCardNumber();
            try (Connection c = db.getConnection()) {
                c.setAutoCommit(false);
                try (PreparedStatement s3 = c.prepareStatement(
                                "INSERT INTO signup3 (formno, atype, cardno, facility) VALUES (?,?,?,?)");
                        PreparedStatement lg = c.prepareStatement(
                                "INSERT INTO login (cardno, pin_hash) VALUES (?,?)")) {
                    s3.setString(1, formNo);
                    s3.setString(2, accountType);
                    s3.setString(3, card);
                    s3.setString(4, facilities == null ? "" : facilities.trim());
                    s3.executeUpdate();
                    lg.setString(1, card);
                    lg.setString(2, pinHash);
                    lg.executeUpdate();
                    c.commit();
                    return new IssuedCard(card, pin);
                } catch (SQLException e) {
                    c.rollback();
                    if (!isDuplicateKey(e) || !cardExists(c, card)) {
                        throw e;
                    }
                    // card number collision: try another one
                }
            }
        }
        throw new SQLException("Could not generate a unique card number");
    }

    // ---------------------------------------------------------------- authentication

    /** Verifies card + PIN. Locks the card after {@link #MAX_FAILED_ATTEMPTS} wrong PINs. */
    public LoginResult authenticate(String card, String pin) throws SQLException {
        if (card == null || !Validation.isValidPin(pin)) {
            return LoginResult.INVALID;
        }
        card = card.replace(" ", "").replace("-", "");
        try (Connection c = db.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT pin_hash, failed_attempts, locked FROM login WHERE cardno = ? FOR UPDATE")) {
                ps.setString(1, card);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        c.rollback();
                        return LoginResult.INVALID;
                    }
                    if (rs.getBoolean("locked")) {
                        c.rollback();
                        return LoginResult.LOCKED;
                    }
                    boolean ok = hasher.verify(pin, rs.getString("pin_hash"));
                    int failed = ok ? 0 : rs.getInt("failed_attempts") + 1;
                    boolean lock = failed >= MAX_FAILED_ATTEMPTS;
                    try (PreparedStatement up = c.prepareStatement(
                            "UPDATE login SET failed_attempts = ?, locked = ? WHERE cardno = ?")) {
                        up.setInt(1, failed);
                        up.setBoolean(2, lock);
                        up.setString(3, card);
                        up.executeUpdate();
                    }
                    c.commit();
                    if (ok) {
                        return LoginResult.SUCCESS;
                    }
                    return lock ? LoginResult.LOCKED : LoginResult.INVALID;
                }
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Sets a new PIN for a logged-in card. */
    public void changePin(String card, String newPin, String confirmPin) throws SQLException {
        Validation.requireValidPin(newPin);
        if (!newPin.equals(confirmPin)) {
            throw new ValidationException("Entered PINs do not match.");
        }
        try (Connection c = db.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "UPDATE login SET pin_hash = ?, failed_attempts = 0 WHERE cardno = ?")) {
            ps.setString(1, hasher.hash(newPin));
            ps.setString(2, card);
            if (ps.executeUpdate() != 1) {
                throw new ValidationException("Unknown card.");
            }
        }
    }

    // ---------------------------------------------------------------- money

    public void deposit(String card, long amount) throws SQLException {
        requireAmount(amount);
        try (Connection c = db.getConnection()) {
            c.setAutoCommit(false);
            try {
                lockCard(c, card);
                insertTxn(c, card, DEPOSIT, amount);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    /** Withdraws {@code amount}, failing with {@link ValidationException} on insufficient funds. */
    public void withdraw(String card, long amount) throws SQLException {
        requireAmount(amount);
        try (Connection c = db.getConnection()) {
            c.setAutoCommit(false);
            try {
                lockCard(c, card);
                long balance = balance(c, card);
                if (balance < amount) {
                    throw new ValidationException("Insufficient balance. Available: Rs " + balance);
                }
                insertTxn(c, card, WITHDRAWAL, amount);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
    }

    public long balance(String card) throws SQLException {
        try (Connection c = db.getConnection()) {
            return balance(c, card);
        }
    }

    /** The most recent {@code limit} transactions, newest first. */
    public List<Transaction> miniStatement(String card, int limit) throws SQLException {
        List<Transaction> out = new ArrayList<>();
        try (Connection c = db.getConnection();
                PreparedStatement ps = c.prepareStatement(
                        "SELECT txn_date, mode, amount FROM bank WHERE cardno = ? "
                                + "ORDER BY txn_date DESC, id DESC LIMIT ?")) {
            ps.setString(1, card);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    out.add(new Transaction(
                            rs.getTimestamp("txn_date").toLocalDateTime(),
                            rs.getString("mode"),
                            rs.getLong("amount")));
                }
            }
        }
        return out;
    }

    // ---------------------------------------------------------------- helpers

    private static void requireAmount(long amount) {
        if (amount <= 0 || amount > Validation.MAX_TRANSACTION_AMOUNT) {
            throw new ValidationException("Amount must be between 1 and " + Validation.MAX_TRANSACTION_AMOUNT + ".");
        }
    }

    private static void lockCard(Connection c, String card) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT locked FROM login WHERE cardno = ? FOR UPDATE")) {
            ps.setString(1, card);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new ValidationException("Unknown card.");
                }
                if (rs.getBoolean(1)) {
                    throw new ValidationException("This card is locked.");
                }
            }
        }
    }

    private static long balance(Connection c, String card) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COALESCE(SUM(CASE WHEN mode = 'Deposit' THEN amount ELSE -amount END), 0) "
                        + "FROM bank WHERE cardno = ?")) {
            ps.setString(1, card);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private static void insertTxn(Connection c, String card, String mode, long amount) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO bank (cardno, mode, amount) VALUES (?,?,?)")) {
            ps.setString(1, card);
            ps.setString(2, mode);
            ps.setLong(3, amount);
            ps.executeUpdate();
        }
    }

    private static boolean isDuplicateKey(SQLException e) {
        return e instanceof SQLIntegrityConstraintViolationException
                || "23000".equals(e.getSQLState())
                || "23505".equals(e.getSQLState());
    }

    private static boolean cardExists(Connection c, String card) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM signup3 WHERE cardno = ?")) {
            ps.setString(1, card);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
