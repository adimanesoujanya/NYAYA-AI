package com.nyayaai.backend.dto;

import lombok.*;

/**
 * Represents a statutory or constitutional citation returned by the AI Legal Assistant.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatCitationDto {
    private String statute;
    private String section;
    private String summary;
    private String sourceUrl;
    private String helpline;
}
