package com.nyayaai.backend.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatMessageDto {
    private Long id;
    private String senderType;
    private String messageText;
    private List<ChatCitationDto> citations;
    private LocalDateTime createdAt;
}
