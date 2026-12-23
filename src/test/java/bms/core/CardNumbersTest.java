package bms.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Test;

class CardNumbersTest {

    @RepeatedTest(50)
    void generatedCardsAreSixteenDigitsWithPrefixAndValidLuhn() {
        String card = CardNumbers.newCardNumber();
        assertEquals(16, card.length());
        assertTrue(card.startsWith(CardNumbers.ISSUER_PREFIX));
        assertTrue(Validation.isValidCardNumber(card), card);
    }

    @Test
    void luhnKnownValues() {
        assertTrue(CardNumbers.luhnValid("4111111111111111"));
        assertTrue(CardNumbers.luhnValid("79927398713"));
        assertFalse(CardNumbers.luhnValid("4111111111111112"));
        assertFalse(CardNumbers.luhnValid("abc"));
    }

    @RepeatedTest(20)
    void pinsAndFormNumbersHaveFixedLength() {
        assertTrue(Validation.isValidPin(CardNumbers.newPin()));
        assertEquals(6, CardNumbers.newFormNumber().length());
    }

    @Test
    void maskKeepsLastFourDigits() {
        assertEquals("XXXX-XXXX-XXXX-1111", CardNumbers.mask("4111111111111111"));
    }
}
