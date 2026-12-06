package com.nyayaai.backend.service;

import com.nyayaai.backend.dto.LegalRightDto;
import com.nyayaai.backend.exception.ResourceNotFoundException;
import com.nyayaai.backend.model.LegalDocument;
import com.nyayaai.backend.repository.LegalDocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Provides verified Indian legal rights awareness content from MySQL knowledge records.
 */
@Service
@RequiredArgsConstructor
public class LegalRightsService {

    private static final String VERIFIED_STATUS = "VERIFIED";

    private static final Map<String, String> CATEGORY_ALIASES = Map.ofEntries(
            Map.entry("fundamental", "Fundamental Rights"),
            Map.entry("fundamental-rights", "Fundamental Rights"),
            Map.entry("women", "Women's Rights"),
            Map.entry("womens-rights", "Women's Rights"),
            Map.entry("consumer", "Consumer Rights"),
            Map.entry("consumer-rights", "Consumer Rights"),
            Map.entry("cyber", "Cybercrime Awareness"),
            Map.entry("cybercrime", "Cybercrime Awareness"),
            Map.entry("cybercrime-awareness", "Cybercrime Awareness"),
            Map.entry("labour", "Labour Rights"),
            Map.entry("labor", "Labour Rights"),
            Map.entry("labour-rights", "Labour Rights"),
            Map.entry("constitutional", "Constitutional Rights"),
            Map.entry("constitutional-rights", "Constitutional Rights")
    );

    private final LegalDocumentRepository legalDocumentRepository;

    @Transactional(readOnly = true)
    public List<LegalRightDto> getAllVerifiedRights() {
        return legalDocumentRepository.findByVerificationStatusOrderByCategoryAsc(VERIFIED_STATUS)
                .stream()
                .map(LegalRightDto::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LegalRightDto> getRightsByCategory(String categoryOrSlug) {
        String key = categoryOrSlug == null ? "" : categoryOrSlug.trim().toLowerCase();
        String resolvedCategory = CATEGORY_ALIASES.getOrDefault(key, categoryOrSlug.trim());

        List<LegalDocument> docs = legalDocumentRepository
                .findByCategoryIgnoreCaseAndVerificationStatus(resolvedCategory, VERIFIED_STATUS);

        if (docs.isEmpty()) {
            throw new ResourceNotFoundException("No verified legal rights records found for category: " + categoryOrSlug);
        }

        return docs.stream().map(LegalRightDto::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public List<LegalRightDto> searchRights(String query) {
        if (query == null || query.isBlank()) {
            return getAllVerifiedRights();
        }
        return legalDocumentRepository.searchVerified(query.trim())
                .stream()
                .map(LegalRightDto::fromEntity)
                .toList();
    }
}
