package com.nyayaai.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Request payload for sending a legal question to the AI Legal Assistant.
 */
@Getter
@Setter
public class ChatMessageRequest {

    private Long sessionId;

    @NotBlank(message = "Question text cannot be blank.")
    @Size(max = 2000, message = "Question cannot exceed 2000 characters.")
    private String query;
}
