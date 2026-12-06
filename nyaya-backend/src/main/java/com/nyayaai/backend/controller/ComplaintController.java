package com.nyayaai.backend.controller;

import com.nyayaai.backend.dto.ComplaintRequest;
import com.nyayaai.backend.dto.ComplaintResponseDto;
import com.nyayaai.backend.service.ComplaintService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST endpoints for formal Indian complaint draft generation and history retrieval.
 */
@RestController
@RequestMapping("/api/complaints")
@RequiredArgsConstructor
public class ComplaintController {

    private final ComplaintService complaintService;

    @PostMapping("/generate")
    public ResponseEntity<ComplaintResponseDto> generateComplaint(
            Authentication authentication,
            @Valid @RequestBody ComplaintRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(complaintService.generateComplaint(authentication.getName(), request));
    }

    @GetMapping("/history")
    public ResponseEntity<List<ComplaintResponseDto>> getComplaintHistory(Authentication authentication) {
        return ResponseEntity.ok(complaintService.getComplaintHistory(authentication.getName()));
    }

    @GetMapping("/{complaintId}")
    public ResponseEntity<ComplaintResponseDto> getComplaintById(
            Authentication authentication,
            @PathVariable Long complaintId
    ) {
        return ResponseEntity.ok(complaintService.getComplaintById(authentication.getName(), complaintId));
    }
}
