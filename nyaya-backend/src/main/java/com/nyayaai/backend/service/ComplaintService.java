package com.nyayaai.backend.service;

import com.nyayaai.backend.client.PythonAiClient;
import com.nyayaai.backend.client.PythonAiClient.AiComplaintReply;
import com.nyayaai.backend.dto.ComplaintRequest;
import com.nyayaai.backend.dto.ComplaintResponseDto;
import com.nyayaai.backend.exception.ResourceNotFoundException;
import com.nyayaai.backend.model.Complaint;
import com.nyayaai.backend.model.User;
import com.nyayaai.backend.repository.ComplaintRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Generates formal Indian complaint drafts via Python AI service and persists per-user history.
 */
@Service
@RequiredArgsConstructor
public class ComplaintService {

    private static final String DEFAULT_DISCLAIMER =
            "NYAYA AI generates draft templates for legal awareness and is not a substitute for advice from a qualified lawyer.";

    private final UserService userService;
    private final ComplaintRepository complaintRepository;
    private final PythonAiClient pythonAiClient;

    @Transactional
    public ComplaintResponseDto generateComplaint(String userEmail, ComplaintRequest request) {
        User user = userService.getActiveUserByEmail(userEmail);

        String complainant = isBlank(request.getComplainantName()) ? user.getFullName() : request.getComplainantName().trim();
        String contact = isBlank(request.getContact()) ? user.getPhone() : request.getContact().trim();
        String city = isBlank(request.getCity()) ? (user.getCity() != null ? user.getCity() : "") : request.getCity().trim();

        Map<String, Object> aiPayload = new HashMap<>();
        aiPayload.put("category", request.getCategory().trim().toLowerCase());
        aiPayload.put("complainantName", complainant);
        aiPayload.put("contact", contact);
        aiPayload.put("city", city);
        aiPayload.put("respondentName", request.getRespondentName().trim());
        aiPayload.put("incidentDate", request.getIncidentDate() != null ? request.getIncidentDate().toString() : "");
        aiPayload.put("description", request.getDescription().trim());
        aiPayload.put("reliefSought", request.getReliefSought() != null ? request.getReliefSought().trim() : "");

        AiComplaintReply aiReply = pythonAiClient.generateComplaintDraft(aiPayload);

        Complaint saved = complaintRepository.save(Complaint.builder()
                .user(user)
                .category(request.getCategory().trim().toLowerCase())
                .respondentName(request.getRespondentName().trim())
                .incidentDate(request.getIncidentDate())
                .incidentDescription(request.getDescription().trim())
                .reliefSought(request.getReliefSought() != null ? request.getReliefSought().trim() : null)
                .generatedDraft(aiReply.getDraft())
                .status("DRAFT")
                .build());

        String disclaimer = aiReply.getDisclaimer() != null ? aiReply.getDisclaimer() : DEFAULT_DISCLAIMER;
        return ComplaintResponseDto.fromEntity(saved, disclaimer);
    }

    @Transactional(readOnly = true)
    public List<ComplaintResponseDto> getComplaintHistory(String userEmail) {
        User user = userService.getActiveUserByEmail(userEmail);
        return complaintRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(c -> ComplaintResponseDto.fromEntity(c, DEFAULT_DISCLAIMER))
                .toList();
    }

    @Transactional(readOnly = true)
    public ComplaintResponseDto getComplaintById(String userEmail, Long complaintId) {
        User user = userService.getActiveUserByEmail(userEmail);
        Complaint complaint = complaintRepository.findByIdAndUserId(complaintId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Complaint draft not found."));
        return ComplaintResponseDto.fromEntity(complaint, DEFAULT_DISCLAIMER);
    }

    private boolean isBlank(String val) {
        return val == null || val.isBlank();
    }
}
