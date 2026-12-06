/* ==========================================================================
   NYAYA AI - AI Legal Assistant Module (Connected to Spring Boot + Flask RAG)
   ========================================================================== */

const NyayaChatbot = {
  activeSessionId: null,
  sessions: [],
  activeMessages: [],

  init() {
    this.bindEvents();
    this.loadSessions();
  },

  async loadSessions() {
    if (NyayaUI.isAuthenticated()) {
      try {
        const history = await NyayaApi.request("/chat/history");
        this.sessions = history.map((s) => ({
          id: s.id,
          title: s.title,
          date: s.updatedAt ? new Date(s.updatedAt).toLocaleDateString("en-IN") : "Saved"
        }));

        if (this.sessions.length > 0) {
          await this.selectSession(this.sessions[0].id);
        } else {
          this.startNewDraftSession();
        }
        this.renderHistoryList();
        return;
      } catch (err) {
        NyayaUI.showToast("Unable to load saved chats from server. Using local preview.", "warning");
      }
    }

    // Guest / unauthenticated fallback view
    this.sessions = [];
    this.startNewDraftSession(true);
    this.renderHistoryList();
  },

  startNewDraftSession(isGuest = false) {
    this.activeSessionId = null;
    this.activeMessages = [
      {
        senderType: "AI",
        messageText: isGuest
          ? "Namaste! Sign in to save conversations in MySQL and query the Spring Boot + Python RAG AI service, or ask a question to preview."
          : "Started a new legal consultation. Ask your question about Indian laws, rights, or legal procedures below.",
        citations: []
      }
    ];
    this.renderHistoryList();
    this.renderActiveSession();
  },

  async selectSession(sessionId) {
    try {
      const detail = await NyayaApi.request(`/chat/sessions/${sessionId}`);
      this.activeSessionId = detail.id;
      this.activeMessages = detail.messages || [];
      this.renderHistoryList();
      this.renderActiveSession();
    } catch (err) {
      NyayaUI.showToast(err.message || "Failed to load conversation.", "error");
    }
  },

  async deleteSession(sessionId, event) {
    event.stopPropagation();
    try {
      await NyayaApi.request(`/chat/sessions/${sessionId}`, { method: "DELETE" });
      this.sessions = this.sessions.filter((s) => s.id !== sessionId);
      if (this.activeSessionId === sessionId) {
        if (this.sessions.length > 0) {
          await this.selectSession(this.sessions[0].id);
        } else {
          this.startNewDraftSession();
        }
      } else {
        this.renderHistoryList();
      }
      NyayaUI.showToast("Chat session deleted.", "info");
    } catch (err) {
      NyayaUI.showToast(err.message || "Could not delete chat session.", "error");
    }
  },

  bindEvents() {
    const form = document.getElementById("chatForm");
    const input = document.getElementById("chatInput");
    const newChatBtn = document.getElementById("newChatBtn");

    if (form && input) {
      form.addEventListener("submit", (e) => {
        e.preventDefault();
        const query = input.value.trim();
        if (!query) return;
        input.value = "";
        this.handleUserMessage(query);
      });
    }

    if (newChatBtn) {
      newChatBtn.addEventListener("click", () => this.startNewDraftSession(!NyayaUI.isAuthenticated()));
    }

    document.querySelectorAll("[data-suggested-question]").forEach((chip) => {
      chip.addEventListener("click", () => {
        const q = chip.getAttribute("data-suggested-question");
        if (q) this.handleUserMessage(q);
      });
    });
  },

  async handleUserMessage(query) {
    if (!NyayaUI.isAuthenticated()) {
      NyayaUI.showToast("Please sign in to send queries to the NYAYA AI backend.", "warning");
      return;
    }

    this.activeMessages.push({ senderType: "USER", messageText: query, citations: [] });
    this.renderActiveSession();

    try {
      const payload = { query };
      if (this.activeSessionId) {
        payload.sessionId = this.activeSessionId;
      }

      const res = await NyayaApi.request("/chat/message", {
        method: "POST",
        body: JSON.stringify(payload)
      });

      this.activeSessionId = res.sessionId;
      // Replace optimistic user message with persisted server messages
      this.activeMessages.pop();
      this.activeMessages.push(res.userMessage);
      this.activeMessages.push(res.aiMessage);

      const exists = this.sessions.some((s) => s.id === res.sessionId);
      if (!exists) {
        this.sessions.unshift({
          id: res.sessionId,
          title: res.sessionTitle,
          date: new Date().toLocaleDateString("en-IN")
        });
      }

      this.renderHistoryList();
      this.renderActiveSession();
    } catch (err) {
      this.activeMessages.pop();
      this.renderActiveSession();
      NyayaUI.showToast(err.message || "Failed to contact AI Legal Assistant.", "error");
    }
  },

  renderHistoryList() {
    const container = document.getElementById("chatHistoryList");
    if (!container) return;

    if (this.sessions.length === 0) {
      container.innerHTML = `<p class="small text-light-muted px-1">No saved sessions yet.</p>`;
      return;
    }

    container.innerHTML = this.sessions
      .map(
        (s) => `
      <div class="chat-history-item d-flex justify-content-between align-items-center gap-2 ${s.id === this.activeSessionId ? "active" : ""}" data-session-id="${s.id}">
        <div class="min-w-0">
          <div class="fw-semibold small text-white text-truncate">${NyayaUI.escapeHtml(s.title)}</div>
          <div class="text-light-muted" style="font-size: 0.74rem;">${NyayaUI.escapeHtml(s.date)}</div>
        </div>
        <button type="button" class="btn btn-link btn-sm text-light-muted p-0 delete-chat-btn" data-delete-id="${s.id}" title="Delete chat">
          <i class="fa-solid fa-trash-can"></i>
        </button>
      </div>
    `
      )
      .join("");

    container.querySelectorAll("[data-session-id]").forEach((item) => {
      item.addEventListener("click", () => {
        const id = Number(item.getAttribute("data-session-id"));
        this.selectSession(id);
      });
    });

    container.querySelectorAll("[data-delete-id]").forEach((btn) => {
      btn.addEventListener("click", (e) => {
        const id = Number(btn.getAttribute("data-delete-id"));
        this.deleteSession(id, e);
      });
    });
  },

  renderActiveSession() {
    const messagesBox = document.getElementById("chatMessages");
    const citationsPanel = document.getElementById("citationsPanel");
    if (!messagesBox) return;

    messagesBox.innerHTML = this.activeMessages
      .map((m) => {
        if (m.senderType === "USER") {
          return `<div class="chat-bubble user">${NyayaUI.escapeHtml(m.messageText)}</div>`;
        }
        const inlineRef =
          m.citations && m.citations.length
            ? `<div class="citation-box"><strong class="text-gold">Referenced Statutes:</strong> ${m.citations
                .map((c) => `${NyayaUI.escapeHtml(c.statute)} (${NyayaUI.escapeHtml(c.section)})`)
                .join(" • ")}</div>`
            : "";
        return `<div class="chat-bubble ai">
          <div class="small text-gold fw-bold mb-1"><i class="fa-solid fa-scale-balanced me-1"></i> NYAYA AI</div>
          <div>${NyayaUI.escapeHtml(m.messageText)}</div>
          ${inlineRef}
        </div>`;
      })
      .join("");

    messagesBox.scrollTop = messagesBox.scrollHeight;

    if (citationsPanel) {
      const lastAiMsg = [...this.activeMessages]
        .reverse()
        .find((m) => m.senderType === "AI" && m.citations && m.citations.length > 0);
      if (lastAiMsg) {
        citationsPanel.innerHTML = lastAiMsg.citations
          .map(
            (c) => `
          <div class="clause-item mb-2">
            <div class="fw-bold text-gold small">${NyayaUI.escapeHtml(c.statute)}</div>
            <div class="badge bg-warning bg-opacity-10 text-gold border border-warning border-opacity-25 my-1">${NyayaUI.escapeHtml(c.section)}</div>
            <p class="small text-light-muted mb-1">${NyayaUI.escapeHtml(c.summary)}</p>
            ${c.helpline ? `<div class="small text-gold">${NyayaUI.escapeHtml(c.helpline)}</div>` : ""}
          </div>
        `
          )
          .join("");
      } else {
        citationsPanel.innerHTML = `<p class="small text-light-muted mb-0">Ask a legal question to inspect referenced Indian Acts and constitutional articles here.</p>`;
      }
    }
  }
};

document.addEventListener("DOMContentLoaded", () => {
  NyayaChatbot.init();
});
