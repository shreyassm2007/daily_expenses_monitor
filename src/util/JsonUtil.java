package util;

import exception.ValidationException;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Lightweight Core Java JSON utility using StringBuilder and String parsing.
 * Demonstrates String handling and Collections without external JSON libraries.
 */
public final class JsonUtil {

    private JsonUtil() {
    }

    /**
     * Escapes special characters so strings produce valid JSON.
     */
    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(value.length() + 8);
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            switch (ch) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (ch < 0x20) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
                }
            }
        }
        return sb.toString();
    }

    public static String quote(String value) {
        if (value == null) {
            return "null";
        }
        return "\"" + escape(value) + "\"";
    }

    public static String formatAmount(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }

    public static String messageJson(String message) {
        return "{\"message\":" + quote(message) + "}";
    }

    /**
     * Parses a flat JSON object string (e.g. {"amount":150,"category":"Food"})
     * into a Map<String, String> using Core Java String operations.
     */
    public static Map<String, String> parseFlatObject(String json) throws ValidationException {
        Map<String, String> result = new LinkedHashMap<>();
        if (json == null) {
            throw new ValidationException("Request body cannot be empty");
        }
        String trimmed = json.trim();
        if (!trimmed.startsWith("{") || !trimmed.endsWith("}")) {
            throw new ValidationException("Invalid JSON format");
        }

        String inner = trimmed.substring(1, trimmed.length() - 1).trim();
        if (inner.isEmpty()) {
            return result;
        }

        int i = 0;
        int len = inner.length();
        while (i < len) {
            // Skip whitespace and commas
            while (i < len && (Character.isWhitespace(inner.charAt(i)) || inner.charAt(i) == ',')) {
                i++;
            }
            if (i >= len) break;

            // Expect quoted key
            if (inner.charAt(i) != '"') {
                throw new ValidationException("Invalid JSON key syntax");
            }
            int keyEnd = findClosingQuote(inner, i + 1);
            String key = unescape(inner.substring(i + 1, keyEnd));
            i = keyEnd + 1;

            // Skip whitespace and colon
            while (i < len && Character.isWhitespace(inner.charAt(i))) i++;
            if (i >= len || inner.charAt(i) != ':') {
                throw new ValidationException("Expected ':' after JSON key");
            }
            i++;
            while (i < len && Character.isWhitespace(inner.charAt(i))) i++;
            if (i >= len) {
                throw new ValidationException("Missing JSON value for key: " + key);
            }

            // Read value (quoted string or unquoted literal/number)
            String value;
            if (inner.charAt(i) == '"') {
                int valEnd = findClosingQuote(inner, i + 1);
                value = unescape(inner.substring(i + 1, valEnd));
                i = valEnd + 1;
            } else {
                int valStart = i;
                while (i < len && inner.charAt(i) != ',' && !Character.isWhitespace(inner.charAt(i))) {
                    i++;
                }
                String raw = inner.substring(valStart, i);
                value = "null".equals(raw) ? null : raw;
            }
            result.put(key, value);
        }

        return result;
    }

    private static int findClosingQuote(String s, int start) throws ValidationException {
        for (int i = start; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\\') {
                i++; // skip escaped char
            } else if (ch == '"') {
                return i;
            }
        }
        throw new ValidationException("Unterminated string in JSON input");
    }

    private static String unescape(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '\\' && i + 1 < s.length()) {
                char next = s.charAt(++i);
                switch (next) {
                    case '"' -> sb.append('"');
                    case '\\' -> sb.append('\\');
                    case '/' -> sb.append('/');
                    case 'b' -> sb.append('\b');
                    case 'f' -> sb.append('\f');
                    case 'n' -> sb.append('\n');
                    case 'r' -> sb.append('\r');
                    case 't' -> sb.append('\t');
                    default -> sb.append(next);
                }
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }
}
