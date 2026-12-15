/* ==========================================================
   Budget Management Page Script
   ========================================================== */

const MONTH_NAMES = [
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
];

document.addEventListener("DOMContentLoaded", async () => {
    const user = await initAuthenticatedPage("budget");
    if (!user) return;

    const now = new Date();
    initMonthYearSelectors(now.getMonth() + 1, now.getFullYear());

    document.getElementById("budgetMonth").addEventListener("change", loadBudgetSummary);
    document.getElementById("budgetYear").addEventListener("change", loadBudgetSummary);
    document.getElementById("budgetForm").addEventListener("submit", handleSaveBudget);

    await loadBudgetSummary();
});

function initMonthYearSelectors(defaultMonth, defaultYear) {
    const monthSelect = document.getElementById("budgetMonth");
    const yearSelect = document.getElementById("budgetYear");

    monthSelect.innerHTML = MONTH_NAMES.map((name, idx) =>
        `<option value="${idx + 1}">${name}</option>`
    ).join("");
    monthSelect.value = String(defaultMonth);

    yearSelect.innerHTML = "";
    for (let y = defaultYear - 2; y <= defaultYear + 2; y++) {
        const opt = document.createElement("option");
        opt.value = String(y);
        opt.textContent = String(y);
        yearSelect.appendChild(opt);
    }
    yearSelect.value = String(defaultYear);
}

async function loadBudgetSummary() {
    hideAlert("budgetAlert");
    const month = document.getElementById("budgetMonth").value;
    const year = document.getElementById("budgetYear").value;

    try {
        const summary = await apiRequest(`/api/budgets?month=${month}&year=${year}`);
        renderBudgetSummary(summary);
    } catch (err) {
        showAlert("budgetAlert", err.message, "danger");
    }
}

function renderBudgetSummary(summary) {
    const limitInput = document.getElementById("monthlyLimit");
    const limitCard = document.getElementById("summaryBudgetLimit");
    const spentCard = document.getElementById("summaryTotalSpent");
    const remainingCard = document.getElementById("summaryRemaining");
    const progressFill = document.getElementById("budgetProgressFill");
    const progressLabel = document.getElementById("budgetProgressLabel");

    spentCard.textContent = formatCurrency(summary.totalSpent);

    if (summary.budgetSet) {
        limitInput.value = summary.monthlyBudget;
        limitCard.textContent = formatCurrency(summary.monthlyBudget);
        remainingCard.textContent = formatCurrency(summary.remainingBudget);

        const clampedWidth = Math.min(summary.percentageUsed, 100);
        progressFill.style.width = `${clampedWidth}%`;
        progressLabel.textContent = `${summary.percentageUsed}% of monthly budget used`;

        if (summary.budgetExceeded) {
            remainingCard.classList.remove("budget-remaining");
            remainingCard.classList.add("budget-exceeded");
            progressFill.classList.add("exceeded");
            showAlert(
                "budgetExceededWarning",
                `Budget Exceeded! You spent ${formatCurrency(summary.exceededAmount)} over your ${MONTH_NAMES[summary.month - 1]} ${summary.year} budget.`,
                "danger"
            );
        } else {
            remainingCard.classList.remove("budget-exceeded");
            remainingCard.classList.add("budget-remaining");
            progressFill.classList.remove("exceeded");
            hideAlert("budgetExceededWarning");
        }
    } else {
        limitInput.value = "";
        limitCard.textContent = formatCurrency(0);
        remainingCard.textContent = formatCurrency(0);
        remainingCard.classList.remove("budget-exceeded");
        remainingCard.classList.add("budget-remaining");
        progressFill.style.width = "0%";
        progressFill.classList.remove("exceeded");
        progressLabel.textContent = "Set a monthly budget below to track your spending limit.";
        hideAlert("budgetExceededWarning");
    }
}

async function handleSaveBudget(e) {
    e.preventDefault();
    hideAlert("budgetAlert");

    const month = parseInt(document.getElementById("budgetMonth").value, 10);
    const year = parseInt(document.getElementById("budgetYear").value, 10);
    const monthlyLimit = parseFloat(document.getElementById("monthlyLimit").value);

    if (isNaN(monthlyLimit) || monthlyLimit <= 0) {
        showAlert("budgetAlert", "Monthly budget must be greater than zero.", "danger");
        return;
    }

    try {
        const updated = await apiRequest("/api/budgets", {
            method: "POST",
            body: JSON.stringify({ month, year, monthlyLimit })
        });
        renderBudgetSummary(updated);
        showAlert("budgetAlert", "Monthly budget saved successfully!", "success");
    } catch (err) {
        showAlert("budgetAlert", err.message, "danger");
    }
}
