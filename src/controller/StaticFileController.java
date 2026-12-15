package controller;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Serves static HTML, CSS, and JavaScript files from the 'frontend/' directory.
 */
public class StaticFileController implements HttpHandler {

    private final Path frontendRoot;

    public StaticFileController(String frontendDir) {
        this.frontendRoot = Paths.get(frontendDir).toAbsolutePath().normalize();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method Not Allowed");
            return;
        }

        String requestPath = exchange.getRequestURI().getPath();
        if ("/".equals(requestPath)) {
            requestPath = "/index.html";
        }

        // Prevent directory traversal outside the frontend folder
        String relativePath = requestPath.startsWith("/") ? requestPath.substring(1) : requestPath;
        Path targetFile = frontendRoot.resolve(relativePath).normalize();
        if (!targetFile.startsWith(frontendRoot) || !Files.exists(targetFile) || Files.isDirectory(targetFile)) {
            sendText(exchange, 404, "404 - Page Not Found");
            return;
        }

        byte[] content = Files.readAllBytes(targetFile);
        exchange.getResponseHeaders().set("Content-Type", detectContentType(targetFile.toString()));
        exchange.sendResponseHeaders(200, content.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(content);
        }
    }

    private String detectContentType(String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".html")) return "text/html; charset=UTF-8";
        if (lower.endsWith(".css")) return "text/css; charset=UTF-8";
        if (lower.endsWith(".js")) return "application/javascript; charset=UTF-8";
        if (lower.endsWith(".svg")) return "image/svg+xml";
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".ico")) return "image/x-icon";
        return "application/octet-stream";
    }

    private void sendText(HttpExchange exchange, int status, String message) throws IOException {
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
