package bms.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PinHasherTest {

    private final PinHasher hasher = new PinHasher(1_000);

    @Test
    void hashIsSaltedAndNeverContainsThePin() {
        String a = hasher.hash("4821");
        String b = hasher.hash("4821");
        assertNotEquals(a, b, "same PIN must give different hashes (random salt)");
        assertFalse(a.contains("4821"));
        assertTrue(a.startsWith("pbkdf2$1000$"));
    }

    @Test
    void verifyAcceptsCorrectPinOnly() {
        String stored = hasher.hash("0007");
        assertTrue(hasher.verify("0007", stored));
        assertFalse(hasher.verify("0008", stored));
        assertFalse(hasher.verify(null, stored));
    }

    @Test
    void verifyRejectsMalformedOrLegacyPlainTextValues() {
        assertFalse(hasher.verify("1234", "1234"));
        assertFalse(hasher.verify("1234", "pbkdf2$x$y$z"));
        assertFalse(hasher.verify("1234", null));
    }

    @Test
    void verifyUsesIterationsStoredInTheHash() {
        String stored = new PinHasher(2_000).hash("5555");
        assertTrue(hasher.verify("5555", stored));
    }

    @Test
    void hashRejectsInvalidPins() {
        assertThrows(ValidationException.class, () -> hasher.hash("123"));
        assertThrows(ValidationException.class, () -> hasher.hash("12a4"));
        assertThrows(ValidationException.class, () -> hasher.hash(null));
    }
}
