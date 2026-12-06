/* ==========================================================================
   NYAYA AI - Smart Document Analyzer Module (Connected to Spring Boot + PyMuPDF)
   ========================================================================== */

const NyayaDocumentAnalyzer = {
  selectedFile: null,
  selectedFileUrl: null,
  isSampleLoaded: false,

  sampleClauses: [
    {
      clauseTitle: "Clause 4 — Lock-in Period & Early Termination Penalty",
      riskLevel: "MEDIUM",
      excerpt:
        "Tenant shall remain bound for an initial 11-month lock-in period; vacating earlier forfeits the entire 3-month security deposit.",
      plainExplanation:
        "You cannot leave the rented property before 11 months without losing your security deposit. Mutual 1-month or 2-month notice clauses are worth negotiating."
    },
    {
      clauseTitle: "Clause 7 — Security Deposit Refund Timeline",
      riskLevel: "HIGH",
      excerpt:
        "Refund of security deposit shall be processed at the sole discretion of the Landlord after inspecting premises without a fixed deadline.",
      plainExplanation:
        "No exact refund timeline is stated and deductions are left to 'sole discretion'. Request an itemized deduction rule and fixed refund deadline."
    }
  ],

  init() {
    this.bindDropzone();
    this.bindButtons();
  },

  bindDropzone() {
    const dropzone = document.getElementById("dropzoneArea");
    const fileInput = document.getElementById("pdfFileInput");
    if (!dropzone || !fileInput) return;

    dropzone.addEventListener("click", () => fileInput.click());

    fileInput.addEventListener("change", (e) => {
      if (e.target.files && e.target.files[0]) {
        this.handleFileSelection(e.target.files[0]);
      }
    });

    ["dragenter", "dragover"].forEach((evt) => {
      dropzone.addEventListener(evt, (e) => {
        e.preventDefault();
        dropzone.classList.add("drag-over");
      });
    });

    ["dragleave", "drop"].forEach((evt) => {
      dropzone.addEventListener(evt, (e) => {
        e.preventDefault();
        dropzone.classList.remove("drag-over");
      });
    });

    dropzone.addEventListener("drop", (e) => {
      const files = e.dataTransfer?.files;
      if (files && files[0]) {
        this.handleFileSelection(files[0]);
      }
    });
  },

  bindButtons() {
    const analyzeBtn = document.getElementById("analyzeDocBtn");
    const sampleBtn = document.getElementById("loadSampleDocBtn");

    if (analyzeBtn) {
      analyzeBtn.addEventListener("click", () => this.runAnalysis());
    }
    if (sampleBtn) {
      sampleBtn.addEventListener("click", () => this.loadSampleDocument());
    }
  },

  handleFileSelection(file) {
    if (file.type !== "application/pdf" && !file.name.toLowerCase().endsWith(".pdf")) {
      NyayaUI.showToast("Please select a valid PDF (.pdf) document.", "warning");
      return;
    }

    this.selectedFile = file;
    this.isSampleLoaded = false;

    if (this.selectedFileUrl) {
      URL.revokeObjectURL(this.selectedFileUrl);
    }
    this.selectedFileUrl = URL.createObjectURL(file);

    const sizeKB = (file.size / 1024).toFixed(1);
    document.getElementById("selectedFileName").textContent = file.name;
    document.getElementById("selectedFileMeta").textContent = `PDF Document • ${sizeKB} KB • Ready for analysis`;
    document.getElementById("analyzeDocBtn").disabled = false;

    document.getElementById("docPreviewContainer").innerHTML = `
      <iframe src="${this.selectedFileUrl}" title="Uploaded PDF Preview" class="w-100 rounded border border-secondary border-opacity-25" style="height: 360px; background: #fff;"></iframe>
    `;

    NyayaUI.showToast(`Selected file: ${file.name}`, "info");
  },

  loadSampleDocument() {
    this.selectedFile = { name: "Residential_Rental_Agreement_Sample.pdf", size: 184320 };
    this.isSampleLoaded = true;

    document.getElementById("selectedFileName").textContent = this.selectedFile.name;
    document.getElementById("selectedFileMeta").textContent = "Sample Preview • 180.0 KB • Local demo";
    document.getElementById("analyzeDocBtn").disabled = false;

    document.getElementById("docPreviewContainer").innerHTML = `
      <div class="p-3 rounded bg-navy-deep border border-secondary border-opacity-25 small" style="height: 360px; overflow-y: auto;">
        <div class="text-gold fw-bold mb-2">SAMPLE DOCUMENT PREVIEW — LEAVE &amp; LICENSE AGREEMENT</div>
        <p class="mb-2"><strong>1. Parties:</strong> Executed between Landlord (Party A) and Tenant (Party B).</p>
        <p class="mb-2"><strong>4. Lock-in Period:</strong> Tenant shall remain bound for an initial 11-month lock-in period; vacating earlier forfeits the entire 3-month security deposit.</p>
        <p class="mb-2"><strong>7. Security Deposit:</strong> Refund of security deposit shall be processed at the sole discretion of the Landlord without a fixed deadline.</p>
      </div>
    `;
    NyayaUI.showToast("Sample rental agreement loaded.", "info");
  },

  async runAnalysis() {
    if (!this.selectedFile) {
      NyayaUI.showToast("Please upload a PDF file first.", "warning");
      return;
    }

    const resultsArea = document.getElementById("analysisResultsArea");
    resultsArea.innerHTML = `
      <div class="text-center py-5">
        <div class="spinner-border text-warning mb-3" role="status"></div>
        <div class="text-light">Extracting text and analyzing clauses for <strong>${NyayaUI.escapeHtml(this.selectedFile.name)}</strong>...</div>
      </div>
    `;

    if (!this.isSampleLoaded && NyayaUI.isAuthenticated()) {
      try {
        const formData = new FormData();
        formData.append("file", this.selectedFile);

        const res = await NyayaApi.request("/documents/analyze", {
          method: "POST",
          body: formData
        });

        this.renderAnalysisResults(res, false);
        NyayaUI.showToast("PDF analyzed and saved to your account history!", "success");
        return;
      } catch (err) {
        NyayaUI.showToast(err.message || "Document analysis failed.", "error");
        resultsArea.innerHTML = `<div class="alert alert-danger small">${NyayaUI.escapeHtml(err.message)}</div>`;
        return;
      }
    }

    if (!this.isSampleLoaded && !NyayaUI.isAuthenticated()) {
      NyayaUI.showToast("Please sign in to analyze real PDFs on the backend. Showing local sample preview.", "warning");
    }

    setTimeout(() => {
      this.renderAnalysisResults(
        {
          summary: "Sample residential lease containing lock-in forfeiture and discretionary security deposit terms.",
          keyDates: ["11 months"],
          clauses: this.sampleClauses,
          overallRisk: "HIGH"
        },
        true
      );
    }, 450);
  },

  renderAnalysisResults(data, isPreview) {
    const resultsArea = document.getElementById("analysisResultsArea");
    const riskBadgeClass = (lvl) => {
      const upper = (lvl || "LOW").toUpperCase();
      if (upper === "HIGH") return "risk-high";
      if (upper === "MEDIUM") return "risk-medium";
      return "risk-low";
    };

    const clauses = data.clauses || [];
    const keyDates = data.keyDates || [];

    resultsArea.innerHTML = `
      <div class="alert bg-warning bg-opacity-10 border border-warning border-opacity-25 text-light small mb-3">
        <i class="fa-solid ${isPreview ? "fa-flask" : "fa-circle-check"} text-gold me-2"></i>
        <strong>${isPreview ? "Sample Preview Mode:" : "Backend PyMuPDF Analysis:"}</strong>
        ${NyayaUI.escapeHtml(data.summary || "Summary generated.")}
      </div>

      <div class="row g-2 mb-3">
        <div class="col-4">
          <div class="p-2 rounded bg-navy-deep text-center border border-secondary border-opacity-25">
            <div class="small text-light-muted">Clauses Found</div>
            <div class="fw-bold text-gold">${clauses.length}</div>
          </div>
        </div>
        <div class="col-4">
          <div class="p-2 rounded bg-navy-deep text-center border border-secondary border-opacity-25">
            <div class="small text-light-muted">Key Dates / Terms</div>
            <div class="fw-bold text-gold">${keyDates.length ? NyayaUI.escapeHtml(keyDates.slice(0, 2).join(", ")) : "None"}</div>
          </div>
        </div>
        <div class="col-4">
          <div class="p-2 rounded bg-navy-deep text-center border border-secondary border-opacity-25">
            <div class="small text-light-muted">Overall Risk</div>
            <div class="fw-bold text-warning">${NyayaUI.escapeHtml(data.overallRisk || "MEDIUM")}</div>
          </div>
        </div>
      </div>

      ${clauses
        .map(
          (c) => `
        <div class="clause-item">
          <div class="d-flex justify-content-between align-items-start gap-2 mb-2">
            <h3 class="h6 mb-0 text-white">${NyayaUI.escapeHtml(c.clauseTitle)}</h3>
            <span class="risk-badge ${riskBadgeClass(c.riskLevel)}">${NyayaUI.escapeHtml(c.riskLevel)}</span>
          </div>
          <p class="small text-light-muted fst-italic mb-2">"${NyayaUI.escapeHtml(c.excerpt || c.originalExcerpt || "")}"</p>
          <p class="small mb-0"><strong class="text-gold">Plain-Language Explanation:</strong> ${NyayaUI.escapeHtml(c.plainExplanation)}</p>
        </div>
      `
        )
        .join("")}
    `;
  }
};

document.addEventListener("DOMContentLoaded", () => {
  NyayaDocumentAnalyzer.init();
});
