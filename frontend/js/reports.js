/* ==========================================================
   Reports Page Script
   - Daily, weekly, monthly totals
   - Category-wise spending table
   - Chart.js Pie Chart and Bar Chart
   ========================================================== */

const REPORT_MONTH_NAMES = [
    "January", "February", "March", "April", "May", "June",
    "July", "August", "September", "October", "November", "December"
];

const CATEGORY_COLORS = [
    "#2563eb",
    "#16a34a",
    "#f59e0b",
    "#dc2626",
    "#7c3aed",
    "#0891b2",
    "#64748b"
];

let categoryPieChart = null;
let trendBarChart = null;
let latestReportData = null;
let activeBarMode = "daily";

document.addEventListener("DOMContentLoaded", async () => {
    const user = await initAuthenticatedPage("reports");
    if (!user) return;

    const now = new Date();
    initReportSelectors(now.getMonth() + 1, now.getFullYear());

    document.getElementById("reportMonth").addEventListener("change", loadReports);
    document.getElementById("reportYear").addEventListener("change", loadReports);

    document.querySelectorAll("[data-bar-mode]").forEach(btn => {
        btn.addEventListener("click", () => {
            document.querySelectorAll("[data-bar-mode]").forEach(b => b.classList.remove("active"));
            btn.classList.add("active");
            activeBarMode = btn.getAttribute("data-bar-mode");
            renderBarChart();
        });
    });

    await loadReports();
});

function initReportSelectors(defaultMonth, defaultYear) {
    const monthSelect = document.getElementById("reportMonth");
    const yearSelect = document.getElementById("reportYear");

    monthSelect.innerHTML = REPORT_MONTH_NAMES.map((name, idx) =>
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

async function loadReports() {
    hideAlert("reportsAlert");
    const month = document.getElementById("reportMonth").value;
    const year = document.getElementById("reportYear").value;

    try {
        latestReportData = await apiRequest(`/api/reports?month=${month}&year=${year}`);
        document.getElementById("reportDailyTotal").textContent = formatCurrency(latestReportData.dailyTotal);
        document.getElementById("reportWeeklyTotal").textContent = formatCurrency(latestReportData.weeklyTotal);
        document.getElementById("reportMonthlyTotal").textContent = formatCurrency(latestReportData.monthlyTotal);

        renderCategoryTable(latestReportData.categoryTotals || []);
        renderPieChart(latestReportData.categoryTotals || []);
        renderBarChart();
    } catch (err) {
        showAlert("reportsAlert", err.message, "danger");
        document.getElementById("categoryTableBody").innerHTML = `
            <tr>
                <td colspan="3" class="empty-state">Unable to load report data from MySQL.</td>
            </tr>
        `;
    }
}

function renderCategoryTable(categoryTotals) {
    const tbody = document.getElementById("categoryTableBody");
    const grandTotal = categoryTotals.reduce((sum, item) => sum + Number(item.amount || 0), 0);

    tbody.innerHTML = categoryTotals.map(item => {
        const amt = Number(item.amount || 0);
        const pct = grandTotal > 0 ? ((amt / grandTotal) * 100).toFixed(1) : "0.0";
        return `
            <tr>
                <td><span class="badge">${escapeHtml(item.category)}</span></td>
                <td class="amount-cell">${formatCurrency(amt)}</td>
                <td>${pct}%</td>
            </tr>
        `;
    }).join("");
}

function renderPieChart(categoryTotals) {
    const canvas = document.getElementById("categoryPieChart");
    const emptyMsg = document.getElementById("pieEmptyMessage");

    if (typeof Chart === "undefined") {
        emptyMsg.textContent = "Chart.js failed to load (offline). See category table below.";
        emptyMsg.style.display = "block";
        return;
    }

    const nonZero = categoryTotals.filter(item => Number(item.amount) > 0);
    if (nonZero.length === 0) {
        if (categoryPieChart) categoryPieChart.destroy();
        categoryPieChart = null;
        emptyMsg.textContent = "No data available.";
        emptyMsg.style.display = "block";
        canvas.style.display = "none";
        return;
    }

    emptyMsg.style.display = "none";
    canvas.style.display = "block";

    if (categoryPieChart) {
        categoryPieChart.destroy();
    }

    categoryPieChart = new Chart(canvas.getContext("2d"), {
        type: "pie",
        data: {
            labels: nonZero.map(item => item.category),
            datasets: [{
                data: nonZero.map(item => Number(item.amount)),
                backgroundColor: CATEGORY_COLORS.slice(0, nonZero.length),
                borderWidth: 2,
                borderColor: "#ffffff"
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: "bottom"
                }
            }
        }
    });
}

function renderBarChart() {
    if (!latestReportData) return;

    const canvas = document.getElementById("expenseBarChart");
    const emptyMsg = document.getElementById("barEmptyMessage");

    if (typeof Chart === "undefined") {
        emptyMsg.textContent = "Chart.js failed to load (offline).";
        emptyMsg.style.display = "block";
        return;
    }

    emptyMsg.style.display = "none";

    let series = latestReportData.dailyBreakdown || [];
    let datasetLabel = "Daily Expenses (Last 7 Days)";

    if (activeBarMode === "weekly") {
        series = latestReportData.weeklyBreakdown || [];
        datasetLabel = "Weekly Expenses (Last 4 Weeks)";
    } else if (activeBarMode === "monthly") {
        series = latestReportData.monthlyBreakdown || [];
        datasetLabel = "Monthly Expenses (Last 6 Months)";
    }

    const hasNonZero = series.some(item => Number(item.amount) > 0);
    if (!hasNonZero) {
        if (trendBarChart) trendBarChart.destroy();
        trendBarChart = null;
        emptyMsg.textContent = "No data available.";
        emptyMsg.style.display = "block";
        canvas.style.display = "none";
        return;
    }

    emptyMsg.style.display = "none";
    canvas.style.display = "block";

    if (trendBarChart) {
        trendBarChart.destroy();
    }

    trendBarChart = new Chart(canvas.getContext("2d"), {
        type: "bar",
        data: {
            labels: series.map(item => item.label),
            datasets: [{
                label: datasetLabel,
                data: series.map(item => Number(item.amount)),
                backgroundColor: "#2563eb",
                borderRadius: 6
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: {
                y: {
                    beginAtZero: true
                }
            },
            plugins: {
                legend: {
                    display: true,
                    position: "top"
                }
            }
        }
    });
}
