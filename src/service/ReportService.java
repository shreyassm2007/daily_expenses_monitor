package service;

import dao.ExpenseDAO;
import exception.DatabaseException;
import exception.ValidationException;
import model.Expense;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generates daily, weekly, monthly, and category-wise expense breakdowns using Java Collections.
 */
public class ReportService {

    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("MMM dd");
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("MMM yyyy");

    private final ExpenseDAO expenseDAO;

    public ReportService(ExpenseDAO expenseDAO) {
        this.expenseDAO = expenseDAO;
    }

    public ReportData generateReport(long userId, int month, int year)
            throws ValidationException, DatabaseException {

        if (month < 1 || month > 12) {
            throw new ValidationException("Month must be between 1 and 12");
        }
        if (year < 2000 || year > 2100) {
            throw new ValidationException("Year must be between 2000 and 2100");
        }

        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.minusDays(6);

        YearMonth selectedMonth = YearMonth.of(year, month);
        String monthStart = selectedMonth.atDay(1).toString();
        String monthEnd = selectedMonth.atEndOfMonth().toString();

        double dailyTotal = expenseDAO.sumAmountByDateRange(userId, today.toString(), today.toString());
        double weeklyTotal = expenseDAO.sumAmountByDateRange(userId, weekStart.toString(), today.toString());
        double monthlyTotal = expenseDAO.sumAmountByDateRange(userId, monthStart, monthEnd);

        // Category totals for the selected month
        Map<String, Double> categoryTotals = new LinkedHashMap<>();
        for (String cat : Expense.ALLOWED_CATEGORIES) {
            categoryTotals.put(cat, 0.0);
        }
        Map<String, Double> dbCategories = expenseDAO.sumByCategoryInDateRange(userId, monthStart, monthEnd);
        for (Map.Entry<String, Double> entry : dbCategories.entrySet()) {
            categoryTotals.put(entry.getKey(), entry.getValue());
        }

        // Daily breakdown for the last 7 days
        Map<String, Double> dbDaily = expenseDAO.sumByDateInRange(userId, weekStart.toString(), today.toString());
        Map<String, Double> dailyBreakdown = new LinkedHashMap<>();
        for (LocalDate d = weekStart; !d.isAfter(today); d = d.plusDays(1)) {
            double amt = dbDaily.getOrDefault(d.toString(), 0.0);
            dailyBreakdown.put(d.format(DAY_FORMAT), amt);
        }

        // Weekly breakdown for the last 4 rolling weeks
        Map<String, Double> weeklyBreakdown = new LinkedHashMap<>();
        for (int i = 3; i >= 0; i--) {
            LocalDate end = today.minusDays((long) i * 7);
            LocalDate start = end.minusDays(6);
            double sum = expenseDAO.sumAmountByDateRange(userId, start.toString(), end.toString());
            String label = start.format(DAY_FORMAT) + " - " + end.format(DAY_FORMAT);
            weeklyBreakdown.put(label, sum);
        }

        // Monthly breakdown for the last 6 months ending at selectedMonth
        Map<String, Double> monthlyBreakdown = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = selectedMonth.minusMonths(i);
            double sum = expenseDAO.sumAmountByDateRange(userId, ym.atDay(1).toString(), ym.atEndOfMonth().toString());
            monthlyBreakdown.put(ym.format(MONTH_FORMAT), sum);
        }

        return new ReportData(
                month, year, dailyTotal, weeklyTotal, monthlyTotal,
                categoryTotals, dailyBreakdown, weeklyBreakdown, monthlyBreakdown
        );
    }

    public static class ReportData {
        private final int month;
        private final int year;
        private final double dailyTotal;
        private final double weeklyTotal;
        private final double monthlyTotal;
        private final Map<String, Double> categoryTotals;
        private final Map<String, Double> dailyBreakdown;
        private final Map<String, Double> weeklyBreakdown;
        private final Map<String, Double> monthlyBreakdown;

        public ReportData(int month, int year, double dailyTotal, double weeklyTotal, double monthlyTotal,
                          Map<String, Double> categoryTotals, Map<String, Double> dailyBreakdown,
                          Map<String, Double> weeklyBreakdown, Map<String, Double> monthlyBreakdown) {
            this.month = month;
            this.year = year;
            this.dailyTotal = dailyTotal;
            this.weeklyTotal = weeklyTotal;
            this.monthlyTotal = monthlyTotal;
            this.categoryTotals = categoryTotals;
            this.dailyBreakdown = dailyBreakdown;
            this.weeklyBreakdown = weeklyBreakdown;
            this.monthlyBreakdown = monthlyBreakdown;
        }

        public int getMonth() { return month; }
        public int getYear() { return year; }
        public double getDailyTotal() { return dailyTotal; }
        public double getWeeklyTotal() { return weeklyTotal; }
        public double getMonthlyTotal() { return monthlyTotal; }
        public Map<String, Double> getCategoryTotals() { return categoryTotals; }
        public Map<String, Double> getDailyBreakdown() { return dailyBreakdown; }
        public Map<String, Double> getWeeklyBreakdown() { return weeklyBreakdown; }
        public Map<String, Double> getMonthlyBreakdown() { return monthlyBreakdown; }
    }
}
