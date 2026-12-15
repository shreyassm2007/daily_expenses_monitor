package controller;

import com.sun.net.httpserver.HttpExchange;
import exception.ValidationException;
import model.User;
import service.AuthService;
import util.JsonUtil;

import java.util.Map;

/**
 * Handles /api/auth/register, /api/auth/login, /api/auth/logout, and /api/auth/me.
 */
public class AuthController extends BaseController {

    public AuthController(AuthService authService) {
        super(authService);
    }

    @Override
    protected void handleRequest(HttpExchange exchange) throws Exception {
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod().toUpperCase();

        if ("/api/auth/register".equals(path) && "POST".equals(method)) {
            handleRegister(exchange);
        } else if ("/api/auth/login".equals(path) && "POST".equals(method)) {
            handleLogin(exchange);
        } else if ("/api/auth/logout".equals(path) && "POST".equals(method)) {
            handleLogout(exchange);
        } else if ("/api/auth/me".equals(path) && "GET".equals(method)) {
            handleCurrentUser(exchange);
        } else {
            sendJson(exchange, 404, JsonUtil.messageJson("Endpoint not found"));
        }
    }

    private void handleRegister(HttpExchange exchange) throws Exception {
        Map<String, String> body = JsonUtil.parseFlatObject(readRequestBody(exchange));
        User created = authService.register(
                body.get("fullName"),
                body.get("username"),
                body.get("email"),
                body.get("password")
        );
        sendJson(exchange, 201, userToJson(created, null));
    }

    private void handleLogin(HttpExchange exchange) throws Exception {
        Map<String, String> body = JsonUtil.parseFlatObject(readRequestBody(exchange));
        String token = authService.login(body.get("usernameOrEmail"), body.get("password"));
        User user = authService.getLoggedInUser(token);

        exchange.getResponseHeaders().add("Set-Cookie", "SESSION_ID=" + token + "; Path=/; HttpOnly; SameSite=Lax");
        sendJson(exchange, 200, userToJson(user, token));
    }

    private void handleLogout(HttpExchange exchange) throws Exception {
        String token = extractSessionToken(exchange);
        authService.logout(token);
        exchange.getResponseHeaders().add("Set-Cookie", "SESSION_ID=; Path=/; Max-Age=0; HttpOnly; SameSite=Lax");
        sendJson(exchange, 200, JsonUtil.messageJson("Logged out successfully"));
    }

    private void handleCurrentUser(HttpExchange exchange) throws Exception {
        User user = requireAuthenticatedUser(exchange);
        sendJson(exchange, 200, userToJson(user, null));
    }

    private String userToJson(User user, String token) throws ValidationException {
        if (user == null) {
            throw new ValidationException("User cannot be null");
        }
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"id\":").append(user.getId()).append(",");
        sb.append("\"fullName\":").append(JsonUtil.quote(user.getFullName())).append(",");
        sb.append("\"username\":").append(JsonUtil.quote(user.getUsername())).append(",");
        sb.append("\"email\":").append(JsonUtil.quote(user.getEmail()));
        if (token != null) {
            sb.append(",\"token\":").append(JsonUtil.quote(token));
        }
        sb.append("}");
        return sb.toString();
    }
}
