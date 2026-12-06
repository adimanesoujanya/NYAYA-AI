package com.nyayaai.backend.dto;

import com.nyayaai.backend.model.Complaint;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ComplaintResponseDto {
    private Long id;
    private String category;
    private String respondentName;
    private LocalDate incidentDate;
    private String incidentDescription;
    private String reliefSought;
    private String generatedDraft;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String disclaimer;

    public static ComplaintResponseDto fromEntity(Complaint entity, String disclaimer) {
        return ComplaintResponseDto.builder()
                .id(entity.getId())
                .category(entity.getCategory())
                .respondentName(entity.getRespondentName())
                .incidentDate(entity.getIncidentDate())
                .incidentDescription(entity.getIncidentDescription())
                .reliefSought(entity.getReliefSought())
                .generatedDraft(entity.getGeneratedDraft())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .disclaimer(disclaimer)
                .build();
    }
}
