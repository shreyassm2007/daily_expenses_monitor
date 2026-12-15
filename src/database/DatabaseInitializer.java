package database;

import exception.DatabaseException;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Ensures the required MySQL tables exist in 'expense_monitor' without inserting any demo data.
 */
public class DatabaseInitializer {

    private DatabaseInitializer() {
    }

    public static void ensureSchemaExists() throws DatabaseException {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement()) {

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS users (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        full_name VARCHAR(100) NOT NULL,
                        username VARCHAR(50) NOT NULL UNIQUE,
                        email VARCHAR(120) NOT NULL UNIQUE,
                        password VARCHAR(255) NOT NULL,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS expenses (
                        expense_id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        user_id BIGINT NOT NULL,
                        amount DECIMAL(10, 2) NOT NULL CHECK (amount > 0),
                        category VARCHAR(50) NOT NULL,
                        description VARCHAR(255) NOT NULL,
                        expense_date DATE NOT NULL,
                        payment_method VARCHAR(50) NOT NULL,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS budgets (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        user_id BIGINT NOT NULL,
                        budget_month INT NOT NULL CHECK (budget_month BETWEEN 1 AND 12),
                        budget_year INT NOT NULL CHECK (budget_year >= 2000),
                        monthly_limit DECIMAL(10, 2) NOT NULL CHECK (monthly_limit > 0),
                        updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                        UNIQUE (user_id, budget_month, budget_year)
                    )
                    """);
        } catch (SQLException e) {
            throw new DatabaseException("Failed to verify MySQL schema: " + e.getMessage(), e);
        }
    }
}
