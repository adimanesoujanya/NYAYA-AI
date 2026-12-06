"""Central configuration for the NYAYA AI Python Flask service."""

import os
from pathlib import Path
from dotenv import load_dotenv

BASE_DIR = Path(__file__).resolve().parent
load_dotenv(BASE_DIR / ".env")


class Config:
    FLASK_ENV = os.getenv("FLASK_ENV", "development")
    PORT = int(os.getenv("FLASK_PORT", "5000"))
    GEMINI_API_KEY = os.getenv("GEMINI_API_KEY", "").strip()
    GEMINI_MODEL = os.getenv("GEMINI_MODEL", "gemini-2.5-flash")
    ALLOWED_ORIGINS = [
        origin.strip()
        for origin in os.getenv("ALLOWED_ORIGINS", "http://localhost:8080").split(",")
        if origin.strip()
    ]
    KNOWLEDGE_BASE_FILE = BASE_DIR / "knowledge_base" / "indian_legal_kb.json"
    UPLOAD_FOLDER = BASE_DIR / "uploads"
    MAX_CONTENT_LENGTH = 10 * 1024 * 1024  # 10 MB PDF limit
    LEGAL_DISCLAIMER = (
        "NYAYA AI provides legal information for educational awareness only "
        "and is not a substitute for advice from a qualified advocate or lawyer."
    )

    @classmethod
    def is_gemini_configured(cls) -> bool:
        return bool(cls.GEMINI_API_KEY)
