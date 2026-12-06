"""AI Legal Chatbot service combining verified RAG retrieval with Google Gemini."""

from typing import Any, Dict, List
from config import Config
from services.legal_retriever import LegalRetriever


class ChatbotService:
    """Generates citation-backed Indian legal awareness responses."""

    def __init__(self, retriever: LegalRetriever):
        self.retriever = retriever

    def answer_question(self, query: str, history: List[Dict[str, str]] | None = None) -> Dict[str, Any]:
        cleaned_query = (query or "").strip()
        if not cleaned_query:
            return {
                "answer": "Please enter a legal question related to Indian laws or citizen rights.",
                "citations": [],
                "mode": "validation",
                "disclaimer": Config.LEGAL_DISCLAIMER,
            }

        retrieved_docs = self.retriever.retrieve(cleaned_query, top_k=3)
        citations = [
            {
                "statute": doc["statute"],
                "section": doc["section"],
                "summary": doc["summary"],
                "sourceUrl": doc["source_url"],
                "helpline": doc.get("helpline", ""),
            }
            for doc in retrieved_docs
        ]

        if Config.is_gemini_configured():
            gemini_answer = self._generate_with_gemini(cleaned_query, retrieved_docs, history or [])
            if gemini_answer:
                return {
                    "answer": gemini_answer,
                    "citations": citations,
                    "mode": "gemini-rag",
                    "disclaimer": Config.LEGAL_DISCLAIMER,
                }

        # Safe RAG knowledge-base grounded response when GEMINI_API_KEY is not configured
        if retrieved_docs:
            primary = retrieved_docs[0]
            answer = (
                f"Based on verified Indian legal information ({primary['statute']}, {primary['section']}): "
                f"{primary['summary']}"
            )
            if primary.get("helpline"):
                answer += f" Official Helpline: {primary['helpline']}."
            mode = "rag-knowledge-base"
        else:
            answer = (
                "I could not find a verified statutory match in the local Indian legal knowledge base for that specific query. "
                "Please avoid relying on unverified legal assumptions and consider consulting a qualified advocate or calling "
                "NALSA Free Legal Aid at 15100."
            )
            mode = "safe-fallback"

        return {
            "answer": answer,
            "citations": citations,
            "mode": mode,
            "disclaimer": Config.LEGAL_DISCLAIMER,
        }

    def _generate_with_gemini(
        self,
        query: str,
        retrieved_docs: List[Dict[str, Any]],
        history: List[Dict[str, str]],
    ) -> str | None:
        try:
            from google import genai

            context_blocks = []
            for doc in retrieved_docs:
                context_blocks.append(
                    f"- Statute: {doc['statute']} ({doc['section']})\n"
                    f"  Summary: {doc['summary']}\n"
                    f"  Source: {doc['source_url']}"
                )
            rag_context = "\n".join(context_blocks) if context_blocks else "No matching local statute record found."

            history_text = "\n".join(
                f"{m.get('sender', 'USER')}: {m.get('text', '')}" for m in history[-6:]
            )

            prompt = (
                "You are NYAYA AI, an Indian legal information assistant for citizen awareness.\n"
                "Rules:\n"
                "1. Answer clearly in plain, accessible English.\n"
                "2. Ground your response in the verified Indian legal context below. NEVER invent legal sections, judgments, or case numbers.\n"
                "3. If the question is outside the context or uncertain, clearly state that a qualified advocate should be consulted.\n"
                "4. Keep the response concise (under 180 words) and include relevant official Indian helplines if applicable.\n\n"
                f"Verified Legal Context:\n{rag_context}\n\n"
                f"Recent Conversation:\n{history_text}\n\n"
                f"Citizen Question: {query}"
            )

            client = genai.Client(api_key=Config.GEMINI_API_KEY)
            response = client.models.generate_content(
                model=Config.GEMINI_MODEL,
                contents=prompt,
            )
            return (response.text or "").strip() or None
        except Exception:
            return None
