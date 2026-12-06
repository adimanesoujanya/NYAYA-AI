"""Formal Indian complaint letter drafting service."""

from datetime import date
from typing import Dict
from config import Config


class ComplaintGeneratorService:
    """Formats structured Indian grievance drafts based on category and user facts."""

    TEMPLATES: Dict[str, Dict[str, str]] = {
        "consumer": {
            "authority": "The President / Registrar,\nDistrict Consumer Disputes Redressal Commission",
            "subject": "Formal Consumer Complaint under Consumer Protection Act, 2019",
            "statute": "Section 35 of the Consumer Protection Act, 2019",
        },
        "cybercrime": {
            "authority": "The Station House Officer (Cyber Crime Cell) /\nNational Cyber Crime Reporting Portal (cybercrime.gov.in)",
            "subject": "Complaint regarding Cyber Fraud / Unauthorized Digital Transaction",
            "statute": "Sections 66C & 66D of the Information Technology Act, 2000",
        },
        "tenant": {
            "authority": "The Landlord / Property Owner &\nCompetent Rent Authority",
            "subject": "Notice & Grievance regarding Tenancy / Security Deposit Refund",
            "statute": "applicable State Rent Control Laws & Transfer of Property Act, 1882",
        },
        "labour": {
            "authority": "The Labour Commissioner /\nInternal Grievance Redressal Officer",
            "subject": "Workplace Grievance regarding Unpaid Wages / Employment Terms",
            "statute": "applicable Indian Labour Laws",
        },
        "general": {
            "authority": "The Officer-in-Charge /\nCompetent Grievance Redressal Authority",
            "subject": "Formal Grievance Representation",
            "statute": "applicable Indian statutory provisions",
        },
    }

    def generate(self, payload: Dict[str, str]) -> Dict[str, str]:
        category = (payload.get("category") or "general").strip().lower()
        tpl = self.TEMPLATES.get(category, self.TEMPLATES["general"])

        complainant = payload.get("complainantName", "[Complainant Name]").strip()
        contact = payload.get("contact", "[Phone / Email]").strip()
        city = payload.get("city", "[City, State]").strip() or "[City, State]"
        respondent = payload.get("respondentName", "[Opposite Party]").strip()
        incident_date = payload.get("incidentDate") or "[Date of Incident]"
        description = payload.get("description", "").strip()
        relief = payload.get("reliefSought") or "Appropriate inquiry and redressal as per applicable Indian law."

        today_str = date.today().strftime("%d %B %Y")

        draft = (
            f"Date: {today_str}\n"
            f"Place: {city}\n\n"
            f"To,\n{tpl['authority']}\n\n"
            f"Subject: {tpl['subject']} — Against {respondent}\n\n"
            f"Respected Sir / Madam,\n\n"
            f"I, {complainant}, residing at {city} (Contact: {contact}), respectfully submit this complaint "
            f"under {tpl['statute']}:\n\n"
            f"1. Opposite Party / Respondent:\n   {respondent}\n\n"
            f"2. Date of Incident:\n   {incident_date}\n\n"
            f"3. Statement of Facts:\n   {description}\n\n"
            f"4. Relief Requested:\n   {relief}\n\n"
            f"5. Declaration:\n"
            f"   I state that the above details are true to the best of my knowledge and supporting records can be produced.\n\n"
            f"Yours sincerely,\n{complainant}\nContact: {contact}\n"
        )

        return {
            "category": category,
            "draft": draft,
            "disclaimer": Config.LEGAL_DISCLAIMER,
        }
