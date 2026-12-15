package exception;

/**
 * Thrown when a JDBC / MySQL database operation fails (HTTP 500 Internal Server Error).
 */
public class DatabaseException extends ExpenseMonitorException {

    public DatabaseException(String message, Throwable cause) {
        super(message, 500, cause);
    }
}
