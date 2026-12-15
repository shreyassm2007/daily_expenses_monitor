package service;

import dao.BudgetDAO;
import exception.DatabaseException;
import exception.ValidationException;
import model.Budget;

/**
 * Business logic for setting monthly budgets and computing remaining budget status.
 */
public class BudgetService {

    private final BudgetDAO budgetDAO;
    private final ExpenseService expenseService;

    public BudgetService(BudgetDAO budgetDAO, ExpenseService expenseService) {
        this.budgetDAO = budgetDAO;
        this.expenseService = expenseService;
    }

    public BudgetSummary setMonthlyBudget(long userId, int month, int year, double monthlyLimit)
            throws ValidationException, DatabaseException {

        validateMonthYear(month, year);
        if (Double.isNaN(monthlyLimit) || Double.isInfinite(monthlyLimit) || monthlyLimit <= 0) {
            throw new ValidationException("Monthly budget must be greater than zero");
        }

        Budget budget = new Budget(userId, month, year, monthlyLimit);
        budgetDAO.saveOrUpdate(budget);
        return getBudgetSummary(userId, month, year);
    }

    public BudgetSummary getBudgetSummary(long userId, int month, int year)
            throws ValidationException, DatabaseException {

        validateMonthYear(month, year);

        double totalSpent = expenseService.calculateMonthlyTotal(userId, month, year);
        Budget budget = budgetDAO.findByUserAndMonthYear(userId, month, year);

        if (budget == null) {
            return new BudgetSummary(month, year, 0.0, totalSpent, 0.0, false, false, 0.0, 0.0);
        }

        double limit = budget.getMonthlyLimit();
        double remaining = limit - totalSpent;
        boolean exceeded = totalSpent > limit;
        double exceededAmount = exceeded ? (totalSpent - limit) : 0.0;
        double percentageUsed = limit > 0 ? Math.round((totalSpent * 1000.0) / limit) / 10.0 : 0.0;

        return new BudgetSummary(month, year, limit, totalSpent, remaining, true, exceeded, exceededAmount, percentageUsed);
    }

    private void validateMonthYear(int month, int year) throws ValidationException {
        if (month < 1 || month > 12) {
            throw new ValidationException("Month must be between 1 and 12");
        }
        if (year < 2000 || year > 2100) {
            throw new ValidationException("Year must be between 2000 and 2100");
        }
    }

    /**
     * Plain Java value object summarizing a monthly budget vs. actual expenses.
     */
    public static class BudgetSummary {
        private final int month;
        private final int year;
        private final double monthlyBudget;
        private final double totalSpent;
        private final double remainingBudget;
        private final boolean budgetSet;
        private final boolean budgetExceeded;
        private final double exceededAmount;
        private final double percentageUsed;

        public BudgetSummary(int month, int year, double monthlyBudget, double totalSpent,
                             double remainingBudget, boolean budgetSet, boolean budgetExceeded,
                             double exceededAmount, double percentageUsed) {
            this.month = month;
            this.year = year;
            this.monthlyBudget = monthlyBudget;
            this.totalSpent = totalSpent;
            this.remainingBudget = remainingBudget;
            this.budgetSet = budgetSet;
            this.budgetExceeded = budgetExceeded;
            this.exceededAmount = exceededAmount;
            this.percentageUsed = percentageUsed;
        }

        public int getMonth() { return month; }
        public int getYear() { return year; }
        public double getMonthlyBudget() { return monthlyBudget; }
        public double getTotalSpent() { return totalSpent; }
        public double getRemainingBudget() { return remainingBudget; }
        public boolean isBudgetSet() { return budgetSet; }
        public boolean isBudgetExceeded() { return budgetExceeded; }
        public double getExceededAmount() { return exceededAmount; }
        public double getPercentageUsed() { return percentageUsed; }
    }
}
