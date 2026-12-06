/* ==========================================================================
   NYAYA AI - Complaint Generator Module (Connected to Spring Boot + Flask)
   ========================================================================== */

const NyayaComplaint = {
  templates: {
    consumer: {
      authority: "The President / Registrar,\nDistrict Consumer Disputes Redressal Commission",
      subjectPrefix: "Formal Complaint under Consumer Protection Act, 2019 regarding",
      actReference: "Section 35 of the Consumer Protection Act, 2019"
    },
    cybercrime: {
      authority: "The Station House Officer (Cyber Crime Cell) /\nNational Cyber Crime Reporting Portal (cybercrime.gov.in)",
      subjectPrefix: "Complaint regarding Cyber Fraud / Unauthorized Digital Transaction —",
      actReference: "Sections 66C & 66D of the Information Technology Act, 2000"
    },
    tenant: {
      authority: "The Landlord / Property Owner &\nCompetent Rent Authority",
      subjectPrefix: "Formal Notice & Complaint for Non-Refund of Security Deposit —",
      actReference: "applicable State Rent Control Laws & Transfer of Property Act, 1882"
    },
    labour: {
      authority: "The Labour Commissioner /\nInternal Grievance Redressal Officer",
      subjectPrefix: "Grievance regarding Unpaid Wages / Workplace Rights Violation —",
      actReference: "applicable Indian Labour Laws"
    },
    general: {
      authority: "The Officer-in-Charge /\nCompetent Grievance Redressal Authority",
      subjectPrefix: "Formal Representation & Grievance Complaint regarding",
      actReference: "applicable Indian statutory provisions"
    }
  },

  init() {
    this.prefillUser();
    this.bindForm();
    this.bindActions();
  },

  prefillUser() {
    const user = NyayaUI.getCurrentUser();
    const nameInput = document.getElementById("compName");
    const contactInput = document.getElementById("compContact");
    const cityInput = document.getElementById("compCity");

    if (nameInput && !nameInput.value && user.fullName && user.loggedIn) nameInput.value = user.fullName;
    if (contactInput && !contactInput.value && user.phone && user.loggedIn) contactInput.value = user.phone;
    if (cityInput && !cityInput.value && user.city && user.loggedIn) cityInput.value = user.city;
  },

  bindForm() {
    const form = document.getElementById("complaintForm");
    if (!form) return;

    form.addEventListener("submit", async (e) => {
      e.preventDefault();
      const data = {
        complainantName: document.getElementById("compName").value.trim(),
        contact: document.getElementById("compContact").value.trim(),
        city: document.getElementById("compCity").value.trim(),
        category: document.getElementById("compCategory").value,
        respondentName: document.getElementById("compRespondent").value.trim(),
        incidentDate: document.getElementById("compDate").value || null,
        description: document.getElementById("compDescription").value.trim(),
        reliefSought: document.getElementById("compRelief").value.trim()
      };

      if (!data.complainantName || !data.category || !data.respondentName || data.description.length < 15) {
        NyayaUI.showToast("Please fill in your name, category, opposite party, and a clear description (min. 15 characters).", "warning");
        return;
      }

      const previewEl = document.getElementById("complaintPreview");
      if (NyayaUI.isAuthenticated()) {
        try {
          const res = await NyayaApi.request("/complaints/generate", {
            method: "POST",
            body: JSON.stringify(data)
          });
          previewEl.textContent = res.generatedDraft;
          document.getElementById("copyDraftBtn").disabled = false;
          document.getElementById("downloadDraftBtn").disabled = false;
          NyayaUI.showToast("Complaint draft generated and saved to your account!", "success");
          return;
        } catch (err) {
          NyayaUI.showToast(err.message || "Backend error; using local template.", "warning");
        }
      } else {
        NyayaUI.showToast("Generated locally. Sign in to save complaint drafts to MySQL.", "info");
      }

      previewEl.textContent = this.buildLocalDraft(data);
      document.getElementById("copyDraftBtn").disabled = false;
      document.getElementById("downloadDraftBtn").disabled = false;
    });
  },

  buildLocalDraft(data) {
    const tpl = this.templates[data.category] || this.templates.general;
    const today = new Date().toLocaleDateString("en-IN", { day: "2-digit", month: "long", year: "numeric" });
    return `Date: ${today}\nPlace: ${data.city || "[City, State]"}\n\nTo,\n${tpl.authority}\n\nSubject: ${tpl.subjectPrefix} ${data.respondentName}\n\nRespected Sir / Madam,\n\nI, ${data.complainantName} (Contact: ${data.contact}), submit this formal complaint under ${tpl.actReference}:\n\n1. Respondent: ${data.respondentName}\n2. Incident Date: ${data.incidentDate || "[Date]"}\n3. Facts: ${data.description}\n4. Relief Requested: ${data.reliefSought || "Appropriate redressal as per applicable law."}\n\nYours sincerely,\n${data.complainantName}`;
  },

  bindActions() {
    const copyBtn = document.getElementById("copyDraftBtn");
    const downloadBtn = document.getElementById("downloadDraftBtn");
    const previewEl = document.getElementById("complaintPreview");

    if (copyBtn && previewEl) {
      copyBtn.addEventListener("click", async () => {
        try {
          await navigator.clipboard.writeText(previewEl.textContent);
          NyayaUI.showToast("Complaint draft copied to clipboard.", "success");
        } catch {
          NyayaUI.showToast("Copy failed—please select and copy manually.", "warning");
        }
      });
    }

    if (downloadBtn && previewEl) {
      downloadBtn.addEventListener("click", () => {
        const blob = new Blob([previewEl.textContent], { type: "text/plain;charset=utf-8" });
        const url = URL.createObjectURL(blob);
        const link = document.createElement("a");
        link.href = url;
        link.download = `NYAYA-AI-Complaint-${Date.now()}.txt`;
        document.body.appendChild(link);
        link.click();
        link.remove();
        URL.revokeObjectURL(url);
        NyayaUI.showToast("Complaint draft downloaded as .txt file.", "success");
      });
    }
  }
};

document.addEventListener("DOMContentLoaded", () => {
  NyayaComplaint.init();
});
