package com.nyayaai.backend.dto;

import lombok.Builder;
import lombok.Getter;

/**
 * Response returned after successful registration or login containing JWT bearer token.
 */
@Getter
@Builder
public class AuthResponse {
    private String token;
    @Builder.Default
    private String tokenType = "Bearer";
    private long expiresInMs;
    private String message;
    private UserSummaryDto user;
}
