const loginForm = document.getElementById("loginForm");
const signupForm = document.getElementById("signupForm");

function togglePassword(button) {

    const password = document.getElementById("password");

    if (password.type === "password") {

        password.type = "text";
        button.textContent = "Hide";

    } else {

        password.type = "password";
        button.textContent = "Show";
    }
}

async function authenticate(endpoint, data, form) {

    const message = document.getElementById("message");
    const button = form.querySelector("button[type='submit']");
    const originalText = button.textContent;

    button.disabled = true;
    button.textContent = "Please wait...";

    message.textContent = "";
    message.className = "";

    try {

        const response = await fetch(endpoint, {

            method: "POST",

            headers: {
                "Content-Type": "application/json"
            },

            body: JSON.stringify(data)
        });

        if (!response.ok) {

            if (response.status === 409) {
                throw new Error("Email already registered.");
            }

            if (response.status === 401) {
                throw new Error("Invalid email or password.");
            }

            if (response.status === 400) {
                throw new Error("Please check your details.");
            }

            throw new Error("Authentication failed.");
        }

        const result = await response.json();

        sessionStorage.setItem("token", result.token);

        sessionStorage.setItem(
            "user",
            JSON.stringify(result.user)
        );

        message.className = "success";
        message.textContent = "Success! Redirecting...";

        setTimeout(() => {
            window.location.href = "/";
        }, 800);

    } catch (error) {

        message.className = "error";
        message.textContent = error.message;

    } finally {

        button.disabled = false;
        button.textContent = originalText;
    }
}

if (loginForm) {

    loginForm.addEventListener("submit", function(event) {

        event.preventDefault();

        const data = {

            email: document.getElementById("email").value,

            password: document.getElementById("password").value
        };

        authenticate("/api/auth/login", data, loginForm);
    });
}

if (signupForm) {

    signupForm.addEventListener("submit", function(event) {

        event.preventDefault();

        const data = {

            name: document.getElementById("name").value,

            email: document.getElementById("email").value,

            password: document.getElementById("password").value
        };

        authenticate("/api/auth/signup", data, signupForm);
    });
}