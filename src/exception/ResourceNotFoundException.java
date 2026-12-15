package exception;

/**
 * Thrown when a requested record is not found or does not belong to the user (HTTP 404 Not Found).
 */
public class ResourceNotFoundException extends ExpenseMonitorException {

    public ResourceNotFoundException(String message) {
        super(message, 404);
    }
}
