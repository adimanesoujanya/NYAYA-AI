"""Main Flask application entry point for NYAYA AI Python AI Service."""

from flask import Flask, jsonify
from flask_cors import CORS

from config import Config
from routes.chatbot_routes import chatbot_bp
from routes.complaint_routes import complaint_bp
from routes.document_routes import document_bp
from services.legal_retriever import LegalRetriever


def create_app() -> Flask:
    app = Flask(__name__)
    app.config["MAX_CONTENT_LENGTH"] = Config.MAX_CONTENT_LENGTH

    CORS(app, resources={r"/ai/*": {"origins": Config.ALLOWED_ORIGINS}})

    app.register_blueprint(chatbot_bp)
    app.register_blueprint(document_bp)
    app.register_blueprint(complaint_bp)

    @app.get("/health")
    def health():
        retriever = LegalRetriever(Config.KNOWLEDGE_BASE_FILE)
        return jsonify({
            "status": "UP",
            "service": "nyaya-ai-service",
            "geminiConfigured": Config.is_gemini_configured(),
            "knowledgeBaseCount": len(retriever.documents),
            "disclaimer": Config.LEGAL_DISCLAIMER,
        }), 200

    @app.errorhandler(413)
    def file_too_large(_err):
        return jsonify({"error": "PDF file exceeds the maximum allowed size of 10 MB."}), 413

    return app


app = create_app()

if __name__ == "__main__":
    app.run(host="0.0.0.0", port=Config.PORT, debug=(Config.FLASK_ENV == "development"))
