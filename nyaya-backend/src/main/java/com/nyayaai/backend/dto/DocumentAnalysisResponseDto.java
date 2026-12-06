package com.nyayaai.backend.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentAnalysisResponseDto {
    private Long documentId;
    private String originalFilename;
    private Long fileSizeBytes;
    private String uploadStatus;
    private String summary;
    private List<String> keyDates;
    private List<DocumentClauseDto> clauses;
    private String overallRisk;
    private LocalDateTime analyzedAt;
    private String disclaimer;
}
