package com.nyayaai.backend.controller;

import com.nyayaai.backend.dto.*;
import com.nyayaai.backend.service.AdminService;
import com.nyayaai.backend.service.FeedbackService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * Role-restricted administrative endpoints for platform management and auditing.
 */
@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final FeedbackService feedbackService;

    @GetMapping("/users")
    public ResponseEntity<List<UserSummaryDto>> getAllUsers() {
        return ResponseEntity.ok(adminService.getAllUsers());
    }

    @PutMapping("/users/{userId}/status")
    public ResponseEntity<UserSummaryDto> updateUserStatus(
            Authentication authentication,
            @PathVariable Long userId,
            @RequestBody Map<String, Boolean> body
    ) {
        boolean active = Boolean.TRUE.equals(body.get("active"));
        return ResponseEntity.ok(adminService.updateUserActiveStatus(authentication.getName(), userId, active));
    }

    @GetMapping("/statistics")
    public ResponseEntity<AdminStatisticsDto> getStatistics() {
        return ResponseEntity.ok(adminService.getPlatformStatistics());
    }

    @PostMapping("/legal-documents")
    public ResponseEntity<LegalRightDto> createLegalDocument(
            Authentication authentication,
            @Valid @RequestBody AdminLegalDocumentRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createLegalDocument(authentication.getName(), request));
    }

    @PutMapping("/legal-documents/{docId}/verify")
    public ResponseEntity<LegalRightDto> verifyLegalDocument(
            Authentication authentication,
            @PathVariable Long docId,
            @RequestParam(defaultValue = "VERIFIED") String status
    ) {
        return ResponseEntity.ok(adminService.updateVerificationStatus(authentication.getName(), docId, status));
    }

    @GetMapping("/feedback")
    public ResponseEntity<List<FeedbackResponseDto>> getAllFeedback() {
        return ResponseEntity.ok(feedbackService.getAllFeedback());
    }

    @GetMapping("/activity")
    public ResponseEntity<List<AdminActivityDto>> getActivityLog() {
        return ResponseEntity.ok(adminService.getAdminActivityLog());
    }
}
