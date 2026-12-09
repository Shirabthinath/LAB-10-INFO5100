package proof.service;

/**
 * Thrown when a request breaks a business rule (for example "you already sent a pitch for this project").
 * The message is written for the person using the app, so a screen can show it as it is.
 */
public class BusinessRuleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BusinessRuleException(String message) {
        super(message);
    }
}
