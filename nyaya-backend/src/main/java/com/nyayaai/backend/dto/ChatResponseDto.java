package com.nyayaai.backend.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatResponseDto {
    private Long sessionId;
    private String sessionTitle;
    private ChatMessageDto userMessage;
    private ChatMessageDto aiMessage;
    private String mode;
    private String disclaimer;
}
