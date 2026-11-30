
document.addEventListener("DOMContentLoaded", () => {

    const loginForm = document.getElementById("adminLoginForm");
    const loginMessage = document.getElementById("loginMessage");

    loginForm.addEventListener("submit", async (event) => {
        event.preventDefault();

        const username = document.getElementById("username").value.trim();
        const password = document.getElementById("password").value;

        loginMessage.textContent = "Logging in...";

        try {
            const response = await fetch(
                "http://localhost:8080/api/admin-login",
                {
                method: "POST",
                headers: {
                    "Content-Type": "application/x-www-form-urlencoded"
                },
                body: new URLSearchParams({
                    username: username,
                    password: password
                })
            });

            const result = await response.json();

            if (response.ok && result.success) {
                loginMessage.textContent = "Login successful!";

                // Temporary redirect; we'll add secure sessions
                // before allowing access to protected admin pages.
                window.location.href = "admin-dashboard.html";

            } else {
                loginMessage.textContent =
                    result.message || "Invalid username or password.";
            }

        } catch (error) {
            console.error("Admin login error:", error);
            loginMessage.textContent =
                "Unable to connect to the server.";
        }
    });

});
