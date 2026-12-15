package model;

/**
 * Represents a registered user account.
 * Extends BaseEntity (Inheritance) and encapsulates user fields with getters/setters.
 */
public class User extends BaseEntity {

    private String fullName;
    private String username;
    private String email;
    private String password;

    // Default constructor
    public User() {
        super();
    }

    // Parameterized constructor for creating a new user
    public User(String fullName, String username, String email, String password) {
        super();
        this.fullName = fullName;
        this.username = username;
        this.email = email;
        this.password = password;
    }

    // Full constructor used when loading a user from MySQL
    public User(long id, String fullName, String username, String email, String password, String createdAt) {
        super(id, createdAt);
        this.fullName = fullName;
        this.username = username;
        this.email = email;
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    @Override
    public String getRecordType() {
        return "User";
    }

    @Override
    public String getSummary() {
        return fullName + " (" + username + ")";
    }

    @Override
    public String toString() {
        return "User{id=" + id + ", username='" + username + "', email='" + email + "'}";
    }
}
