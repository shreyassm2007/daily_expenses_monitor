package exception;

/**
 * Thrown when authentication fails or session is missing/expired (HTTP 401 Unauthorized).
 */
public class AuthenticationException extends ExpenseMonitorException {

    public AuthenticationException(String message) {
        super(message, 401);
    }
}
