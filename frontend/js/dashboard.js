/* ==========================================================
   Dashboard Page Script
   ========================================================== */

document.addEventListener("DOMContentLoaded", async () => {
    const user = await initAuthenticatedPage("dashboard");
    if (!user) return;

    await loadDashboard();
});

async function loadDashboard() {
    try {
        const data = await apiRequest("/api/dashboard");

        document.getElementById("todayTotal").textContent = formatCurrency(data.todayTotal);
        document.getElementById("monthTotal").textContent = formatCurrency(data.monthTotal);
        document.getElementById("totalTransactions").textContent = String(data.totalTransactions);

        const budgetEl = document.getElementById("monthlyBudget");
        const remainingEl = document.getElementById("remainingBudget");
        const budgetNoteEl = document.getElementById("budgetNote");
        const remainingNoteEl = document.getElementById("remainingNote");

        if (data.budgetSet) {
            budgetEl.textContent = formatCurrency(data.monthlyBudget);
            budgetNoteEl.textContent = "Current month limit";
            remainingEl.textContent = formatCurrency(data.remainingBudget);

            if (data.budgetExceeded) {
                remainingEl.classList.remove("budget-remaining");
                remainingEl.classList.add("budget-exceeded");
                remainingNoteEl.textContent = "Over monthly budget!";
                showAlert(
                    "budgetWarning",
                    `Warning: Your spending (${formatCurrency(data.monthTotal)}) has exceeded your monthly budget (${formatCurrency(data.monthlyBudget)}).`,
                    "danger"
                );
            } else {
                remainingEl.classList.remove("budget-exceeded");
                remainingEl.classList.add("budget-remaining");
                remainingNoteEl.textContent = "Available to spend";
                hideAlert("budgetWarning");
            }
        } else {
            budgetEl.textContent = formatCurrency(0);
            budgetNoteEl.textContent = "No monthly budget set yet";
            remainingEl.textContent = formatCurrency(0);
            remainingEl.classList.remove("budget-exceeded");
            remainingEl.classList.add("budget-remaining");
            remainingNoteEl.textContent = "Set one in the Budget page";
            hideAlert("budgetWarning");
        }

        renderRecentTransactions(data.recentTransactions || []);
    } catch (err) {
        showAlert("dashboardError", err.message, "danger");
        const tbody = document.getElementById("recentTransactionsBody");
        if (tbody) {
            tbody.innerHTML = `
                <tr>
                    <td colspan="5" class="empty-state">
                        Unable to load transactions from MySQL.
                    </td>
                </tr>
            `;
        }
    }
}

function renderRecentTransactions(transactions) {
    const tbody = document.getElementById("recentTransactionsBody");
    if (!tbody) return;

    if (transactions.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="5" class="empty-state">
                    No expenses recorded yet. Click <strong>Add Expense</strong> to record your first transaction.
                </td>
            </tr>
        `;
        return;
    }

    tbody.innerHTML = transactions.map(exp => `
        <tr>
            <td>${escapeHtml(formatDate(exp.expenseDate))}</td>
            <td><span class="badge">${escapeHtml(exp.category)}</span></td>
            <td>${escapeHtml(exp.description)}</td>
            <td>${escapeHtml(exp.paymentMethod)}</td>
            <td class="amount-cell">${formatCurrency(exp.amount)}</td>
        </tr>
    `).join("");
}
