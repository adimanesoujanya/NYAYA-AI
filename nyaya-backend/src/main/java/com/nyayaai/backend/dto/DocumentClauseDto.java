package com.nyayaai.backend.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentClauseDto {
    private String clauseTitle;
    private String riskLevel;
    private String excerpt;
    private String plainExplanation;
}
