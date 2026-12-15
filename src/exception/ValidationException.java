package exception;

/**
 * Thrown when user input fails validation (HTTP 400 Bad Request).
 */
public class ValidationException extends ExpenseMonitorException {

    public ValidationException(String message) {
        super(message, 400);
    }
}
