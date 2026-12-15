package service;

import dao.ExpenseDAO;
import exception.DatabaseException;
import exception.ResourceNotFoundException;
import exception.ValidationException;
import model.Expense;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Business logic for adding, viewing, searching, updating, deleting, and totaling expenses.
 * Implements ExpenseCalculator (Abstraction) and uses method overloading (Polymorphism).
 */
public class ExpenseService implements ExpenseCalculator {

    private final ExpenseDAO expenseDAO;

    public ExpenseService(ExpenseDAO expenseDAO) {
        this.expenseDAO = expenseDAO;
    }

    public Expense addExpense(long userId, double amount, String category, String expenseDate,
                              String description, String paymentMethod)
            throws ValidationException, DatabaseException {

        validateExpenseFields(amount, category, expenseDate, description, paymentMethod);
        Expense expense = new Expense(
                userId,
                amount,
                category.trim(),
                expenseDate.trim(),
                description.trim(),
                paymentMethod.trim()
        );
        return expenseDAO.save(expense);
    }

    public List<Expense> getAllExpenses(long userId) throws DatabaseException {
        return expenseDAO.findAllByUserId(userId);
    }

    public List<Expense> getRecentExpenses(long userId, int limit) throws DatabaseException {
        return expenseDAO.findRecentByUserId(userId, limit);
    }

    // Overloaded searchExpenses: search by keyword only
    public List<Expense> searchExpenses(long userId, String keyword) throws ValidationException, DatabaseException {
        return searchExpenses(userId, null, null, null, keyword);
    }

    // Overloaded searchExpenses: search with category, date range, and keyword filters
    public List<Expense> searchExpenses(long userId, String category, String startDate, String endDate, String keyword)
            throws ValidationException, DatabaseException {

        String cleanCategory = normalizeBlank(category);
        if (cleanCategory != null && !Expense.isValidCategory(cleanCategory)) {
            throw new ValidationException("Invalid category: " + cleanCategory);
        }

        String cleanStart = normalizeBlank(startDate);
        String cleanEnd = normalizeBlank(endDate);
        if (cleanStart != null) validateDate(cleanStart, "Start date");
        if (cleanEnd != null) validateDate(cleanEnd, "End date");

        if (cleanStart != null && cleanEnd != null && LocalDate.parse(cleanStart).isAfter(LocalDate.parse(cleanEnd))) {
            throw new ValidationException("Start date cannot be after end date");
        }

        return expenseDAO.searchExpenses(userId, cleanCategory, cleanStart, cleanEnd, normalizeBlank(keyword));
    }

    public Expense updateExpense(long userId, long expenseId, double amount, String category,
                                 String expenseDate, String description, String paymentMethod)
            throws ValidationException, ResourceNotFoundException, DatabaseException {

        validateExpenseFields(amount, category, expenseDate, description, paymentMethod);

        Expense existing = expenseDAO.findByIdAndUserId(expenseId, userId);
        if (existing == null) {
            throw new ResourceNotFoundException("Expense not found");
        }

        existing.setAmount(amount);
        existing.setCategory(category.trim());
        existing.setExpenseDate(expenseDate.trim());
        existing.setDescription(description.trim());
        existing.setPaymentMethod(paymentMethod.trim());

        boolean updated = expenseDAO.update(existing);
        if (!updated) {
            throw new ResourceNotFoundException("Expense not found");
        }
        return existing;
    }

    public void deleteExpense(long userId, long expenseId)
            throws ResourceNotFoundException, DatabaseException {

        boolean deleted = expenseDAO.delete(expenseId, userId);
        if (!deleted) {
            throw new ResourceNotFoundException("Expense not found");
        }
    }

    public int countTransactions(long userId) throws DatabaseException {
        return expenseDAO.countByUserId(userId);
    }

    @Override
    public double calculateDailyTotal(long userId) throws DatabaseException {
        String today = LocalDate.now().toString();
        return expenseDAO.sumAmountByDateRange(userId, today, today);
    }

    @Override
    public double calculateMonthlyTotal(long userId, int month, int year) throws ValidationException, DatabaseException {
        if (month < 1 || month > 12) {
            throw new ValidationException("Month must be between 1 and 12");
        }
        if (year < 2000 || year > 2100) {
            throw new ValidationException("Year must be between 2000 and 2100");
        }
        YearMonth ym = YearMonth.of(year, month);
        return expenseDAO.sumAmountByDateRange(userId, ym.atDay(1).toString(), ym.atEndOfMonth().toString());
    }

    // Overloaded calculateTotal: sums expenses for a custom date range
    public double calculateTotal(long userId, String startDate, String endDate) throws DatabaseException {
        return expenseDAO.sumAmountByDateRange(userId, startDate, endDate);
    }

    // Overloaded calculateTotal: sums an in-memory List<Expense> using a loop
    @Override
    public double calculateTotal(List<Expense> expenses) {
        double total = 0.0;
        if (expenses != null) {
            for (Expense expense : expenses) {
                total += expense.getAmount();
            }
        }
        return total;
    }

    private void validateExpenseFields(double amount, String category, String expenseDate,
                                       String description, String paymentMethod) throws ValidationException {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new ValidationException("Expense amount must be greater than zero");
        }
        if (!Expense.isValidCategory(category)) {
            throw new ValidationException("Category must be one of: " + String.join(", ", Expense.ALLOWED_CATEGORIES));
        }
        validateDate(expenseDate, "Expense date");

        if (description == null || description.trim().isEmpty()) {
            throw new ValidationException("Description is required");
        }
        if (description.trim().length() > 255) {
            throw new ValidationException("Description must not exceed 255 characters");
        }
        if (paymentMethod == null || paymentMethod.trim().isEmpty()) {
            throw new ValidationException("Payment method is required");
        }
    }

    private void validateDate(String dateStr, String label) throws ValidationException {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            throw new ValidationException(label + " is required");
        }
        try {
            LocalDate.parse(dateStr.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException(label + " must be in YYYY-MM-DD format");
        }
    }

    private String normalizeBlank(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        return value.trim();
    }
}
