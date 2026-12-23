package bms.core;

import java.time.LocalDate;
import java.time.Period;
import java.util.regex.Pattern;

/** Input validation shared by the UI and the service layer. Throws {@link ValidationException}. */
public final class Validation {

    /** Largest amount allowed in a single deposit or withdrawal. */
    public static final long MAX_TRANSACTION_AMOUNT = 1_000_000L;

    private static final Pattern PIN = Pattern.compile("\\d{4}");
    private static final Pattern CARD = Pattern.compile("\\d{16}");
    private static final Pattern EMAIL =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern POSTAL_CODE = Pattern.compile("\\d{4,10}");
    private static final Pattern PAN = Pattern.compile("[A-Z]{5}\\d{4}[A-Z]");
    private static final Pattern AADHAAR = Pattern.compile("\\d{12}");

    private Validation() {
    }

    /**
     * Parses a whole-number amount typed by the user. Accepts digits with optional thousands
     * separators ("1,500"), rejects zero, negatives, decimals and anything above
     * {@link #MAX_TRANSACTION_AMOUNT}.
     */
    public static long parseAmount(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException("Please enter an amount.");
        }
        String cleaned = raw.trim().replace(",", "");
        if (!cleaned.matches("\\d{1,13}")) {
            throw new ValidationException("Amount must be a whole positive number.");
        }
        long amount = Long.parseLong(cleaned);
        if (amount <= 0) {
            throw new ValidationException("Amount must be greater than zero.");
        }
        if (amount > MAX_TRANSACTION_AMOUNT) {
            throw new ValidationException("Maximum per transaction is Rs " + MAX_TRANSACTION_AMOUNT + ".");
        }
        return amount;
    }

    public static boolean isValidPin(String pin) {
        return pin != null && PIN.matcher(pin).matches();
    }

    public static void requireValidPin(String pin) {
        if (!isValidPin(pin)) {
            throw new ValidationException("PIN must be exactly 4 digits.");
        }
    }

    /** Card numbers are 16 digits and must pass the Luhn checksum. */
    public static boolean isValidCardNumber(String card) {
        return card != null && CARD.matcher(card).matches() && CardNumbers.luhnValid(card);
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL.matcher(email.trim()).matches();
    }

    public static boolean isValidPostalCode(String code) {
        return code != null && POSTAL_CODE.matcher(code.trim()).matches();
    }

    /** Indian PAN format, for example ABCDE1234F. Empty is allowed (field is optional). */
    public static boolean isValidPanOrEmpty(String pan) {
        return pan == null || pan.isBlank() || PAN.matcher(pan.trim().toUpperCase()).matches();
    }

    /** 12-digit Aadhaar number; spaces are ignored. */
    public static boolean isValidAadhaar(String aadhaar) {
        return aadhaar != null && AADHAAR.matcher(aadhaar.replace(" ", "")).matches();
    }

    /** Account holders must be at least 18 years old and born in the past. */
    public static boolean isAdult(LocalDate dob, LocalDate today) {
        return dob != null && !dob.isAfter(today) && Period.between(dob, today).getYears() >= 18;
    }

    public static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
