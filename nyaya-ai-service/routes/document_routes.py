"""Flask routes for PDF document extraction, analysis, and summarization."""

import uuid
from pathlib import Path
from flask import Blueprint, jsonify, request
from werkzeug.utils import secure_filename

from config import Config
from services.document_analyzer import DocumentAnalyzerService
from services.summarizer import DocumentSummarizer

document_bp = Blueprint("document_bp", __name__)
_summarizer = DocumentSummarizer()
_analyzer = DocumentAnalyzerService(_summarizer)


@document_bp.post("/ai/documents/analyze")
def analyze_document():
    if "file" not in request.files:
        return jsonify({"error": "No PDF file provided under form field 'file'."}), 400

    file = request.files["file"]
    if not file or not file.filename:
        return jsonify({"error": "Uploaded filename is empty."}), 400

    safe_name = secure_filename(file.filename)
    if not safe_name.lower().endswith(".pdf"):
        return jsonify({"error": "Only PDF (.pdf) documents are supported."}), 400

    Config.UPLOAD_FOLDER.mkdir(parents=True, exist_ok=True)
    temp_path = Path(Config.UPLOAD_FOLDER) / f"{uuid.uuid4().hex}_{safe_name}"

    try:
        file.save(temp_path)
        analysis = _analyzer.analyze_pdf(temp_path)
        return jsonify(analysis), 200
    finally:
        if temp_path.exists():
            temp_path.unlink(missing_ok=True)
