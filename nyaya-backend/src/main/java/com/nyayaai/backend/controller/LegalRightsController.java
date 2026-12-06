package com.nyayaai.backend.controller;

import com.nyayaai.backend.dto.LegalRightDto;
import com.nyayaai.backend.service.LegalRightsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Public REST endpoints serving verified Indian legal rights awareness content.
 */
@RestController
@RequestMapping("/api/legal-rights")
@RequiredArgsConstructor
public class LegalRightsController {

    private final LegalRightsService legalRightsService;

    @GetMapping
    public ResponseEntity<List<LegalRightDto>> getAllLegalRights() {
        return ResponseEntity.ok(legalRightsService.getAllVerifiedRights());
    }

    @GetMapping("/search")
    public ResponseEntity<List<LegalRightDto>> searchLegalRights(@RequestParam(value = "q", required = false) String query) {
        return ResponseEntity.ok(legalRightsService.searchRights(query));
    }

    @GetMapping("/{category}")
    public ResponseEntity<List<LegalRightDto>> getLegalRightsByCategory(@PathVariable String category) {
        return ResponseEntity.ok(legalRightsService.getRightsByCategory(category));
    }
}
