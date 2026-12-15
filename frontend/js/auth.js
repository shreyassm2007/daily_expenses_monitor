/* ==========================================================
   Authentication Logic (Login & Registration)
   ========================================================== */

document.addEventListener("DOMContentLoaded", () => {
    const loginForm = document.getElementById("loginForm");
    const registerForm = document.getElementById("registerForm");

    if (loginForm) {
        // Show notice if user just registered
        const params = new URLSearchParams(window.location.search);
        if (params.get("registered") === "true") {
            showAlert("authAlert", "Account created successfully! Please log in.", "success");
        }

        loginForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            hideAlert("authAlert");

            const usernameOrEmail = document.getElementById("usernameOrEmail").value.trim();
            const password = document.getElementById("password").value;

            if (!usernameOrEmail || !password) {
                showAlert("authAlert", "Please enter both your username/email and password.");
                return;
            }

            try {
                const userData = await apiRequest("/api/auth/login", {
                    method: "POST",
                    body: JSON.stringify({ usernameOrEmail, password })
                });
                if (userData && userData.token) {
                    sessionStorage.setItem("authToken", userData.token);
                }
                window.location.href = "dashboard.html";
            } catch (err) {
                showAlert("authAlert", err.message);
            }
        });
    }

    if (registerForm) {
        registerForm.addEventListener("submit", async (e) => {
            e.preventDefault();
            hideAlert("authAlert");

            const fullName = document.getElementById("fullName").value.trim();
            const username = document.getElementById("username").value.trim();
            const email = document.getElementById("email").value.trim();
            const password = document.getElementById("password").value;
            const confirmPassword = document.getElementById("confirmPassword").value;

            if (fullName.length < 2) {
                showAlert("authAlert", "Full name must be at least 2 characters.");
                return;
            }
            if (username.length < 3) {
                showAlert("authAlert", "Username must be at least 3 characters.");
                return;
            }
            if (!email.includes("@")) {
                showAlert("authAlert", "Please enter a valid email address.");
                return;
            }
            if (password.length < 6) {
                showAlert("authAlert", "Password must be at least 6 characters.");
                return;
            }
            if (password !== confirmPassword) {
                showAlert("authAlert", "Passwords do not match.");
                return;
            }

            try {
                await apiRequest("/api/auth/register", {
                    method: "POST",
                    body: JSON.stringify({ fullName, username, email, password })
                });
                window.location.href = "/login.html?registered=true";
            } catch (err) {
                showAlert("authAlert", err.message);
            }
        });
    }
});
