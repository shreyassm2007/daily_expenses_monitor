import com.sun.net.httpserver.HttpServer;
import main.Main;
import model.BaseEntity;
import model.Budget;
import model.Expense;
import model.User;
import util.JsonUtil;
import util.PasswordUtil;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.Map;

/**
 * Pure Core Java end-to-end test suite (no external test framework required).
 * Tests OOP models, PasswordUtil, JsonUtil, JDBC PreparedStatement DAOs,
 * Business Services, and the built-in HttpServer endpoints.
 */
public class CoreJavaTestSuite {

    private static final String TEST_URL = "jdbc:h2:mem:expense_monitor_core_test;MODE=MySQL;DB_CLOSE_DELAY=-1";

    public static void main(String[] args) throws Exception {
        // Configure JDBC to use H2 in MySQL mode for automated testing
        System.setProperty("db.driver", "org.h2.Driver");
        System.setProperty("db.url", TEST_URL);
        System.setProperty("db.user", "sa");
        System.setProperty("db.password", "");

        createSchema();
        testOopAndUtilities();

        HttpServer server = Main.startServer(0, "frontend");
        int port = server.getAddress().getPort();
        String baseUrl = "http://localhost:" + port;

        try {
            testEndToEndHttpAndJdbc(baseUrl);
            System.out.println("ALL CORE JAVA TESTS PASSED SUCCESSFULLY!");
        } finally {
            Main.stopServer(server);
        }
        System.exit(0);
    }

    private static void createSchema() throws Exception {
        Class.forName("org.h2.Driver");
        try (Connection conn = DriverManager.getConnection(TEST_URL, "sa", "");
             Statement stmt = conn.createStatement()) {

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS users (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        full_name VARCHAR(100) NOT NULL,
                        username VARCHAR(50) NOT NULL UNIQUE,
                        email VARCHAR(120) NOT NULL UNIQUE,
                        password VARCHAR(255) NOT NULL,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS expenses (
                        expense_id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        user_id BIGINT NOT NULL,
                        amount DECIMAL(10, 2) NOT NULL CHECK (amount > 0),
                        category VARCHAR(50) NOT NULL,
                        description VARCHAR(255) NOT NULL,
                        expense_date DATE NOT NULL,
                        payment_method VARCHAR(50) NOT NULL,
                        created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS budgets (
                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                        user_id BIGINT NOT NULL,
                        budget_month INT NOT NULL,
                        budget_year INT NOT NULL,
                        monthly_limit DECIMAL(10, 2) NOT NULL CHECK (monthly_limit > 0),
                        updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
                        UNIQUE (user_id, budget_month, budget_year)
                    )
                    """);
        }
    }

    private static void testOopAndUtilities() throws Exception {
        // Polymorphism check: User, Expense, Budget extend abstract BaseEntity
        BaseEntity user = new User("Alice", "alice", "alice@example.com", "secret");
        BaseEntity expense = new Expense(1L, 100.0, "Food", "2026-12-15", "Lunch", "UPI");
        BaseEntity budget = new Budget(1L, 12, 2026, 5000.0);

        assertTrue("User".equals(user.getRecordType()), "User getRecordType mismatch");
        assertTrue("Expense".equals(expense.getRecordType()), "Expense getRecordType mismatch");
        assertTrue("Budget".equals(budget.getRecordType()), "Budget getRecordType mismatch");

        // Password hashing check
        String hashed = PasswordUtil.hashPassword("password123");
        assertTrue(!"password123".equals(hashed), "Password must not remain plaintext");
        assertTrue(PasswordUtil.verifyPassword("password123", hashed), "Password verification failed");
        assertTrue(!PasswordUtil.verifyPassword("wrong", hashed), "Wrong password should fail");

        // JsonUtil parsing check
        Map<String, String> parsed = JsonUtil.parseFlatObject("{\"amount\": 150.50, \"category\": \"Food\", \"description\": \"Tea & snacks\"}");
        assertTrue("150.50".equals(parsed.get("amount")), "JSON amount parsing failed");
        assertTrue("Food".equals(parsed.get("category")), "JSON category parsing failed");
        assertTrue("Tea & snacks".equals(parsed.get("description")), "JSON description parsing failed");
    }

    private static void testEndToEndHttpAndJdbc(String baseUrl) throws Exception {
        HttpClient client = HttpClient.newHttpClient();

        // 1. Static frontend page check
        HttpResponse<String> staticRes = send(client, "GET", baseUrl + "/login.html", null, null);
        assertEquals(200, staticRes.statusCode(), "Static login.html should load");

        // 2. Unauthenticated API check
        HttpResponse<String> unauthRes = send(client, "GET", baseUrl + "/api/dashboard", null, null);
        assertEquals(401, unauthRes.statusCode(), "Dashboard must reject unauthenticated requests");

        // 3. Register User A
        HttpResponse<String> regA = send(client, "POST", baseUrl + "/api/auth/register",
                """
                {"fullName":"Alice Student","username":"alice1","email":"alice1@test.com","password":"password123"}
                """, null);
        assertEquals(201, regA.statusCode(), "User registration failed: " + regA.body());

        // Duplicate registration must fail
        HttpResponse<String> dupA = send(client, "POST", baseUrl + "/api/auth/register",
                """
                {"fullName":"Alice Student","username":"alice1","email":"alice1@test.com","password":"password123"}
                """, null);
        assertEquals(400, dupA.statusCode(), "Duplicate username should return 400");

        // 4. Login User A
        HttpResponse<String> loginA = send(client, "POST", baseUrl + "/api/auth/login",
                """
                {"usernameOrEmail":"alice1","password":"password123"}
                """, null);
        assertEquals(200, loginA.statusCode(), "Login failed");
        String tokenA = JsonUtil.parseFlatObject(loginA.body()).get("token");
        assertTrue(tokenA != null && !tokenA.isEmpty(), "Token should be returned on login");

        // 5. Reject zero and negative expenses
        String today = LocalDate.now().toString();
        HttpResponse<String> zeroExp = send(client, "POST", baseUrl + "/api/expenses",
                """
                {"amount":0,"category":"Food","expenseDate":"%s","description":"Zero","paymentMethod":"Cash"}
                """.formatted(today), tokenA);
        assertEquals(400, zeroExp.statusCode(), "Zero amount must be rejected");

        HttpResponse<String> negExp = send(client, "POST", baseUrl + "/api/expenses",
                """
                {"amount":-25,"category":"Food","expenseDate":"%s","description":"Neg","paymentMethod":"Cash"}
                """.formatted(today), tokenA);
        assertEquals(400, negExp.statusCode(), "Negative amount must be rejected");

        // 6. Add two expenses
        HttpResponse<String> exp1 = send(client, "POST", baseUrl + "/api/expenses",
                """
                {"amount":200.00,"category":"Food","expenseDate":"%s","description":"Campus lunch","paymentMethod":"UPI"}
                """.formatted(today), tokenA);
        assertEquals(201, exp1.statusCode(), "Create expense 1 failed: " + exp1.body());
        String exp1Id = JsonUtil.parseFlatObject(exp1.body()).get("id");

        HttpResponse<String> exp2 = send(client, "POST", baseUrl + "/api/expenses",
                """
                {"amount":500.00,"category":"Education","expenseDate":"%s","description":"Java book","paymentMethod":"Debit Card"}
                """.formatted(today), tokenA);
        assertEquals(201, exp2.statusCode(), "Create expense 2 failed");

        // 7. Set monthly budget 600 (total 700 -> exceeded)
        LocalDate now = LocalDate.now();
        HttpResponse<String> budgetRes = send(client, "POST", baseUrl + "/api/budgets",
                """
                {"month":%d,"year":%d,"monthlyLimit":600.00}
                """.formatted(now.getMonthValue(), now.getYear()), tokenA);
        assertEquals(200, budgetRes.statusCode(), "Save budget failed: " + budgetRes.body());
        assertTrue(budgetRes.body().contains("\"budgetExceeded\":true"), "Budget should be marked exceeded");

        // 8. Verify Dashboard
        HttpResponse<String> dashRes = send(client, "GET", baseUrl + "/api/dashboard", null, tokenA);
        assertEquals(200, dashRes.statusCode(), "Dashboard failed");
        assertTrue(dashRes.body().contains("\"todayTotal\":700.00"), "Today total mismatch: " + dashRes.body());
        assertTrue(dashRes.body().contains("\"monthTotal\":700.00"), "Month total mismatch");
        assertTrue(dashRes.body().contains("\"totalTransactions\":2"), "Transaction count mismatch");

        // 9. Search expenses
        HttpResponse<String> searchRes = send(client, "GET",
                baseUrl + "/api/expenses?category=Food&keyword=lunch", null, tokenA);
        assertEquals(200, searchRes.statusCode(), "Search failed");
        assertTrue(searchRes.body().contains("Campus lunch"), "Search should find Campus lunch");
        assertTrue(!searchRes.body().contains("Java book"), "Search should exclude Java book");

        // 10. Update expense 1 to 50.00 -> under budget
        HttpResponse<String> updateRes = send(client, "PUT", baseUrl + "/api/expenses/" + exp1Id,
                """
                {"amount":50.00,"category":"Food","expenseDate":"%s","description":"Tea snack","paymentMethod":"Cash"}
                """.formatted(today), tokenA);
        assertEquals(200, updateRes.statusCode(), "Update expense failed");
        assertTrue(updateRes.body().contains("\"amount\":50.00"), "Updated amount mismatch");

        // 11. Reports check
        HttpResponse<String> reportRes = send(client, "GET", baseUrl + "/api/reports", null, tokenA);
        assertEquals(200, reportRes.statusCode(), "Reports failed");
        assertTrue(reportRes.body().contains("\"dailyTotal\":550.00"), "Report daily total mismatch: " + reportRes.body());
        assertTrue(reportRes.body().contains("\"monthlyTotal\":550.00"), "Report monthly total mismatch");

        // 12. Per-user isolation: register & login User B
        send(client, "POST", baseUrl + "/api/auth/register",
                """
                {"fullName":"Bob Student","username":"bob1","email":"bob1@test.com","password":"password123"}
                """, null);
        HttpResponse<String> loginB = send(client, "POST", baseUrl + "/api/auth/login",
                """
                {"usernameOrEmail":"bob1@test.com","password":"password123"}
                """, null);
        String tokenB = JsonUtil.parseFlatObject(loginB.body()).get("token");

        HttpResponse<String> bobList = send(client, "GET", baseUrl + "/api/expenses", null, tokenB);
        assertEquals(200, bobList.statusCode(), "Bob expenses list failed");
        assertEquals("[]", bobList.body(), "Bob should not see Alice's expenses");

        HttpResponse<String> bobDelete = send(client, "DELETE", baseUrl + "/api/expenses/" + exp1Id, null, tokenB);
        assertEquals(404, bobDelete.statusCode(), "Bob must not delete Alice's expense");

        // 13. Delete expense 1 as Alice
        HttpResponse<String> aliceDelete = send(client, "DELETE", baseUrl + "/api/expenses/" + exp1Id, null, tokenA);
        assertEquals(200, aliceDelete.statusCode(), "Alice delete failed");

        // 14. Logout invalidates Alice's token
        HttpResponse<String> logoutRes = send(client, "POST", baseUrl + "/api/auth/logout", "{}", tokenA);
        assertEquals(200, logoutRes.statusCode(), "Logout failed");

        HttpResponse<String> afterLogout = send(client, "GET", baseUrl + "/api/auth/me", null, tokenA);
        assertEquals(401, afterLogout.statusCode(), "Token must be invalid after logout");
    }

    private static HttpResponse<String> send(HttpClient client, String method, String url, String body, String token)
            throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder().uri(URI.create(url));
        if (token != null) {
            builder.header("X-Auth-Token", token);
        }
        if ("POST".equals(method) || "PUT".equals(method)) {
            builder.header("Content-Type", "application/json");
            builder.method(method, HttpRequest.BodyPublishers.ofString(body != null ? body : ""));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }
        return client.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void assertEquals(int expected, int actual, String message) {
        if (expected != actual) {
            throw new AssertionError(message + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertEquals(String expected, String actual, String message) {
        if (!expected.equals(actual)) {
            throw new AssertionError(message + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
