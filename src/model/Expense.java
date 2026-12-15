package model;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Represents a single daily expense belonging to a user.
 * Demonstrates Inheritance (extends BaseEntity), Encapsulation, Constructors, and Polymorphism.
 */
public class Expense extends BaseEntity {

    public static final List<String> ALLOWED_CATEGORIES = Collections.unmodifiableList(
            Arrays.asList("Food", "Transport", "Education", "Shopping", "Entertainment", "Health", "Other")
    );

    private long userId;
    private double amount;
    private String category;
    private String expenseDate; // Stored in YYYY-MM-DD format
    private String description;
    private String paymentMethod;

    // Default constructor
    public Expense() {
        super();
    }

    // Parameterized constructor for creating a new expense
    public Expense(long userId, double amount, String category, String expenseDate, String description, String paymentMethod) {
        super();
        this.userId = userId;
        this.amount = amount;
        this.category = category;
        this.expenseDate = expenseDate;
        this.description = description;
        this.paymentMethod = paymentMethod;
    }

    // Full constructor used when loading an expense from MySQL
    public Expense(long id, long userId, double amount, String category, String expenseDate,
                   String description, String paymentMethod, String createdAt) {
        super(id, createdAt);
        this.userId = userId;
        this.amount = amount;
        this.category = category;
        this.expenseDate = expenseDate;
        this.description = description;
        this.paymentMethod = paymentMethod;
    }

    public static boolean isValidCategory(String category) {
        if (category == null) {
            return false;
        }
        String trimmed = category.trim();
        for (String allowed : ALLOWED_CATEGORIES) {
            if (allowed.equals(trimmed)) {
                return true;
            }
        }
        return false;
    }

    public long getUserId() {
        return userId;
    }

    public long getExpenseId() {
        return id;
    }

    public void setExpenseId(long expenseId) {
        this.id = expenseId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getExpenseDate() {
        return expenseDate;
    }

    public void setExpenseDate(String expenseDate) {
        this.expenseDate = expenseDate;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    @Override
    public String getRecordType() {
        return "Expense";
    }

    @Override
    public String getSummary() {
        return expenseDate + " | " + category + " | " + description + " | " + amount;
    }

    @Override
    public String toString() {
        return "Expense{id=" + id + ", amount=" + amount + ", category='" + category + "', date='" + expenseDate + "'}";
    }
}
