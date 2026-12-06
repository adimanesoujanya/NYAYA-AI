"""Flask routes for AI Legal Assistant."""

from flask import Blueprint, jsonify, request
from config import Config
from services.chatbot_service import ChatbotService
from services.legal_retriever import LegalRetriever

chatbot_bp = Blueprint("chatbot_bp", __name__)
_retriever = LegalRetriever(Config.KNOWLEDGE_BASE_FILE)
_chatbot_service = ChatbotService(_retriever)


@chatbot_bp.post("/ai/chat")
def ask_legal_question():
    data = request.get_json(silent=True) or {}
    query = (data.get("query") or "").strip()
    history = data.get("history") or []

    if not query:
        return jsonify({"error": "Field 'query' is required."}), 400

    result = _chatbot_service.answer_question(query, history)
    return jsonify(result), 200
