package bms.core;

/** Thrown when user input or a business rule (for example insufficient balance) fails. */
public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }
}
