package bms.core;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Plain data records passed between the Swing screens and {@link BankService}. */
public final class Models {

    private Models() {
    }

    /** Page 1 of the application form. */
    public record PersonalDetails(
            String formNo,
            String name,
            String fatherName,
            LocalDate dob,
            String gender,
            String email,
            String maritalStatus,
            String address,
            String city,
            String postalCode,
            String state) {
    }

    /** Page 2 of the application form. */
    public record AdditionalDetails(
            String formNo,
            String religion,
            String category,
            String income,
            String education,
            String occupation,
            String pan,
            String aadhaar,
            String seniorCitizen,
            String existingAccount) {
    }

    /** Card number and one-time display PIN returned when an account is opened. */
    public record IssuedCard(String cardNumber, String pin) {
    }

    /** One row of the ledger. */
    public record Transaction(LocalDateTime date, String mode, long amount) {
    }

    /** Outcome of a login attempt. */
    public enum LoginResult {
        SUCCESS,
        INVALID,
        LOCKED
    }
}
