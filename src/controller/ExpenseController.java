package controller;

import com.sun.net.httpserver.HttpExchange;
import exception.ResourceNotFoundException;
import exception.ValidationException;
import model.Expense;
import model.User;
import service.AuthService;
import service.ExpenseService;
import util.JsonUtil;

import java.util.List;
import java.util.Map;

/**
 * Handles /api/expenses endpoints (list, search/filter, add, get, update, delete).
 */
public class ExpenseController extends BaseController {

    private final ExpenseService expenseService;

    public ExpenseController(AuthService authService, ExpenseService expenseService) {
        super(authService);
        this.expenseService = expenseService;
    }

    @Override
    protected void handleRequest(HttpExchange exchange) throws Exception {
        User user = requireAuthenticatedUser(exchange);
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod().toUpperCase();

        if ("/api/expenses".equals(path)) {
            if ("GET".equals(method)) {
                handleListOrSearch(exchange, user);
            } else if ("POST".equals(method)) {
                handleCreate(exchange, user);
            } else {
                sendJson(exchange, 405, JsonUtil.messageJson("Method not allowed"));
            }
            return;
        }

        if (path.startsWith("/api/expenses/")) {
            long expenseId = parseIdFromPath(path);
            if ("PUT".equals(method)) {
                handleUpdate(exchange, user, expenseId);
            } else if ("DELETE".equals(method)) {
                handleDelete(exchange, user, expenseId);
            } else {
                sendJson(exchange, 405, JsonUtil.messageJson("Method not allowed"));
            }
            return;
        }

        sendJson(exchange, 404, JsonUtil.messageJson("Endpoint not found"));
    }

    private void handleListOrSearch(HttpExchange exchange, User user) throws Exception {
        Map<String, String> query = parseQueryParams(exchange);
        List<Expense> expenses = expenseService.searchExpenses(
                user.getId(),
                query.get("category"),
                query.get("startDate"),
                query.get("endDate"),
                query.get("keyword")
        );
        sendJson(exchange, 200, expensesListToJson(expenses));
    }

    private void handleCreate(HttpExchange exchange, User user) throws Exception {
        Map<String, String> body = JsonUtil.parseFlatObject(readRequestBody(exchange));
        double amount = parseRequiredDouble(body.get("amount"), "Expense amount");

        Expense saved = expenseService.addExpense(
                user.getId(),
                amount,
                body.get("category"),
                body.get("expenseDate"),
                body.get("description"),
                body.get("paymentMethod")
        );
        sendJson(exchange, 201, expenseToJson(saved));
    }

    private void handleUpdate(HttpExchange exchange, User user, long expenseId) throws Exception {
        Map<String, String> body = JsonUtil.parseFlatObject(readRequestBody(exchange));
        double amount = parseRequiredDouble(body.get("amount"), "Expense amount");

        Expense updated = expenseService.updateExpense(
                user.getId(),
                expenseId,
                amount,
                body.get("category"),
                body.get("expenseDate"),
                body.get("description"),
                body.get("paymentMethod")
        );
        sendJson(exchange, 200, expenseToJson(updated));
    }

    private void handleDelete(HttpExchange exchange, User user, long expenseId) throws Exception {
        expenseService.deleteExpense(user.getId(), expenseId);
        sendJson(exchange, 200, JsonUtil.messageJson("Expense deleted successfully"));
    }

    private long parseIdFromPath(String path) throws ResourceNotFoundException, ValidationException {
        String idPart = path.substring("/api/expenses/".length()).trim();
        if (idPart.isEmpty() || idPart.contains("/")) {
            throw new ResourceNotFoundException("Expense not found");
        }
        try {
            return Long.parseLong(idPart);
        } catch (NumberFormatException e) {
            throw new ValidationException("Invalid expense ID");
        }
    }
}
