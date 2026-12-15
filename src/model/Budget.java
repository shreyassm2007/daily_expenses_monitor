package model;

/**
 * Represents a monthly budget limit set by a user.
 * Extends BaseEntity (Inheritance) and encapsulates budget data.
 */
public class Budget extends BaseEntity {

    private long userId;
    private int budgetMonth;
    private int budgetYear;
    private double monthlyLimit;

    // Default constructor
    public Budget() {
        super();
    }

    // Parameterized constructor
    public Budget(long userId, int budgetMonth, int budgetYear, double monthlyLimit) {
        super();
        this.userId = userId;
        this.budgetMonth = budgetMonth;
        this.budgetYear = budgetYear;
        this.monthlyLimit = monthlyLimit;
    }

    // Full constructor used when loading from MySQL
    public Budget(long id, long userId, int budgetMonth, int budgetYear, double monthlyLimit, String updatedAt) {
        super(id, updatedAt);
        this.userId = userId;
        this.budgetMonth = budgetMonth;
        this.budgetYear = budgetYear;
        this.monthlyLimit = monthlyLimit;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public int getBudgetMonth() {
        return budgetMonth;
    }

    public void setBudgetMonth(int budgetMonth) {
        this.budgetMonth = budgetMonth;
    }

    public int getBudgetYear() {
        return budgetYear;
    }

    public void setBudgetYear(int budgetYear) {
        this.budgetYear = budgetYear;
    }

    public double getMonthlyLimit() {
        return monthlyLimit;
    }

    public void setMonthlyLimit(double monthlyLimit) {
        this.monthlyLimit = monthlyLimit;
    }

    @Override
    public String getRecordType() {
        return "Budget";
    }

    @Override
    public String getSummary() {
        return budgetMonth + "/" + budgetYear + " Limit: " + monthlyLimit;
    }

    @Override
    public String toString() {
        return "Budget{id=" + id + ", month=" + budgetMonth + ", year=" + budgetYear + ", limit=" + monthlyLimit + "}";
    }
}
