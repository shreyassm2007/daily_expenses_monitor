package main;

import com.sun.net.httpserver.HttpServer;
import controller.AuthController;
import controller.BudgetController;
import controller.DashboardController;
import controller.ExpenseController;
import controller.ReportController;
import controller.StaticFileController;
import dao.BudgetDAO;
import dao.BudgetDAOImpl;
import dao.ExpenseDAO;
import dao.ExpenseDAOImpl;
import dao.UserDAO;
import dao.UserDAOImpl;
import database.DatabaseInitializer;
import exception.DatabaseException;
import service.AuthService;
import service.BudgetService;
import service.ExpenseService;
import service.ReportService;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Main entry point that wires DAOs, Services, and Controllers,
 * and starts the built-in Core Java HttpServer on port 8080.
 */
public class Main {

    public static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) throws IOException {
        int port = resolvePort();
        HttpServer server = startServer(port, "frontend");
        System.out.println("====================================================");
        System.out.println("  Daily Expense Monitor (Core Java Server)");
        System.out.println("  Running at: http://localhost:" + server.getAddress().getPort());
        System.out.println("  Press Ctrl+C to stop the server.");
        System.out.println("====================================================");
    }

    private static int resolvePort() {
        String envPort = System.getenv("PORT");
        if (envPort != null && !envPort.trim().isEmpty()) {
            try {
                return Integer.parseInt(envPort.trim());
            } catch (NumberFormatException ignored) {
                // Fall back to default port
            }
        }
        return DEFAULT_PORT;
    }

    /**
     * Creates and starts the HttpServer. Reusable for both Main and automated tests.
     */
    public static HttpServer startServer(int port, String frontendDir) throws IOException {
        try {
            DatabaseInitializer.ensureSchemaExists();
            System.out.println("Connected to MySQL database: expense_monitor");
        } catch (DatabaseException e) {
            System.err.println("Database connection error: " + e.getMessage());
        }

        // 1. Initialize DAO layer (Interface polymorphism)
        UserDAO userDAO = new UserDAOImpl();
        ExpenseDAO expenseDAO = new ExpenseDAOImpl();
        BudgetDAO budgetDAO = new BudgetDAOImpl();

        // 2. Initialize Service layer
        AuthService authService = new AuthService(userDAO);
        ExpenseService expenseService = new ExpenseService(expenseDAO);
        BudgetService budgetService = new BudgetService(budgetDAO, expenseService);
        ReportService reportService = new ReportService(expenseDAO);

        // 3. Create built-in Java HttpServer
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // 4. Register API routes and static frontend handler
        server.createContext("/api/auth", new AuthController(authService));
        server.createContext("/api/expenses", new ExpenseController(authService, expenseService));
        server.createContext("/api/budgets", new BudgetController(authService, budgetService));
        server.createContext("/api/dashboard", new DashboardController(authService, expenseService, budgetService));
        server.createContext("/api/reports", new ReportController(authService, reportService));
        server.createContext("/", new StaticFileController(frontendDir));

        server.setExecutor(Executors.newFixedThreadPool(8));
        server.start();
        return server;
    }

    /**
     * Stops the HttpServer and shuts down its thread pool cleanly.
     */
    public static void stopServer(HttpServer server) {
        if (server != null) {
            server.stop(0);
            if (server.getExecutor() instanceof ExecutorService executor) {
                executor.shutdownNow();
            }
        }
    }
}
