package com.nyayaai.backend.dto;

import com.nyayaai.backend.model.User;
import lombok.Builder;
import lombok.Getter;

/**
 * Safe public user representation (never includes passwordHash).
 */
@Getter
@Builder
public class UserSummaryDto {
    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private String city;
    private String role;
    private Boolean isActive;

    public static UserSummaryDto fromEntity(User user) {
        return UserSummaryDto.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .city(user.getCity())
                .role(user.getRole().getName())
                .isActive(user.getIsActive())
                .build();
    }
}
