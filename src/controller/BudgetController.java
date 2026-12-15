package controller;

import com.sun.net.httpserver.HttpExchange;
import model.User;
import service.AuthService;
import service.BudgetService;
import service.BudgetService.BudgetSummary;
import util.JsonUtil;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;

/**
 * Handles /api/budgets endpoints for setting and retrieving monthly budget summaries.
 */
public class BudgetController extends BaseController {

    private final BudgetService budgetService;

    public BudgetController(AuthService authService, BudgetService budgetService) {
        super(authService);
        this.budgetService = budgetService;
    }

    @Override
    protected void handleRequest(HttpExchange exchange) throws Exception {
        User user = requireAuthenticatedUser(exchange);
        String method = exchange.getRequestMethod().toUpperCase();

        if ("GET".equals(method)) {
            Map<String, String> query = parseQueryParams(exchange);
            LocalDate now = LocalDate.now();
            int month = query.containsKey("month")
                    ? parseRequiredInt(query.get("month"), "Month")
                    : now.getMonthValue();
            int year = query.containsKey("year")
                    ? parseRequiredInt(query.get("year"), "Year")
                    : now.getYear();

            BudgetSummary summary = budgetService.getBudgetSummary(user.getId(), month, year);
            sendJson(exchange, 200, summaryToJson(summary));
        } else if ("POST".equals(method)) {
            Map<String, String> body = JsonUtil.parseFlatObject(readRequestBody(exchange));
            int month = parseRequiredInt(body.get("month"), "Month");
            int year = parseRequiredInt(body.get("year"), "Year");
            double monthlyLimit = parseRequiredDouble(body.get("monthlyLimit"), "Monthly budget");

            BudgetSummary summary = budgetService.setMonthlyBudget(user.getId(), month, year, monthlyLimit);
            sendJson(exchange, 200, summaryToJson(summary));
        } else {
            sendJson(exchange, 405, JsonUtil.messageJson("Method not allowed"));
        }
    }

    private String summaryToJson(BudgetSummary s) {
        return "{"
                + "\"month\":" + s.getMonth() + ","
                + "\"year\":" + s.getYear() + ","
                + "\"monthlyBudget\":" + JsonUtil.formatAmount(s.getMonthlyBudget()) + ","
                + "\"totalSpent\":" + JsonUtil.formatAmount(s.getTotalSpent()) + ","
                + "\"remainingBudget\":" + JsonUtil.formatAmount(s.getRemainingBudget()) + ","
                + "\"budgetSet\":" + s.isBudgetSet() + ","
                + "\"budgetExceeded\":" + s.isBudgetExceeded() + ","
                + "\"exceededAmount\":" + JsonUtil.formatAmount(s.getExceededAmount()) + ","
                + "\"percentageUsed\":" + String.format(Locale.US, "%.1f", s.getPercentageUsed())
                + "}";
    }
}
