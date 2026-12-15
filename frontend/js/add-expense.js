/* ==========================================================
   Add Expense Page Script
   ========================================================== */

document.addEventListener("DOMContentLoaded", async () => {
    const user = await initAuthenticatedPage("add-expense");
    if (!user) return;

    populateSelect("category", EXPENSE_CATEGORIES);
    populateSelect("paymentMethod", PAYMENT_METHODS);

    const dateInput = document.getElementById("expenseDate");
    if (dateInput) {
        dateInput.value = getTodayISO();
    }

    const form = document.getElementById("addExpenseForm");
    if (form) {
        form.addEventListener("submit", handleAddExpense);
    }
});

async function handleAddExpense(e) {
    e.preventDefault();
    hideAlert("expenseAlert");

    const amount = parseFloat(document.getElementById("amount").value);
    const category = document.getElementById("category").value;
    const expenseDate = document.getElementById("expenseDate").value;
    const description = document.getElementById("description").value.trim();
    const paymentMethod = document.getElementById("paymentMethod").value;

    if (isNaN(amount) || amount <= 0) {
        showAlert("expenseAlert", "Expense amount must be greater than zero.", "danger");
        return;
    }
    if (!category) {
        showAlert("expenseAlert", "Please select a category.", "danger");
        return;
    }
    if (!expenseDate) {
        showAlert("expenseAlert", "Please select an expense date.", "danger");
        return;
    }
    if (!description) {
        showAlert("expenseAlert", "Please enter a description.", "danger");
        return;
    }

    try {
        await apiRequest("/api/expenses", {
            method: "POST",
            body: JSON.stringify({
                amount,
                category,
                expenseDate,
                description,
                paymentMethod
            })
        });

        showAlert("expenseAlert", "Expense saved successfully!", "success");
        document.getElementById("amount").value = "";
        document.getElementById("description").value = "";
        document.getElementById("expenseDate").value = getTodayISO();
    } catch (err) {
        showAlert("expenseAlert", err.message, "danger");
    }
}
