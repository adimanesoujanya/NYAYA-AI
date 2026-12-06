"""Document summarization helper extracting concise summaries, key dates, and conditions."""

import re
from typing import Any, Dict, List


class DocumentSummarizer:
    """Summarizes extracted legal text and identifies dates & obligations."""

    DATE_PATTERN = re.compile(
        r"\b(?:\d{1,2}[-/]\d{1,2}[-/]\d{2,4}|"
        r"(?:January|February|March|April|May|June|July|August|September|October|November|December)\s+\d{1,2},?\s+\d{4}|"
        r"\d{1,2}\s+(?:months?|years?|days?))\b",
        re.IGNORECASE,
    )

    def summarize(self, text: str) -> Dict[str, Any]:
        cleaned = re.sub(r"\s+", " ", (text or "")).strip()
        if not cleaned:
            return {
                "summary": "No readable text could be extracted from this PDF.",
                "keyDates": [],
                "obligations": [],
            }

        sentences = [s.strip() for s in re.split(r"(?<=[.!?])\s+", cleaned) if len(s.strip()) > 20]
        summary_sentences = sentences[:4] if sentences else [cleaned[:400]]
        summary_text = " ".join(summary_sentences)

        dates = list(dict.fromkeys(self.DATE_PATTERN.findall(cleaned)))[:8]

        obligation_keywords = ("shall", "must", "liable", "penalty", "forfeit", "terminate", "notice", "deposit", "refund")
        obligations: List[str] = [
            s for s in sentences if any(kw in s.lower() for kw in obligation_keywords)
        ][:5]

        return {
            "summary": summary_text,
            "keyDates": dates,
            "obligations": obligations,
        }
