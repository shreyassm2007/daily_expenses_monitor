package exception;

/**
 * Base custom exception class for the Daily Expense Monitor application.
 * Demonstrates Inheritance and Exception Handling in Core Java.
 */
public class ExpenseMonitorException extends Exception {

    private final int statusCode;

    public ExpenseMonitorException(String message, int statusCode) {
        super(message);
        this.statusCode = statusCode;
    }

    public ExpenseMonitorException(String message, int statusCode, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
    }

    public int getStatusCode() {
        return statusCode;
    }
}
