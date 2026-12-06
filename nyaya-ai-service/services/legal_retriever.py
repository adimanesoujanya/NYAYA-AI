"""RAG retrieval engine over verified Indian legal knowledge records."""

import json
import math
import re
from collections import Counter
from pathlib import Path
from typing import Any, Dict, List


class LegalRetriever:
    """Retrieves top matching verified Indian legal documents using TF-IDF similarity."""

    def __init__(self, kb_path: Path):
        self.kb_path = kb_path
        self.documents: List[Dict[str, Any]] = self._load_documents()
        self.idf = self._compute_idf()

    def _load_documents(self) -> List[Dict[str, Any]]:
        if not self.kb_path.exists():
            return []
        with open(self.kb_path, "r", encoding="utf-8") as f:
            return json.load(f)

    @staticmethod
    def _tokenize(text: str) -> List[str]:
        return re.findall(r"[a-z0-9]+", (text or "").lower())

    def _doc_tokens(self, doc: Dict[str, Any]) -> List[str]:
        combined = " ".join([
            doc.get("category", ""),
            doc.get("title", ""),
            doc.get("statute", ""),
            doc.get("section", ""),
            " ".join(doc.get("keywords", [])),
            doc.get("summary", ""),
        ])
        return self._tokenize(combined)

    def _compute_idf(self) -> Dict[str, float]:
        total_docs = max(len(self.documents), 1)
        doc_freq: Counter = Counter()
        for doc in self.documents:
            for token in set(self._doc_tokens(doc)):
                doc_freq[token] += 1
        return {
            token: math.log((total_docs + 1) / (freq + 1)) + 1.0
            for token, freq in doc_freq.items()
        }

    def retrieve(self, query: str, top_k: int = 3) -> List[Dict[str, Any]]:
        query_tokens = self._tokenize(query)
        if not query_tokens or not self.documents:
            return []

        query_counts = Counter(query_tokens)
        scored = []

        for doc in self.documents:
            tokens = self._doc_tokens(doc)
            if not tokens:
                continue
            doc_counts = Counter(tokens)
            score = 0.0
            for token, q_tf in query_counts.items():
                if token in doc_counts:
                    idf = self.idf.get(token, 1.0)
                    score += (1 + math.log(doc_counts[token])) * idf * q_tf

            # Bonus weight for direct keyword overlap
            keyword_set = {k.lower() for k in doc.get("keywords", [])}
            overlap = sum(1 for qt in query_tokens if qt in keyword_set)
            score += overlap * 1.5

            if score > 0:
                scored.append((score, doc))

        scored.sort(key=lambda item: item[0], reverse=True)
        return [doc for _, doc in scored[:top_k]]
