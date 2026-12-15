package controller;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import exception.AuthenticationException;
import exception.ExpenseMonitorException;
import exception.ValidationException;
import model.Expense;
import model.User;
import service.AuthService;
import util.JsonUtil;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Abstract base controller providing common HTTP helper methods.
 * Extended by all API controllers (Inheritance + Polymorphism via HttpHandler).
 */
public abstract class BaseController implements HttpHandler {

    protected final AuthService authService;

    protected BaseController(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public final void handle(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);

        // Handle browser CORS preflight requests
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
            return;
        }

        try {
            handleRequest(exchange);
        } catch (ExpenseMonitorException e) {
            sendJson(exchange, e.getStatusCode(), JsonUtil.messageJson(e.getMessage()));
        } catch (Exception e) {
            sendJson(exchange, 500, JsonUtil.messageJson("Server error: " + e.getMessage()));
        }
    }

    protected abstract void handleRequest(HttpExchange exchange) throws Exception;

    protected User requireAuthenticatedUser(HttpExchange exchange) throws AuthenticationException {
        String token = extractSessionToken(exchange);
        return authService.getLoggedInUser(token);
    }

    protected String extractSessionToken(HttpExchange exchange) {
        Headers headers = exchange.getRequestHeaders();

        String authHeader = headers.getFirst("X-Auth-Token");
        if (authHeader != null && !authHeader.trim().isEmpty()) {
            return authHeader.trim();
        }

        List<String> cookies = headers.get("Cookie");
        if (cookies != null) {
            for (String cookieHeader : cookies) {
                String[] parts = cookieHeader.split(";");
                for (String part : parts) {
                    String trimmed = part.trim();
                    if (trimmed.startsWith("SESSION_ID=")) {
                        return trimmed.substring("SESSION_ID=".length()).trim();
                    }
                }
            }
        }
        return null;
    }

    protected String readRequestBody(HttpExchange exchange) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }
        return sb.toString();
    }

    protected Map<String, String> parseQueryParams(HttpExchange exchange) {
        Map<String, String> params = new LinkedHashMap<>();
        String query = exchange.getRequestURI().getRawQuery();
        if (query == null || query.isEmpty()) {
            return params;
        }
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String value = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                params.put(key, value);
            }
        }
        return params;
    }

    protected void sendJson(HttpExchange exchange, int statusCode, String jsonBody) throws IOException {
        byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    protected void addCorsHeaders(HttpExchange exchange) {
        Headers headers = exchange.getResponseHeaders();
        String origin = exchange.getRequestHeaders().getFirst("Origin");
        headers.set("Access-Control-Allow-Origin", origin != null ? origin : "*");
        headers.set("Access-Control-Allow-Credentials", "true");
        headers.set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        headers.set("Access-Control-Allow-Headers", "Content-Type, X-Auth-Token");
    }

    protected double parseRequiredDouble(String raw, String fieldName) throws ValidationException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new ValidationException(fieldName + " is required");
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName + " must be a valid number");
        }
    }

    protected int parseRequiredInt(String raw, String fieldName) throws ValidationException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new ValidationException(fieldName + " is required");
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldName + " must be a whole number");
        }
    }

    protected String expenseToJson(Expense exp) {
        return "{"
                + "\"id\":" + exp.getId() + ","
                + "\"amount\":" + JsonUtil.formatAmount(exp.getAmount()) + ","
                + "\"category\":" + JsonUtil.quote(exp.getCategory()) + ","
                + "\"expenseDate\":" + JsonUtil.quote(exp.getExpenseDate()) + ","
                + "\"description\":" + JsonUtil.quote(exp.getDescription()) + ","
                + "\"paymentMethod\":" + JsonUtil.quote(exp.getPaymentMethod())
                + "}";
    }

    protected String expensesListToJson(List<Expense> expenses) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < expenses.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(expenseToJson(expenses.get(i)));
        }
        sb.append("]");
        return sb.toString();
    }
}
