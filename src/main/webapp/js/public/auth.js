const registerForm = document.getElementById("registerForm");
const loginForm = document.getElementById("loginForm");

if (registerForm) {
    registerForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        const message = document.getElementById("message");
        const formData = new FormData(registerForm);

        const data = {
            fullName: formData.get("fullName"),
            email: formData.get("email"),
            phone: formData.get("phone"),
            password: formData.get("password"),
            role: formData.get("role")
        };

        try {
            const response = await fetch("../../register", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(data),
                credentials: "include"
            });

            const result = await response.json();

            if (response.ok) {
                message.textContent = "Account created successfully! Redirecting to login...";
                message.style.color = "green";
                registerForm.reset();

                setTimeout(() => {
                    window.location.href = "login.html";
                }, 2000);
            } else {
                message.textContent = result.message || "Registration failed.";
                message.style.color = "red";
            }
        } catch (error) {
            message.textContent = "Cannot connect to the server.";
            message.style.color = "red";
        }
    });
}

if (loginForm) {
    loginForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        const message = document.getElementById("message");

        const data = {
            email: document.getElementById("email").value,
            password: document.getElementById("password").value
        };

        try {
            const response = await fetch("../../login", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(data),
                credentials: "include"
            });

            const result = await response.json();

            if (response.ok) {
                message.textContent = "Login successful!";
                message.style.color = "green";

                if (result.role === "DONOR") {
                    window.location.href = "donor-dashboard.html";
                } else if (result.role === "RECIPIENT") {
                    window.location.href = "recipient-dashboard.html";
                } else if (result.role === "HOSPITAL" || result.role === "ADMIN") {
                    window.location.href = "../staff/staff-dashboard.html";
                }
            } else {
                message.textContent = result.message || "Invalid email or password.";
                message.style.color = "red";
            }
        } catch (error) {
            message.textContent = "Cannot connect to the server.";
            message.style.color = "red";
        }
    });
}
const donorForm = document.getElementById("donorForm");

if (donorForm) {
    donorForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        const message = document.getElementById("message");

        const data = {
            bloodGroup: document.getElementById("bloodGroup").value,
            age: document.getElementById("age").value,
            gender: document.getElementById("gender").value,
            address: document.getElementById("address").value,
            hospital: document.getElementById("hospital").value,
            donationDate: document.getElementById("donationDate").value
        };

        try {
            const response = await fetch("../../donor-registration", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(data),
                credentials: "include"
            });

            const result = await response.json();

            message.textContent = result.message;
            message.style.color = response.ok ? "green" : "red";

            if (response.ok) {
                donorForm.reset();
            }

        } catch (error) {
            message.textContent = "Cannot connect to the server.";
            message.style.color = "red";
        }
    });
}

const recipientForm = document.getElementById("recipientForm");

if (recipientForm) {
    recipientForm.addEventListener("submit", async function (event) {
        event.preventDefault();

        const data = {
            patientName: document.getElementById("patientName").value,
            doctorName: document.getElementById("doctorName").value,
            hospital: document.getElementById("hospital").value,
            bloodGroup: document.getElementById("bloodGroup").value,
            units: document.getElementById("units").value,
            dateNeeded: document.getElementById("dateNeeded").value,
            reason: document.getElementById("reason").value,
            urgency: document.getElementById("urgency").value
        };

        const message = document.getElementById("message");

        try {
            const response = await fetch("../../recipient-registration", {
                method: "POST",
                headers: {
                    "Content-Type": "application/json"
                },
                credentials: "include",
                body: JSON.stringify(data)
            });

            const result = await response.json();
            message.textContent = result.message;

            if (response.ok) {
                recipientForm.reset();
            }

        } catch (error) {
            message.textContent = "Cannot connect to the server.";
        }
    });
}