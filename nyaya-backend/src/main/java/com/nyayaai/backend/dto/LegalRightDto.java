package com.nyayaai.backend.dto;

import com.nyayaai.backend.model.LegalDocument;
import lombok.*;

import java.time.LocalDate;

/**
 * Public verified Indian legal rights & statutory awareness DTO.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LegalRightDto {
    private Long id;
    private String category;
    private String title;
    private String statuteName;
    private String sectionRef;
    private String summary;
    private String content;
    private String sourceUrl;
    private String helpline;
    private String verificationStatus;
    private LocalDate lastVerifiedAt;

    public static LegalRightDto fromEntity(LegalDocument doc) {
        return LegalRightDto.builder()
                .id(doc.getId())
                .category(doc.getCategory())
                .title(doc.getTitle())
                .statuteName(doc.getStatuteName())
                .sectionRef(doc.getSectionRef())
                .summary(doc.getSummary())
                .content(doc.getContent())
                .sourceUrl(doc.getSourceUrl())
                .helpline(doc.getHelpline())
                .verificationStatus(doc.getVerificationStatus())
                .lastVerifiedAt(doc.getLastVerifiedAt())
                .build();
    }
}
