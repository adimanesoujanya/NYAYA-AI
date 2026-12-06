package com.nyayaai.backend.service;

import com.nyayaai.backend.dto.*;
import com.nyayaai.backend.exception.ApiException;
import com.nyayaai.backend.exception.ResourceNotFoundException;
import com.nyayaai.backend.model.AdminActivity;
import com.nyayaai.backend.model.LegalDocument;
import com.nyayaai.backend.model.User;
import com.nyayaai.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Administrative management operations: user directory, account status control,
 * legal knowledge verification, platform statistics, and activity auditing.
 */
@Service
@RequiredArgsConstructor
public class AdminService {

    private static final Set<String> VALID_VERIFICATION_STATUSES = Set.of("VERIFIED", "PENDING", "ARCHIVED");

    private final UserService userService;
    private final UserRepository userRepository;
    private final ChatSessionRepository chatSessionRepository;
    private final UploadedDocumentRepository uploadedDocumentRepository;
    private final ComplaintRepository complaintRepository;
    private final FeedbackRepository feedbackRepository;
    private final LegalDocumentRepository legalDocumentRepository;
    private final AdminActivityRepository adminActivityRepository;

    @Transactional(readOnly = true)
    public List<UserSummaryDto> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(UserSummaryDto::fromEntity)
                .toList();
    }

    @Transactional
    public UserSummaryDto updateUserActiveStatus(String adminEmail, Long targetUserId, boolean active) {
        User admin = userService.getActiveUserByEmail(adminEmail);
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Target user not found."));

        if (admin.getId().equals(target.getId()) && !active) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Admin cannot deactivate their own active account.");
        }

        target.setIsActive(active);
        User updated = userRepository.save(target);

        recordActivity(admin, "USER_STATUS_UPDATE", "USER", target.getId(),
                "Set isActive=" + active + " for user " + target.getEmail());

        return UserSummaryDto.fromEntity(updated);
    }

    @Transactional(readOnly = true)
    public AdminStatisticsDto getPlatformStatistics() {
        long activeUsers = userRepository.findAll().stream()
                .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                .count();
        long verifiedDocs = legalDocumentRepository
                .findByVerificationStatusOrderByCategoryAsc("VERIFIED").size();

        return AdminStatisticsDto.builder()
                .totalUsers(userRepository.count())
                .activeUsers(activeUsers)
                .totalChatSessions(chatSessionRepository.count())
                .totalUploadedDocuments(uploadedDocumentRepository.count())
                .totalComplaints(complaintRepository.count())
                .totalFeedback(feedbackRepository.count())
                .verifiedLegalDocuments(verifiedDocs)
                .build();
    }

    @Transactional
    public LegalRightDto createLegalDocument(String adminEmail, AdminLegalDocumentRequest request) {
        User admin = userService.getActiveUserByEmail(adminEmail);

        String status = (request.getVerificationStatus() != null && !request.getVerificationStatus().isBlank())
                ? request.getVerificationStatus().trim().toUpperCase()
                : "VERIFIED";
        if (!VALID_VERIFICATION_STATUSES.contains(status)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid verificationStatus. Allowed: VERIFIED, PENDING, ARCHIVED.");
        }

        LegalDocument saved = legalDocumentRepository.save(LegalDocument.builder()
                .category(request.getCategory().trim())
                .title(request.getTitle().trim())
                .statuteName(request.getStatuteName().trim())
                .sectionRef(request.getSectionRef() != null ? request.getSectionRef().trim() : null)
                .summary(request.getSummary().trim())
                .content(request.getContent().trim())
                .sourceUrl(request.getSourceUrl().trim())
                .helpline(request.getHelpline() != null ? request.getHelpline().trim() : null)
                .verificationStatus(status)
                .lastVerifiedAt("VERIFIED".equals(status) ? LocalDate.now() : null)
                .createdBy(admin)
                .build());

        recordActivity(admin, "CREATE_LEGAL_DOCUMENT", "LEGAL_DOCUMENT", saved.getId(),
                "Added legal record: " + saved.getTitle());

        return LegalRightDto.fromEntity(saved);
    }

    @Transactional
    public LegalRightDto updateVerificationStatus(String adminEmail, Long documentId, String statusInput) {
        User admin = userService.getActiveUserByEmail(adminEmail);
        String status = statusInput == null ? "" : statusInput.trim().toUpperCase();
        if (!VALID_VERIFICATION_STATUSES.contains(status)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid verification status. Allowed: VERIFIED, PENDING, ARCHIVED.");
        }

        LegalDocument doc = legalDocumentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Legal knowledge record not found."));

        doc.setVerificationStatus(status);
        if ("VERIFIED".equals(status)) {
            doc.setLastVerifiedAt(LocalDate.now());
        }
        LegalDocument updated = legalDocumentRepository.save(doc);

        recordActivity(admin, "VERIFY_LEGAL_DOCUMENT", "LEGAL_DOCUMENT", updated.getId(),
                "Updated verificationStatus to " + status);

        return LegalRightDto.fromEntity(updated);
    }

    @Transactional(readOnly = true)
    public List<AdminActivityDto> getAdminActivityLog() {
        return adminActivityRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(AdminActivityDto::fromEntity)
                .toList();
    }

    private void recordActivity(User admin, String actionType, String targetEntity, Long targetId, String details) {
        adminActivityRepository.save(AdminActivity.builder()
                .adminUser(admin)
                .actionType(actionType)
                .targetEntity(targetEntity)
                .targetId(targetId)
                .details(details)
                .build());
    }
}
