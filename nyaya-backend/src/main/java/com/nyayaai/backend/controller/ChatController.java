package com.nyayaai.backend.controller;

import com.nyayaai.backend.dto.ChatMessageRequest;
import com.nyayaai.backend.dto.ChatResponseDto;
import com.nyayaai.backend.dto.ChatSessionDetailDto;
import com.nyayaai.backend.dto.ChatSessionSummaryDto;
import com.nyayaai.backend.service.ChatService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST endpoints for the AI Legal Assistant and per-user chat session history.
 */
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/message")
    public ResponseEntity<ChatResponseDto> sendMessage(
            Authentication authentication,
            @Valid @RequestBody ChatMessageRequest request
    ) {
        return ResponseEntity.ok(chatService.sendMessage(authentication.getName(), request));
    }

    @GetMapping("/history")
    public ResponseEntity<List<ChatSessionSummaryDto>> getHistory(Authentication authentication) {
        return ResponseEntity.ok(chatService.getChatHistory(authentication.getName()));
    }

    @GetMapping("/sessions/{sessionId}")
    public ResponseEntity<ChatSessionDetailDto> getSession(
            Authentication authentication,
            @PathVariable Long sessionId
    ) {
        return ResponseEntity.ok(chatService.getSessionDetail(authentication.getName(), sessionId));
    }

    @DeleteMapping("/sessions/{sessionId}")
    public ResponseEntity<Map<String, String>> deleteSession(
            Authentication authentication,
            @PathVariable Long sessionId
    ) {
        chatService.deleteSession(authentication.getName(), sessionId);
        return ResponseEntity.ok(Map.of("message", "Chat session deleted successfully."));
    }
}
