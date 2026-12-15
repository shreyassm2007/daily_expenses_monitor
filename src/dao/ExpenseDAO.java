package dao;

import exception.DatabaseException;
import model.Expense;

import java.util.List;
import java.util.Map;

/**
 * Data Access Object interface for Expense CRUD, search, and aggregation queries.
 */
public interface ExpenseDAO {

    Expense save(Expense expense) throws DatabaseException;

    Expense findByIdAndUserId(long id, long userId) throws DatabaseException;

    List<Expense> findAllByUserId(long userId) throws DatabaseException;

    List<Expense> findRecentByUserId(long userId, int limit) throws DatabaseException;

    List<Expense> searchExpenses(long userId, String category, String startDate, String endDate, String keyword)
            throws DatabaseException;

    boolean update(Expense expense) throws DatabaseException;

    boolean delete(long id, long userId) throws DatabaseException;

    double sumAmountByDateRange(long userId, String startDate, String endDate) throws DatabaseException;

    int countByUserId(long userId) throws DatabaseException;

    Map<String, Double> sumByCategoryInDateRange(long userId, String startDate, String endDate)
            throws DatabaseException;

    Map<String, Double> sumByDateInRange(long userId, String startDate, String endDate)
            throws DatabaseException;
}
