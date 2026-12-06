package com.nyayaai.backend.dto;

import com.nyayaai.backend.model.AdminActivity;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminActivityDto {
    private Long id;
    private String adminEmail;
    private String actionType;
    private String targetEntity;
    private Long targetId;
    private String details;
    private LocalDateTime createdAt;

    public static AdminActivityDto fromEntity(AdminActivity act) {
        return AdminActivityDto.builder()
                .id(act.getId())
                .adminEmail(act.getAdminUser().getEmail())
                .actionType(act.getActionType())
                .targetEntity(act.getTargetEntity())
                .targetId(act.getTargetId())
                .details(act.getDetails())
                .createdAt(act.getCreatedAt())
                .build();
    }
}
