"""Flask routes for formal complaint draft generation."""

from flask import Blueprint, jsonify, request
from services.complaint_generator import ComplaintGeneratorService

complaint_bp = Blueprint("complaint_bp", __name__)
_complaint_service = ComplaintGeneratorService()


@complaint_bp.post("/ai/complaints/generate")
def generate_complaint():
    data = request.get_json(silent=True) or {}
    if not (data.get("description") or "").strip():
        return jsonify({"error": "Field 'description' is required."}), 400

    result = _complaint_service.generate(data)
    return jsonify(result), 200
