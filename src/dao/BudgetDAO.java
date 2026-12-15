package dao;

import exception.DatabaseException;
import model.Budget;

/**
 * Data Access Object interface for Budget operations.
 */
public interface BudgetDAO {

    Budget saveOrUpdate(Budget budget) throws DatabaseException;

    Budget findByUserAndMonthYear(long userId, int month, int year) throws DatabaseException;
}
