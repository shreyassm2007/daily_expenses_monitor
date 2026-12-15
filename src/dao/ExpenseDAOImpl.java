package dao;

import database.DatabaseConnection;
import exception.DatabaseException;
import model.Expense;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JDBC implementation of ExpenseDAO.
 * Uses PreparedStatement, try-with-resources, ArrayList, and LinkedHashMap.
 */
public class ExpenseDAOImpl implements ExpenseDAO {

    @Override
    public Expense save(Expense expense) throws DatabaseException {
        String sql = "INSERT INTO expenses (user_id, amount, category, expense_date, description, payment_method) "
                + "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, expense.getUserId());
            ps.setDouble(2, expense.getAmount());
            ps.setString(3, expense.getCategory());
            ps.setDate(4, Date.valueOf(expense.getExpenseDate()));
            ps.setString(5, expense.getDescription());
            ps.setString(6, expense.getPaymentMethod());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    expense.setId(keys.getLong(1));
                }
            }
            return expense;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to insert expense: " + e.getMessage(), e);
        }
    }

    @Override
    public Expense findByIdAndUserId(long id, long userId) throws DatabaseException {
        String sql = "SELECT expense_id, user_id, amount, category, expense_date, description, payment_method, created_at "
                + "FROM expenses WHERE expense_id = ? AND user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, id);
            ps.setLong(2, userId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch expense", e);
        }
    }

    @Override
    public List<Expense> findAllByUserId(long userId) throws DatabaseException {
        return searchExpenses(userId, null, null, null, null);
    }

    @Override
    public List<Expense> findRecentByUserId(long userId, int limit) throws DatabaseException {
        String sql = "SELECT expense_id, user_id, amount, category, expense_date, description, payment_method, created_at "
                + "FROM expenses WHERE user_id = ? ORDER BY expense_date DESC, expense_id DESC LIMIT ?";

        List<Expense> expenses = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, userId);
            ps.setInt(2, limit);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    expenses.add(mapRow(rs));
                }
            }
            return expenses;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch recent expenses", e);
        }
    }

    @Override
    public List<Expense> searchExpenses(long userId, String category, String startDate, String endDate, String keyword)
            throws DatabaseException {

        StringBuilder sql = new StringBuilder(
                "SELECT expense_id, user_id, amount, category, expense_date, description, payment_method, created_at "
                        + "FROM expenses WHERE user_id = ?"
        );
        List<Object> params = new ArrayList<>();
        params.add(userId);

        if (category != null && !category.isBlank()) {
            sql.append(" AND category = ?");
            params.add(category.trim());
        }
        if (startDate != null && !startDate.isBlank()) {
            sql.append(" AND expense_date >= ?");
            params.add(Date.valueOf(startDate.trim()));
        }
        if (endDate != null && !endDate.isBlank()) {
            sql.append(" AND expense_date <= ?");
            params.add(Date.valueOf(endDate.trim()));
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (LOWER(description) LIKE ? OR LOWER(payment_method) LIKE ? OR LOWER(category) LIKE ?)");
            String pattern = "%" + keyword.trim().toLowerCase() + "%";
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }

        sql.append(" ORDER BY expense_date DESC, expense_id DESC");

        List<Expense> expenses = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                Object param = params.get(i);
                if (param instanceof Long l) {
                    ps.setLong(i + 1, l);
                } else if (param instanceof Date d) {
                    ps.setDate(i + 1, d);
                } else {
                    ps.setString(i + 1, String.valueOf(param));
                }
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    expenses.add(mapRow(rs));
                }
            }
            return expenses;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to search expenses", e);
        }
    }

    @Override
    public boolean update(Expense expense) throws DatabaseException {
        String sql = "UPDATE expenses SET amount = ?, category = ?, expense_date = ?, "
                + "description = ?, payment_method = ? WHERE expense_id = ? AND user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDouble(1, expense.getAmount());
            ps.setString(2, expense.getCategory());
            ps.setDate(3, Date.valueOf(expense.getExpenseDate()));
            ps.setString(4, expense.getDescription());
            ps.setString(5, expense.getPaymentMethod());
            ps.setLong(6, expense.getId());
            ps.setLong(7, expense.getUserId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update expense", e);
        }
    }

    @Override
    public boolean delete(long id, long userId) throws DatabaseException {
        String sql = "DELETE FROM expenses WHERE expense_id = ? AND user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, id);
            ps.setLong(2, userId);

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete expense", e);
        }
    }

    @Override
    public double sumAmountByDateRange(long userId, String startDate, String endDate) throws DatabaseException {
        String sql = "SELECT COALESCE(SUM(amount), 0) AS total FROM expenses "
                + "WHERE user_id = ? AND expense_date BETWEEN ? AND ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, userId);
            ps.setDate(2, Date.valueOf(startDate));
            ps.setDate(3, Date.valueOf(endDate));

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("total");
                }
            }
            return 0.0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to calculate total expenses", e);
        }
    }

    @Override
    public int countByUserId(long userId) throws DatabaseException {
        String sql = "SELECT COUNT(*) AS cnt FROM expenses WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("cnt");
                }
            }
            return 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count expenses", e);
        }
    }

    @Override
    public Map<String, Double> sumByCategoryInDateRange(long userId, String startDate, String endDate)
            throws DatabaseException {

        String sql = "SELECT category, COALESCE(SUM(amount), 0) AS total FROM expenses "
                + "WHERE user_id = ? AND expense_date BETWEEN ? AND ? GROUP BY category";

        Map<String, Double> totals = new LinkedHashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, userId);
            ps.setDate(2, Date.valueOf(startDate));
            ps.setDate(3, Date.valueOf(endDate));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    totals.put(rs.getString("category"), rs.getDouble("total"));
                }
            }
            return totals;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to calculate category totals", e);
        }
    }

    @Override
    public Map<String, Double> sumByDateInRange(long userId, String startDate, String endDate)
            throws DatabaseException {

        String sql = "SELECT expense_date, COALESCE(SUM(amount), 0) AS total FROM expenses "
                + "WHERE user_id = ? AND expense_date BETWEEN ? AND ? "
                + "GROUP BY expense_date ORDER BY expense_date ASC";

        Map<String, Double> totals = new LinkedHashMap<>();
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, userId);
            ps.setDate(2, Date.valueOf(startDate));
            ps.setDate(3, Date.valueOf(endDate));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    totals.put(rs.getDate("expense_date").toString(), rs.getDouble("total"));
                }
            }
            return totals;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to calculate daily totals", e);
        }
    }

    private Expense mapRow(ResultSet rs) throws SQLException {
        return new Expense(
                rs.getLong("expense_id"),
                rs.getLong("user_id"),
                rs.getDouble("amount"),
                rs.getString("category"),
                rs.getDate("expense_date").toString(),
                rs.getString("description"),
                rs.getString("payment_method"),
                rs.getString("created_at")
        );
    }
}
