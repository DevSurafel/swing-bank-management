package bms.core;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ValidationTest {

    @Test
    void parsesValidAmounts() {
        assertEquals(500, Validation.parseAmount("500"));
        assertEquals(1500, Validation.parseAmount(" 1,500 "));
        assertEquals(Validation.MAX_TRANSACTION_AMOUNT, Validation.parseAmount("1000000"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "0", "-5", "12.50", "abc", "1e3", "1000001", "99999999999999",
            "1'; DROP TABLE bank; --"})
    void rejectsBadAmounts(String raw) {
        assertThrows(ValidationException.class, () -> Validation.parseAmount(raw));
    }

    @Test
    void rejectsNullAmount() {
        assertThrows(ValidationException.class, () -> Validation.parseAmount(null));
    }

    @Test
    void pinMustBeFourDigits() {
        assertTrue(Validation.isValidPin("0000"));
        assertFalse(Validation.isValidPin("12345"));
        assertFalse(Validation.isValidPin("12 4"));
        assertFalse(Validation.isValidPin(null));
    }

    @Test
    void emailPanAadhaarAndPostalCode() {
        assertTrue(Validation.isValidEmail("someone@example.com"));
        assertFalse(Validation.isValidEmail("someone@"));
        assertTrue(Validation.isValidPanOrEmpty(""));
        assertTrue(Validation.isValidPanOrEmpty("abcde1234f"));
        assertFalse(Validation.isValidPanOrEmpty("ABCDE12345"));
        assertTrue(Validation.isValidAadhaar("1234 5678 9012"));
        assertFalse(Validation.isValidAadhaar("12345"));
        assertTrue(Validation.isValidPostalCode("360003"));
        assertFalse(Validation.isValidPostalCode("36A003"));
    }

    @Test
    void applicantMustBeAdult() {
        LocalDate today = LocalDate.of(2026, 12, 23);
        assertTrue(Validation.isAdult(LocalDate.of(2008, 12, 23), today));
        assertFalse(Validation.isAdult(LocalDate.of(2008, 12, 24), today));
        assertFalse(Validation.isAdult(LocalDate.of(2030, 1, 1), today));
        assertFalse(Validation.isAdult(null, today));
    }
}
