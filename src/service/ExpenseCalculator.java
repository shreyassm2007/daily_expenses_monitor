package service;

import exception.ExpenseMonitorException;
import model.Expense;

import java.util.List;

/**
 * Interface defining expense calculation methods (Abstraction).
 */
public interface ExpenseCalculator {

    double calculateDailyTotal(long userId) throws ExpenseMonitorException;

    double calculateMonthlyTotal(long userId, int month, int year) throws ExpenseMonitorException;

    double calculateTotal(List<Expense> expenses);
}
