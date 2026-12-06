package com.nyayaai.backend.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

/**
 * Detailed authenticated user profile response including account stats.
 */
@Getter
@Builder
public class UserProfileResponse {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private String city;
    private String role;
    private Boolean isActive;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private int chatSessionCount;
    private int uploadedDocumentCount;
    private int complaintCount;
}
