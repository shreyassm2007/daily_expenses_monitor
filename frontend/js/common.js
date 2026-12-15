/* ==========================================================
   Shared Frontend Utilities for Daily Expense Monitor
   - API request wrapper
   - Authentication check and logout
   - Sidebar navigation rendering
   - Currency and date formatting
   ========================================================== */

const CURRENCY_SYMBOL = "₹";
const IS_LOCAL_DEV = window.location.hostname === "localhost" || window.location.hostname === "127.0.0.1";
const API_BASE_URL =
    (window.location.protocol === "file:" || (IS_LOCAL_DEV && window.location.port && window.location.port !== "8080"))
        ? "http://localhost:8080"
        : "";

const EXPENSE_CATEGORIES = [
    "Food",
    "Transport",
    "Education",
    "Shopping",
    "Entertainment",
    "Health",
    "Other"
];

const PAYMENT_METHODS = [
    "Cash",
    "UPI",
    "Debit Card",
    "Credit Card",
    "Net Banking",
    "Other"
];

/**
 * Wrapper around fetch() that sends/receives JSON and handles 401 redirects.
 */
async function apiRequest(url, options = {}) {
    const token = sessionStorage.getItem("authToken");
    const config = {
        credentials: "include",
        headers: {
            "Content-Type": "application/json",
            ...(token ? { "X-Auth-Token": token } : {}),
            ...(options.headers || {})
        },
        ...options
    };

    const fullUrl = url.startsWith("http") ? url : `${API_BASE_URL}${url}`;
    const response = await fetch(fullUrl, config);

    if (response.status === 401 && !url.includes("/api/auth/login") && !url.includes("/api/auth/register")) {
        sessionStorage.removeItem("authToken");
        window.location.href = "login.html";
        throw new Error("Session expired. Please log in again.");
    }

    let data = null;
    const contentType = response.headers.get("content-type") || "";
    if (contentType.includes("application/json")) {
        data = await response.json();
    }

    if (!response.ok) {
        const message = (data && data.message) ? data.message : "Request failed. Please try again.";
        throw new Error(message);
    }

    return data;
}

/**
 * Formats a numeric value as currency (e.g. ₹1,250.00).
 */
function formatCurrency(amount) {
    const num = Number(amount || 0);
    return `${CURRENCY_SYMBOL}${num.toLocaleString("en-IN", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2
    })}`;
}

/**
 * Formats YYYY-MM-DD dates into a readable format like "15 Dec 2026".
 */
function formatDate(dateStr) {
    if (!dateStr) return "";
    const parts = dateStr.split("-");
    if (parts.length !== 3) return dateStr;
    const date = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
    return date.toLocaleDateString("en-IN", {
        day: "2-digit",
        month: "short",
        year: "numeric"
    });
}

/**
 * Returns today's date in YYYY-MM-DD local format.
 */
function getTodayISO() {
    const now = new Date();
    const y = now.getFullYear();
    const m = String(now.getMonth() + 1).padStart(2, "0");
    const d = String(now.getDate()).padStart(2, "0");
    return `${y}-${m}-${d}`;
}

/**
 * Escapes HTML special characters to prevent XSS when inserting user text.
 */
function escapeHtml(text) {
    const div = document.createElement("div");
    div.textContent = text == null ? "" : String(text);
    return div.innerHTML;
}

/**
 * Shows or hides an alert banner element.
 */
function showAlert(elementId, message, type = "danger") {
    const el = document.getElementById(elementId);
    if (!el) return;
    el.className = `alert alert-${type}`;
    el.textContent = message;
}

function hideAlert(elementId) {
    const el = document.getElementById(elementId);
    if (!el) return;
    el.className = "alert hidden";
    el.textContent = "";
}

/**
 * Populates a <select> element with options.
 */
function populateSelect(selectId, items, includeAllOption = false, allLabel = "All") {
    const select = document.getElementById(selectId);
    if (!select) return;
    select.innerHTML = "";

    if (includeAllOption) {
        const opt = document.createElement("option");
        opt.value = "";
        opt.textContent = allLabel;
        select.appendChild(opt);
    }

    items.forEach(item => {
        const opt = document.createElement("option");
        opt.value = item;
        opt.textContent = item;
        select.appendChild(opt);
    });
}

/**
 * Renders the navy blue left sidebar and verifies the logged-in user session.
 */
async function initAuthenticatedPage(activeKey) {
    renderSidebar(activeKey);
    setupMobileMenu();

    try {
        const user = await apiRequest("/api/auth/me");
        const nameEl = document.getElementById("sidebarUserName");
        const emailEl = document.getElementById("sidebarUserEmail");
        if (nameEl) nameEl.textContent = user.fullName;
        if (emailEl) emailEl.textContent = user.email;
        return user;
    } catch (err) {
        window.location.href = "/login.html";
        return null;
    }
}

function renderSidebar(activeKey) {
    const sidebar = document.getElementById("sidebar");
    if (!sidebar) return;

    const navItems = [
        {
            key: "dashboard",
            label: "Dashboard",
            href: "/dashboard.html",
            icon: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/></svg>`
        },
        {
            key: "add-expense",
            label: "Add Expense",
            href: "/add-expense.html",
            icon: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="9"/><line x1="12" y1="8" x2="12" y2="16"/><line x1="8" y1="12" x2="16" y2="12"/></svg>`
        },
        {
            key: "expenses",
            label: "All Expenses",
            href: "/expenses.html",
            icon: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="8" y1="6" x2="21" y2="6"/><line x1="8" y1="12" x2="21" y2="12"/><line x1="8" y1="18" x2="21" y2="18"/><circle cx="4" cy="6" r="1"/><circle cx="4" cy="12" r="1"/><circle cx="4" cy="18" r="1"/></svg>`
        },
        {
            key: "budget",
            label: "Budget",
            href: "/budget.html",
            icon: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M19 7V4a1 1 0 0 0-1-1H5a2 2 0 0 0 0 4h15a1 1 0 0 1 1 1v4h-3a2 2 0 0 0 0 4h3a1 1 0 0 0 1-1v-2"/><path d="M3 5v14a2 2 0 0 0 2 2h15a1 1 0 0 0 1-1v-4"/></svg>`
        },
        {
            key: "reports",
            label: "Reports",
            href: "/reports.html",
            icon: `<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="20" x2="18" y2="10"/><line x1="12" y1="20" x2="12" y2="4"/><line x1="6" y1="20" x2="6" y2="14"/></svg>`
        }
    ];

    const linksHtml = navItems.map(item => `
        <li>
            <a href="${item.href}" class="sidebar-link ${item.key === activeKey ? "active" : ""}">
                ${item.icon}
                <span>${item.label}</span>
            </a>
        </li>
    `).join("");

    sidebar.innerHTML = `
        <div class="sidebar-header">
            <div class="sidebar-logo">
                <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2">
                    <path d="M12 2v20M17 5H9.5a3.5 3.5 0 0 0 0 7h5a3.5 3.5 0 0 1 0 7H6"/>
                </svg>
            </div>
            <div>
                <div class="sidebar-title">Daily Expense</div>
                <div class="sidebar-subtitle">Monitor</div>
            </div>
        </div>
        <ul class="sidebar-nav">
            ${linksHtml}
            <li>
                <button type="button" id="logoutButton" class="sidebar-link logout-btn">
                    <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
                        <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/>
                        <polyline points="16 17 21 12 16 7"/>
                        <line x1="21" y1="12" x2="9" y2="12"/>
                    </svg>
                    <span>Logout</span>
                </button>
            </li>
        </ul>
        <div class="sidebar-user">
            <strong id="sidebarUserName">Loading...</strong>
            <span id="sidebarUserEmail"></span>
        </div>
    `;

    const logoutBtn = document.getElementById("logoutButton");
    if (logoutBtn) {
        logoutBtn.addEventListener("click", async () => {
            try {
                await apiRequest("/api/auth/logout", { method: "POST" });
            } catch (ignored) {
                // Redirect even if session already expired
            }
            sessionStorage.removeItem("authToken");
            window.location.href = "login.html";
        });
    }
}

function setupMobileMenu() {
    const toggle = document.getElementById("menuToggle");
    const sidebar = document.getElementById("sidebar");
    const overlay = document.getElementById("sidebarOverlay");

    if (!toggle || !sidebar || !overlay) return;

    const closeMenu = () => {
        sidebar.classList.remove("open");
        overlay.classList.remove("open");
    };

    toggle.addEventListener("click", () => {
        sidebar.classList.toggle("open");
        overlay.classList.toggle("open");
    });

    overlay.addEventListener("click", closeMenu);
}
