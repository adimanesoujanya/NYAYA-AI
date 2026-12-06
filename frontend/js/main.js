/* ==========================================================================
   NYAYA AI - Shared Core Utilities & Spring Boot REST API Client
   ========================================================================== */

const NyayaConfig = {
  API_BASE_URL: "http://localhost:8080/api",
  USE_MOCK_DATA: false,
  STORAGE_KEYS: {
    TOKEN: "nyaya_ai_jwt",
    USER: "nyaya_ai_user",
    CHATS: "nyaya_ai_chat_history",
    DOCS: "nyaya_ai_doc_history",
    COMPLAINTS: "nyaya_ai_complaints"
  }
};

const NyayaApi = {
  getToken() {
    return localStorage.getItem(NyayaConfig.STORAGE_KEYS.TOKEN) || "";
  },

  setToken(token) {
    if (token) {
      localStorage.setItem(NyayaConfig.STORAGE_KEYS.TOKEN, token);
    } else {
      localStorage.removeItem(NyayaConfig.STORAGE_KEYS.TOKEN);
    }
  },

  async request(path, options = {}) {
    const headers = new Headers(options.headers || {});
    const token = this.getToken();

    if (token && !headers.has("Authorization")) {
      headers.set("Authorization", `Bearer ${token}`);
    }

    if (options.body && !(options.body instanceof FormData) && !headers.has("Content-Type")) {
      headers.set("Content-Type", "application/json");
    }

    const response = await fetch(`${NyayaConfig.API_BASE_URL}${path}`, {
      ...options,
      headers
    });

    const contentType = response.headers.get("content-type") || "";
    const data = contentType.includes("application/json")
      ? await response.json().catch(() => null)
      : await response.text().catch(() => null);

    if (!response.ok) {
      if (response.status === 401 && token) {
        this.setToken("");
        const current = NyayaUI.getCurrentUser();
        current.loggedIn = false;
        NyayaUI.saveUser(current);
      }
      const message = (data && data.message) || `Request failed with status ${response.status}`;
      const err = new Error(message);
      err.status = response.status;
      err.data = data;
      throw err;
    }

    return data;
  }
};

const NyayaUI = {
  showToast(message, type = "info") {
    let container = document.querySelector(".nyaya-toast-container");
    if (!container) {
      container = document.createElement("div");
      container.className = "nyaya-toast-container";
      document.body.appendChild(container);
    }

    const iconMap = {
      success: "fa-circle-check text-success",
      warning: "fa-triangle-exclamation text-warning",
      error: "fa-circle-xmark text-danger",
      info: "fa-scale-balanced text-gold"
    };

    const toast = document.createElement("div");
    toast.className = "nyaya-toast";
    toast.innerHTML = `
      <i class="fa-solid ${iconMap[type] || iconMap.info}"></i>
      <span>${this.escapeHtml(message)}</span>
    `;
    container.appendChild(toast);

    setTimeout(() => {
      toast.style.opacity = "0";
      toast.style.transform = "translateY(8px)";
      toast.style.transition = "all 0.25s ease";
      setTimeout(() => toast.remove(), 260);
    }, 3200);
  },

  escapeHtml(text) {
    const div = document.createElement("div");
    div.textContent = text ?? "";
    return div.innerHTML;
  },

  isAuthenticated() {
    return Boolean(NyayaApi.getToken());
  },

  getCurrentUser() {
    try {
      const saved = localStorage.getItem(NyayaConfig.STORAGE_KEYS.USER);
      if (saved) return JSON.parse(saved);
    } catch (err) {
      console.warn("Unable to read user session:", err);
    }
    return {
      fullName: "Guest Citizen",
      email: "guest@nyayaai.in",
      phone: "",
      city: "India",
      role: "ROLE_USER",
      loggedIn: false
    };
  },

  saveUser(userObj) {
    localStorage.setItem(NyayaConfig.STORAGE_KEYS.USER, JSON.stringify(userObj));
  },

  async logout() {
    try {
      if (NyayaApi.getToken()) {
        await NyayaApi.request("/auth/logout", { method: "POST" });
      }
    } catch (err) {
      console.warn("Logout request note:", err.message);
    } finally {
      NyayaApi.setToken("");
      localStorage.removeItem(NyayaConfig.STORAGE_KEYS.USER);
      this.showToast("Signed out successfully.", "info");
      setTimeout(() => {
        window.location.href = "login.html";
      }, 550);
    }
  },

  initCommonUI() {
    this.updateNavbarAuthState();
    this.initSidebarToggle();
    this.populateSidebarUser();
  },

  updateNavbarAuthState() {
    const authSlot = document.getElementById("navAuthSlot");
    if (!authSlot) return;

    const user = this.getCurrentUser();
    if (user.loggedIn && NyayaApi.getToken()) {
      authSlot.innerHTML = `
        <a href="profile.html" class="btn btn-navy-subtle btn-sm d-inline-flex align-items-center gap-2">
          <i class="fa-solid fa-user-shield text-gold"></i>
          <span>${this.escapeHtml((user.fullName || "User").split(" ")[0])}</span>
        </a>
        <button type="button" class="btn btn-outline-gold btn-sm" id="navLogoutBtn">
          <i class="fa-solid fa-right-from-bracket"></i> Logout
        </button>
      `;
      const logoutBtn = document.getElementById("navLogoutBtn");
      if (logoutBtn) {
        logoutBtn.addEventListener("click", () => this.logout());
      }
    } else {
      authSlot.innerHTML = `
        <a href="login.html" class="btn btn-outline-gold btn-sm">Login</a>
        <a href="register.html" class="btn btn-gold btn-sm">Register</a>
      `;
    }
  },

  initSidebarToggle() {
    const toggleBtn = document.getElementById("sidebarToggleBtn");
    const sidebar = document.getElementById("appSidebar");
    const backdrop = document.getElementById("sidebarBackdrop");

    if (!toggleBtn || !sidebar) return;

    const closeSidebar = () => {
      sidebar.classList.remove("open");
      if (backdrop) backdrop.classList.remove("show");
    };

    toggleBtn.addEventListener("click", () => {
      sidebar.classList.toggle("open");
      if (backdrop) backdrop.classList.toggle("show");
    });

    if (backdrop) {
      backdrop.addEventListener("click", closeSidebar);
    }
  },

  populateSidebarUser() {
    const nameEl = document.getElementById("sidebarUserName");
    const emailEl = document.getElementById("sidebarUserEmail");
    if (!nameEl && !emailEl) return;

    const user = this.getCurrentUser();
    if (nameEl) nameEl.textContent = user.fullName || "Guest Citizen";
    if (emailEl) emailEl.textContent = user.email || "Sign in to sync";
  },

  initPasswordToggles() {
    document.querySelectorAll("[data-toggle-password]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const targetId = btn.getAttribute("data-toggle-password");
        const input = document.getElementById(targetId);
        if (!input) return;

        const isHidden = input.type === "password";
        input.type = isHidden ? "text" : "password";
        const icon = btn.querySelector("i");
        if (icon) {
          icon.classList.toggle("fa-eye", !isHidden);
          icon.classList.toggle("fa-eye-slash", isHidden);
        }
      });
    });
  }
};

document.addEventListener("DOMContentLoaded", () => {
  NyayaUI.initCommonUI();
  NyayaUI.initPasswordToggles();
});
