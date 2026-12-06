/* ==========================================================================
   NYAYA AI - Authentication & Validation Module (Connected to Spring Boot)
   ========================================================================== */

const NyayaAuth = {
  init() {
    this.bindLoginForm();
    this.bindRegisterForm();
    this.bindForgotPasswordForm();
  },

  validateEmail(email) {
    return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim());
  },

  validateIndianPhone(phone) {
    const cleaned = phone.replace(/[\s\-()]/g, "");
    return /^(\+91)?[6-9]\d{9}$/.test(cleaned);
  },

  setFieldError(inputId, message) {
    const input = document.getElementById(inputId);
    const feedback = document.getElementById(`${inputId}Error`);
    if (!input) return;

    if (message) {
      input.classList.add("is-invalid");
      input.classList.remove("is-valid");
      if (feedback) feedback.textContent = message;
    } else {
      input.classList.remove("is-invalid");
      input.classList.add("is-valid");
      if (feedback) feedback.textContent = "";
    }
  },

  bindLoginForm() {
    const form = document.getElementById("loginForm");
    if (!form) return;

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      const email = document.getElementById("loginEmail").value.trim();
      const password = document.getElementById("loginPassword").value;

      let valid = true;
      if (!this.validateEmail(email)) {
        this.setFieldError("loginEmail", "Please enter a valid email address.");
        valid = false;
      } else {
        this.setFieldError("loginEmail", "");
      }

      if (password.length < 6) {
        this.setFieldError("loginPassword", "Password must be at least 6 characters.");
        valid = false;
      } else {
        this.setFieldError("loginPassword", "");
      }

      if (!valid) return;

      try {
        const res = await NyayaApi.request("/auth/login", {
          method: "POST",
          body: JSON.stringify({ email, password })
        });

        NyayaApi.setToken(res.token);
        NyayaUI.saveUser({ ...res.user, loggedIn: true });
        NyayaUI.showToast("Login successful! Redirecting to dashboard...", "success");
        setTimeout(() => {
          window.location.href = "dashboard.html";
        }, 650);
      } catch (err) {
        NyayaUI.showToast(err.message || "Invalid email or password.", "error");
      }
    });
  },

  bindRegisterForm() {
    const form = document.getElementById("registerForm");
    if (!form) return;

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      const fullName = document.getElementById("regFullName").value.trim();
      const email = document.getElementById("regEmail").value.trim();
      const phone = document.getElementById("regPhone").value.trim();
      const password = document.getElementById("regPassword").value;
      const confirmPassword = document.getElementById("regConfirmPassword").value;
      const agreeTerms = document.getElementById("agreeTerms")?.checked;

      let valid = true;
      if (fullName.length < 3) {
        this.setFieldError("regFullName", "Enter your full name (minimum 3 characters).");
        valid = false;
      } else {
        this.setFieldError("regFullName", "");
      }

      if (!this.validateEmail(email)) {
        this.setFieldError("regEmail", "Please enter a valid email address.");
        valid = false;
      } else {
        this.setFieldError("regEmail", "");
      }

      if (!this.validateIndianPhone(phone)) {
        this.setFieldError("regPhone", "Enter a valid 10-digit Indian mobile number (e.g., 9876543210).");
        valid = false;
      } else {
        this.setFieldError("regPhone", "");
      }

      if (password.length < 8) {
        this.setFieldError("regPassword", "Password must be at least 8 characters long.");
        valid = false;
      } else {
        this.setFieldError("regPassword", "");
      }

      if (confirmPassword !== password || !confirmPassword) {
        this.setFieldError("regConfirmPassword", "Passwords do not match.");
        valid = false;
      } else {
        this.setFieldError("regConfirmPassword", "");
      }

      if (!agreeTerms) {
        NyayaUI.showToast("Please acknowledge the legal awareness terms to continue.", "warning");
        valid = false;
      }

      if (!valid) return;

      try {
        const res = await NyayaApi.request("/auth/register", {
          method: "POST",
          body: JSON.stringify({ fullName, email, phone, password })
        });

        NyayaApi.setToken(res.token);
        NyayaUI.saveUser({ ...res.user, loggedIn: true });
        NyayaUI.showToast("Account created! Redirecting to your dashboard...", "success");
        setTimeout(() => {
          window.location.href = "dashboard.html";
        }, 700);
      } catch (err) {
        if (err.data && err.data.fieldErrors) {
          const firstMsg = Object.values(err.data.fieldErrors)[0];
          NyayaUI.showToast(firstMsg || err.message, "error");
        } else {
          NyayaUI.showToast(err.message || "Registration failed.", "error");
        }
      }
    });
  },

  bindForgotPasswordForm() {
    const form = document.getElementById("forgotPasswordForm");
    if (!form) return;

    form.addEventListener("submit", (e) => {
      e.preventDefault();
      const emailInput = document.getElementById("resetEmail");
      if (!emailInput || !this.validateEmail(emailInput.value)) {
        NyayaUI.showToast("Please enter a valid registered email.", "warning");
        return;
      }
      NyayaUI.showToast("Password reset email flow is simulated in academic mode.", "info");
      const modalEl = document.getElementById("forgotPasswordModal");
      if (modalEl && window.bootstrap) {
        const modal = bootstrap.Modal.getInstance(modalEl);
        if (modal) modal.hide();
      }
      form.reset();
    });
  }
};

document.addEventListener("DOMContentLoaded", () => {
  NyayaAuth.init();
});
