package controller;

import com.sun.net.httpserver.HttpExchange;
import model.User;
import service.AuthService;
import service.ReportService;
import service.ReportService.ReportData;
import util.JsonUtil;

import java.time.LocalDate;
import java.util.Map;

/**
 * Handles /api/reports endpoint returning daily, weekly, monthly, and category chart data.
 */
public class ReportController extends BaseController {

    private final ReportService reportService;

    public ReportController(AuthService authService, ReportService reportService) {
        super(authService);
        this.reportService = reportService;
    }

    @Override
    protected void handleRequest(HttpExchange exchange) throws Exception {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, JsonUtil.messageJson("Method not allowed"));
            return;
        }

        User user = requireAuthenticatedUser(exchange);
        Map<String, String> query = parseQueryParams(exchange);
        LocalDate now = LocalDate.now();

        int month = query.containsKey("month")
                ? parseRequiredInt(query.get("month"), "Month")
                : now.getMonthValue();
        int year = query.containsKey("year")
                ? parseRequiredInt(query.get("year"), "Year")
                : now.getYear();

        ReportData data = reportService.generateReport(user.getId(), month, year);

        String json = "{"
                + "\"month\":" + data.getMonth() + ","
                + "\"year\":" + data.getYear() + ","
                + "\"dailyTotal\":" + JsonUtil.formatAmount(data.getDailyTotal()) + ","
                + "\"weeklyTotal\":" + JsonUtil.formatAmount(data.getWeeklyTotal()) + ","
                + "\"monthlyTotal\":" + JsonUtil.formatAmount(data.getMonthlyTotal()) + ","
                + "\"categoryTotals\":" + mapToJsonArray(data.getCategoryTotals(), "category") + ","
                + "\"dailyBreakdown\":" + mapToJsonArray(data.getDailyBreakdown(), "label") + ","
                + "\"weeklyBreakdown\":" + mapToJsonArray(data.getWeeklyBreakdown(), "label") + ","
                + "\"monthlyBreakdown\":" + mapToJsonArray(data.getMonthlyBreakdown(), "label")
                + "}";

        sendJson(exchange, 200, json);
    }

    private String mapToJsonArray(Map<String, Double> map, String keyName) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Map.Entry<String, Double> entry : map.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("{\"").append(keyName).append("\":").append(JsonUtil.quote(entry.getKey()))
                    .append(",\"amount\":").append(JsonUtil.formatAmount(entry.getValue())).append("}");
        }
        sb.append("]");
        return sb.toString();
    }
}
