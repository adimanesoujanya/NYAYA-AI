"""PDF legal document text extraction (PyMuPDF) and plain-language clause analysis."""

import re
from pathlib import Path
from typing import Any, Dict, List

import fitz  # PyMuPDF
from config import Config
from services.summarizer import DocumentSummarizer


class DocumentAnalyzerService:
    """Extracts text from PDF files and breaks down important legal clauses."""

    CLAUSE_RULES = [
        {
            "keywords": ["lock-in", "lock in", "forfeit", "penalty", "liquidated damages"],
            "title": "Lock-In / Penalty Clause",
            "risk": "HIGH",
            "explanation": "Contains strict financial forfeiture or lock-in obligations. Verify notice flexibility and penalty caps before signing.",
        },
        {
            "keywords": ["security deposit", "refund", "sole discretion", "deduct"],
            "title": "Deposit & Deduction Terms",
            "risk": "MEDIUM",
            "explanation": "Check whether exact refund timelines (e.g., within 15–30 days) and itemized deduction criteria are clearly stated.",
        },
        {
            "keywords": ["terminate", "termination", "notice period", "evict"],
            "title": "Termination & Notice Period",
            "risk": "MEDIUM",
            "explanation": "Defines how either party may end the agreement early. Ensure mutual notice periods are balanced.",
        },
        {
            "keywords": ["jurisdiction", "arbitration", "dispute", "governing law"],
            "title": "Dispute Resolution & Jurisdiction",
            "risk": "LOW",
            "explanation": "Specifies which courts or arbitration forum will handle disputes arising under the contract.",
        },
        {
            "keywords": ["confidential", "non-compete", "intellectual property", "indemnify", "indemnity"],
            "title": "Confidentiality / Indemnity / IP Terms",
            "risk": "MEDIUM",
            "explanation": "Places ongoing legal duties on confidentiality, liability indemnification, or ownership of created work.",
        },
    ]

    def __init__(self, summarizer: DocumentSummarizer):
        self.summarizer = summarizer

    def extract_text_from_pdf(self, pdf_path: Path) -> str:
        text_parts: List[str] = []
        with fitz.open(pdf_path) as doc:
            for page in doc:
                text_parts.append(page.get_text("text"))
        return "\n".join(text_parts).strip()

    def analyze_pdf(self, pdf_path: Path) -> Dict[str, Any]:
        extracted_text = self.extract_text_from_pdf(pdf_path)
        if not extracted_text:
            return {
                "extractedCharacters": 0,
                "summary": "The uploaded PDF appears to contain scanned images or empty text layers. OCR is not enabled in this baseline service.",
                "keyDates": [],
                "obligations": [],
                "clauses": [],
                "overallRisk": "LOW",
                "disclaimer": Config.LEGAL_DISCLAIMER,
            }

        summary_data = self.summarizer.summarize(extracted_text)
        clauses = self._identify_clauses(extracted_text)

        overall_risk = "LOW"
        if any(c["riskLevel"] == "HIGH" for c in clauses):
            overall_risk = "HIGH"
        elif any(c["riskLevel"] == "MEDIUM" for c in clauses):
            overall_risk = "MEDIUM"

        return {
            "extractedCharacters": len(extracted_text),
            "summary": summary_data["summary"],
            "keyDates": summary_data["keyDates"],
            "obligations": summary_data["obligations"],
            "clauses": clauses,
            "overallRisk": overall_risk,
            "disclaimer": Config.LEGAL_DISCLAIMER,
        }

    def _identify_clauses(self, text: str) -> List[Dict[str, str]]:
        sentences = [s.strip() for s in re.split(r"(?<=[.!?])\s+|\n+", text) if len(s.strip()) > 25]
        matched_clauses: List[Dict[str, str]] = []
        seen_titles = set()

        for sentence in sentences:
            lower = sentence.lower()
            for rule in self.CLAUSE_RULES:
                if rule["title"] in seen_titles:
                    continue
                if any(kw in lower for kw in rule["keywords"]):
                    seen_titles.add(rule["title"])
                    matched_clauses.append({
                        "clauseTitle": rule["title"],
                        "riskLevel": rule["risk"],
                        "excerpt": sentence[:320],
                        "plainExplanation": rule["explanation"],
                    })

        if not matched_clauses and sentences:
            matched_clauses.append({
                "clauseTitle": "General Document Provision",
                "riskLevel": "LOW",
                "excerpt": sentences[0][:320],
                "plainExplanation": "Standard informational text detected without high-risk penalty keywords.",
            })

        return matched_clauses
