package service;

import dao.UserDAO;
import exception.AuthenticationException;
import exception.DatabaseException;
import exception.ValidationException;
import model.User;
import util.PasswordUtil;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles user registration, login validation, password hashing, and active sessions.
 */
public class AuthService {

    private final UserDAO userDAO;
    // Stores active sessions in memory: sessionToken -> User
    private final Map<String, User> activeSessions = new ConcurrentHashMap<>();

    public AuthService(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    public User register(String fullName, String username, String email, String password)
            throws ValidationException, DatabaseException {

        String cleanName = trimToEmpty(fullName);
        String cleanUsername = trimToEmpty(username);
        String cleanEmail = trimToEmpty(email).toLowerCase();

        if (cleanName.length() < 2 || cleanName.length() > 100) {
            throw new ValidationException("Full name must be between 2 and 100 characters");
        }
        if (cleanUsername.length() < 3 || cleanUsername.length() > 50) {
            throw new ValidationException("Username must be between 3 and 50 characters");
        }
        if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
            throw new ValidationException("Please enter a valid email address");
        }
        if (password == null || password.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters");
        }

        if (userDAO.existsByUsername(cleanUsername)) {
            throw new ValidationException("Username is already taken");
        }
        if (userDAO.existsByEmail(cleanEmail)) {
            throw new ValidationException("Email address is already registered");
        }

        String hashedPassword = PasswordUtil.hashPassword(password);
        User newUser = new User(cleanName, cleanUsername, cleanEmail, hashedPassword);
        return userDAO.save(newUser);
    }

    /**
     * Authenticates a user by username or email and returns a newly created session token.
     */
    public String login(String usernameOrEmail, String password)
            throws ValidationException, AuthenticationException, DatabaseException {

        String identifier = trimToEmpty(usernameOrEmail);
        if (identifier.isEmpty() || password == null || password.isEmpty()) {
            throw new ValidationException("Username/email and password are required");
        }

        User user = userDAO.findByUsername(identifier);
        if (user == null) {
            user = userDAO.findByEmail(identifier.toLowerCase());
        }

        if (user == null || !PasswordUtil.verifyPassword(password, user.getPassword())) {
            throw new AuthenticationException("Invalid username/email or password");
        }

        String token = UUID.randomUUID().toString();
        activeSessions.put(token, user);
        return token;
    }

    public User getLoggedInUser(String token) throws AuthenticationException {
        if (token == null || token.trim().isEmpty()) {
            throw new AuthenticationException("Please log in to continue");
        }
        User user = activeSessions.get(token.trim());
        if (user == null) {
            throw new AuthenticationException("Session expired. Please log in again.");
        }
        return user;
    }

    public void logout(String token) {
        if (token != null && !token.trim().isEmpty()) {
            activeSessions.remove(token.trim());
        }
    }

    private String trimToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
