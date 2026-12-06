"""Automated unit & route tests for the NYAYA AI Python Flask service."""

import io
import unittest
import fitz

from app import create_app


class NyayaFlaskServiceTests(unittest.TestCase):
    def setUp(self):
        self.app = create_app()
        self.client = self.app.test_client()

    def test_health_endpoint(self):
        resp = self.client.get("/health")
        self.assertEqual(resp.status_code, 200)
        data = resp.get_json()
        self.assertEqual(data["status"], "UP")
        self.assertGreaterEqual(data["knowledgeBaseCount"], 8)

    def test_chatbot_rag_retrieval(self):
        resp = self.client.post("/ai/chat", json={"query": "I lost money in UPI fraud, how do I report cybercrime?"})
        self.assertEqual(resp.status_code, 200)
        data = resp.get_json()
        self.assertIn("1930", data["answer"])
        self.assertGreater(len(data["citations"]), 0)

    def test_pdf_analyzer_extracts_clauses(self):
        # Generate an in-memory PDF using PyMuPDF
        pdf_doc = fitz.open()
        page = pdf_doc.new_page()
        page.insert_text(
            (72, 72),
            "RESIDENTIAL RENTAL AGREEMENT.\n"
            "Clause 4: Tenant agrees to an 11-month lock-in period and shall forfeit the security deposit on early exit.\n"
            "Clause 8: Any dispute shall be subject to Bengaluru court jurisdiction.",
        )
        pdf_bytes = pdf_doc.tobytes()
        pdf_doc.close()

        resp = self.client.post(
            "/ai/documents/analyze",
            data={"file": (io.BytesIO(pdf_bytes), "sample_lease.pdf")},
            content_type="multipart/form-data",
        )
        self.assertEqual(resp.status_code, 200)
        data = resp.get_json()
        self.assertGreater(data["extractedCharacters"], 50)
        self.assertEqual(data["overallRisk"], "HIGH")
        self.assertGreaterEqual(len(data["clauses"]), 2)

    def test_complaint_generation(self):
        resp = self.client.post(
            "/ai/complaints/generate",
            json={
                "category": "consumer",
                "complainantName": "Aarav Sharma",
                "contact": "9876543210",
                "city": "Bengaluru",
                "respondentName": "ABC Retail Pvt Ltd",
                "incidentDate": "2026-11-20",
                "description": "Defective laptop delivered and refund refused despite repeated emails.",
                "reliefSought": "Full refund of Rs. 55,000",
            },
        )
        self.assertEqual(resp.status_code, 200)
        data = resp.get_json()
        self.assertIn("Consumer Protection Act, 2019", data["draft"])
        self.assertIn("ABC Retail Pvt Ltd", data["draft"])


if __name__ == "__main__":
    unittest.main()
