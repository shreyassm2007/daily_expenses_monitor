package controller;

import com.sun.net.httpserver.HttpExchange;
import model.Expense;
import model.User;
import service.AuthService;
import service.BudgetService;
import service.BudgetService.BudgetSummary;
import service.ExpenseService;
import util.JsonUtil;

import java.time.LocalDate;
import java.util.List;

/**
 * Handles /api/dashboard endpoint returning summary totals and recent transactions.
 */
public class DashboardController extends BaseController {

    private final ExpenseService expenseService;
    private final BudgetService budgetService;

    public DashboardController(AuthService authService, ExpenseService expenseService, BudgetService budgetService) {
        super(authService);
        this.expenseService = expenseService;
        this.budgetService = budgetService;
    }

    @Override
    protected void handleRequest(HttpExchange exchange) throws Exception {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendJson(exchange, 405, JsonUtil.messageJson("Method not allowed"));
            return;
        }

        User user = requireAuthenticatedUser(exchange);
        LocalDate now = LocalDate.now();

        double todayTotal = expenseService.calculateDailyTotal(user.getId());
        double monthTotal = expenseService.calculateMonthlyTotal(user.getId(), now.getMonthValue(), now.getYear());
        int totalTransactions = expenseService.countTransactions(user.getId());
        BudgetSummary budget = budgetService.getBudgetSummary(user.getId(), now.getMonthValue(), now.getYear());
        List<Expense> recent = expenseService.getRecentExpenses(user.getId(), 5);

        String json = "{"
                + "\"todayTotal\":" + JsonUtil.formatAmount(todayTotal) + ","
                + "\"monthTotal\":" + JsonUtil.formatAmount(monthTotal) + ","
                + "\"totalTransactions\":" + totalTransactions + ","
                + "\"monthlyBudget\":" + JsonUtil.formatAmount(budget.getMonthlyBudget()) + ","
                + "\"remainingBudget\":" + JsonUtil.formatAmount(budget.getRemainingBudget()) + ","
                + "\"budgetSet\":" + budget.isBudgetSet() + ","
                + "\"budgetExceeded\":" + budget.isBudgetExceeded() + ","
                + "\"recentTransactions\":" + expensesListToJson(recent)
                + "}";

        sendJson(exchange, 200, json);
    }
}
