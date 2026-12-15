package model;

/**
 * Abstract base class shared by all model entities (User, Expense, Budget).
 * Demonstrates Abstraction, Inheritance, Encapsulation, and Polymorphism.
 */
public abstract class BaseEntity {

    // Protected fields are accessible to subclasses in the model hierarchy
    protected long id;
    protected String createdAt;

    // Default constructor
    public BaseEntity() {
    }

    // Parameterized constructor
    public BaseEntity(long id, String createdAt) {
        this.id = id;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Abstract method that every subclass must implement (Abstraction + Polymorphism).
     */
    public abstract String getRecordType();

    /**
     * Abstract method returning a human-readable summary of the entity.
     */
    public abstract String getSummary();
}
