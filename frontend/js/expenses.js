/* ==========================================================
   All Expenses Page Script
   - Search by keyword
   - Filter by category and date range
   - Edit expense in modal
   - Delete expense with confirmation
   ========================================================== */

let currentExpenses = [];

document.addEventListener("DOMContentLoaded", async () => {
    const user = await initAuthenticatedPage("expenses");
    if (!user) return;

    populateSelect("filterCategory", EXPENSE_CATEGORIES, true, "All Categories");
    populateSelect("editCategory", EXPENSE_CATEGORIES);
    populateSelect("editPaymentMethod", PAYMENT_METHODS);

    document.getElementById("filterForm").addEventListener("submit", async (e) => {
        e.preventDefault();
        await loadExpenses();
    });

    document.getElementById("resetFilterBtn").addEventListener("click", async () => {
        document.getElementById("searchKeyword").value = "";
        document.getElementById("filterCategory").value = "";
        document.getElementById("startDate").value = "";
        document.getElementById("endDate").value = "";
        await loadExpenses();
    });

    document.getElementById("closeModalBtn").addEventListener("click", closeEditModal);
    document.getElementById("cancelEditBtn").addEventListener("click", closeEditModal);
    document.getElementById("editExpenseForm").addEventListener("submit", handleEditSubmit);

    await loadExpenses();
});

async function loadExpenses() {
    hideAlert("expensesAlert");

    const keyword = document.getElementById("searchKeyword").value.trim();
    const category = document.getElementById("filterCategory").value;
    const startDate = document.getElementById("startDate").value;
    const endDate = document.getElementById("endDate").value;

    if (startDate && endDate && startDate > endDate) {
        showAlert("expensesAlert", "From Date cannot be after To Date.", "danger");
        return;
    }

    const params = new URLSearchParams();
    if (keyword) params.append("keyword", keyword);
    if (category) params.append("category", category);
    if (startDate) params.append("startDate", startDate);
    if (endDate) params.append("endDate", endDate);

    const queryString = params.toString();
    const url = queryString ? `/api/expenses?${queryString}` : "/api/expenses";

    try {
        currentExpenses = await apiRequest(url);
        renderExpensesTable(currentExpenses, Boolean(queryString));
    } catch (err) {
        currentExpenses = [];
        const tbody = document.getElementById("expensesTableBody");
        if (tbody) {
            tbody.innerHTML = `
                <tr>
                    <td colspan="6" class="empty-state">
                        Unable to load expenses from MySQL.
                    </td>
                </tr>
            `;
        }
        showAlert("expensesAlert", err.message, "danger");
    }
}

function renderExpensesTable(expenses, isFiltered = false) {
    const tbody = document.getElementById("expensesTableBody");
    const countLabel = document.getElementById("filteredCount");
    const totalLabel = document.getElementById("filteredTotal");

    const totalAmount = expenses.reduce((sum, item) => sum + Number(item.amount || 0), 0);
    countLabel.textContent = `${expenses.length} transaction${expenses.length === 1 ? "" : "s"}`;
    totalLabel.textContent = formatCurrency(totalAmount);

    if (expenses.length === 0) {
        const emptyText = isFiltered ? "No matching expenses found." : "No expenses recorded yet.";
        tbody.innerHTML = `
            <tr>
                <td colspan="6" class="empty-state">
                    ${emptyText}
                </td>
            </tr>
        `;
        return;
    }

    tbody.innerHTML = expenses.map(exp => `
        <tr>
            <td>${escapeHtml(formatDate(exp.expenseDate))}</td>
            <td><span class="badge">${escapeHtml(exp.category)}</span></td>
            <td>${escapeHtml(exp.description)}</td>
            <td>${escapeHtml(exp.paymentMethod)}</td>
            <td class="amount-cell">${formatCurrency(exp.amount)}</td>
            <td>
                <div class="actions-row">
                    <button type="button" class="btn btn-secondary btn-sm" onclick="openEditModal(${exp.id})">Edit</button>
                    <button type="button" class="btn btn-danger btn-sm" onclick="deleteExpense(${exp.id})">Delete</button>
                </div>
            </td>
        </tr>
    `).join("");
}

function openEditModal(expenseId) {
    const expense = currentExpenses.find(item => item.id === expenseId);
    if (!expense) return;

    hideAlert("editModalAlert");
    document.getElementById("editExpenseId").value = expense.id;
    document.getElementById("editAmount").value = expense.amount;
    document.getElementById("editCategory").value = expense.category;
    document.getElementById("editDate").value = expense.expenseDate;
    document.getElementById("editDescription").value = expense.description;
    document.getElementById("editPaymentMethod").value = expense.paymentMethod;

    document.getElementById("editModal").classList.add("open");
}

function closeEditModal() {
    document.getElementById("editModal").classList.remove("open");
}

async function handleEditSubmit(e) {
    e.preventDefault();
    hideAlert("editModalAlert");

    const id = document.getElementById("editExpenseId").value;
    const amount = parseFloat(document.getElementById("editAmount").value);
    const category = document.getElementById("editCategory").value;
    const expenseDate = document.getElementById("editDate").value;
    const description = document.getElementById("editDescription").value.trim();
    const paymentMethod = document.getElementById("editPaymentMethod").value;

    if (isNaN(amount) || amount <= 0) {
        showAlert("editModalAlert", "Expense amount must be greater than zero.", "danger");
        return;
    }
    if (!description) {
        showAlert("editModalAlert", "Description cannot be empty.", "danger");
        return;
    }

    try {
        await apiRequest(`/api/expenses/${id}`, {
            method: "PUT",
            body: JSON.stringify({
                amount,
                category,
                expenseDate,
                description,
                paymentMethod
            })
        });
        closeEditModal();
        showAlert("expensesAlert", "Expense updated successfully.", "success");
        await loadExpenses();
    } catch (err) {
        showAlert("editModalAlert", err.message, "danger");
    }
}

async function deleteExpense(expenseId) {
    if (!confirm("Are you sure you want to delete this expense?")) {
        return;
    }

    try {
        await apiRequest(`/api/expenses/${expenseId}`, { method: "DELETE" });
        showAlert("expensesAlert", "Expense deleted successfully.", "success");
        await loadExpenses();
    } catch (err) {
        showAlert("expensesAlert", err.message, "danger");
    }
}
