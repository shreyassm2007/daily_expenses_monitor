package dao;

import database.DatabaseConnection;
import exception.DatabaseException;
import model.Budget;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * JDBC implementation of BudgetDAO using PreparedStatement.
 */
public class BudgetDAOImpl implements BudgetDAO {

    @Override
    public Budget saveOrUpdate(Budget budget) throws DatabaseException {
        Budget existing = findByUserAndMonthYear(
                budget.getUserId(),
                budget.getBudgetMonth(),
                budget.getBudgetYear()
        );

        if (existing != null) {
            String updateSql = "UPDATE budgets SET monthly_limit = ? WHERE id = ?";
            try (Connection conn = DatabaseConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(updateSql)) {

                ps.setDouble(1, budget.getMonthlyLimit());
                ps.setLong(2, existing.getId());
                ps.executeUpdate();
                budget.setId(existing.getId());
                return budget;
            } catch (SQLException e) {
                throw new DatabaseException("Failed to update monthly budget", e);
            }
        }

        String insertSql = "INSERT INTO budgets (user_id, budget_month, budget_year, monthly_limit) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, budget.getUserId());
            ps.setInt(2, budget.getBudgetMonth());
            ps.setInt(3, budget.getBudgetYear());
            ps.setDouble(4, budget.getMonthlyLimit());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    budget.setId(keys.getLong(1));
                }
            }
            return budget;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save monthly budget", e);
        }
    }

    @Override
    public Budget findByUserAndMonthYear(long userId, int month, int year) throws DatabaseException {
        String sql = "SELECT id, user_id, budget_month, budget_year, monthly_limit, updated_at "
                + "FROM budgets WHERE user_id = ? AND budget_month = ? AND budget_year = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, userId);
            ps.setInt(2, month);
            ps.setInt(3, year);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return new Budget(
                            rs.getLong("id"),
                            rs.getLong("user_id"),
                            rs.getInt("budget_month"),
                            rs.getInt("budget_year"),
                            rs.getDouble("monthly_limit"),
                            rs.getString("updated_at")
                    );
                }
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch monthly budget", e);
        }
    }
}
