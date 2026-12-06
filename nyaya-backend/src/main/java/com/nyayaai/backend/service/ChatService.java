package com.nyayaai.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nyayaai.backend.client.PythonAiClient;
import com.nyayaai.backend.client.PythonAiClient.AiChatReply;
import com.nyayaai.backend.dto.*;
import com.nyayaai.backend.exception.ResourceNotFoundException;
import com.nyayaai.backend.model.ChatMessage;
import com.nyayaai.backend.model.ChatSession;
import com.nyayaai.backend.model.User;
import com.nyayaai.backend.repository.ChatMessageRepository;
import com.nyayaai.backend.repository.ChatSessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Manages AI legal consultation threads, message persistence, and ownership checks.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ChatService {

    private final UserService userService;
    private final ChatSessionRepository chatSessionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final PythonAiClient pythonAiClient;
    private final ObjectMapper objectMapper;

    @Transactional
    public ChatResponseDto sendMessage(String userEmail, ChatMessageRequest request) {
        User user = userService.getActiveUserByEmail(userEmail);
        String cleanedQuery = request.getQuery().trim();

        ChatSession session;
        if (request.getSessionId() != null) {
            session = chatSessionRepository.findByIdAndUserId(request.getSessionId(), user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Chat session not found for current user."));
        } else {
            String title = cleanedQuery.length() > 75 ? cleanedQuery.substring(0, 75) + "..." : cleanedQuery;
            session = chatSessionRepository.save(ChatSession.builder()
                    .user(user)
                    .title(title)
                    .build());
        }

        // Load recent history before saving current turn
        List<Map<String, String>> recentHistory = chatMessageRepository
                .findBySessionIdOrderByCreatedAtAsc(session.getId())
                .stream()
                .map(msg -> Map.of("sender", msg.getSenderType(), "text", msg.getMessageText()))
                .toList();

        ChatMessage userMessage = chatMessageRepository.save(ChatMessage.builder()
                .session(session)
                .senderType("USER")
                .messageText(cleanedQuery)
                .build());

        AiChatReply aiReply = pythonAiClient.askLegalAssistant(cleanedQuery, recentHistory);
        String citationsJson = serializeCitations(aiReply.getCitations());

        ChatMessage aiMessage = chatMessageRepository.save(ChatMessage.builder()
                .session(session)
                .senderType("AI")
                .messageText(aiReply.getAnswer())
                .citationsJson(citationsJson)
                .build());

        return ChatResponseDto.builder()
                .sessionId(session.getId())
                .sessionTitle(session.getTitle())
                .userMessage(toMessageDto(userMessage))
                .aiMessage(toMessageDto(aiMessage))
                .mode(aiReply.getMode())
                .disclaimer(aiReply.getDisclaimer())
                .build();
    }

    @Transactional(readOnly = true)
    public List<ChatSessionSummaryDto> getChatHistory(String userEmail) {
        User user = userService.getActiveUserByEmail(userEmail);
        return chatSessionRepository.findByUserIdOrderByUpdatedAtDesc(user.getId())
                .stream()
                .map(session -> ChatSessionSummaryDto.builder()
                        .id(session.getId())
                        .title(session.getTitle())
                        .messageCount(chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(session.getId()).size())
                        .createdAt(session.getCreatedAt())
                        .updatedAt(session.getUpdatedAt())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public ChatSessionDetailDto getSessionDetail(String userEmail, Long sessionId) {
        User user = userService.getActiveUserByEmail(userEmail);
        ChatSession session = chatSessionRepository.findByIdAndUserId(sessionId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Chat session not found."));

        List<ChatMessageDto> messages = chatMessageRepository.findBySessionIdOrderByCreatedAtAsc(session.getId())
                .stream()
                .map(this::toMessageDto)
                .toList();

        return ChatSessionDetailDto.builder()
                .id(session.getId())
                .title(session.getTitle())
                .createdAt(session.getCreatedAt())
                .updatedAt(session.getUpdatedAt())
                .messages(messages)
                .build();
    }

    @Transactional
    public void deleteSession(String userEmail, Long sessionId) {
        User user = userService.getActiveUserByEmail(userEmail);
        ChatSession session = chatSessionRepository.findByIdAndUserId(sessionId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Chat session not found."));
        chatMessageRepository.deleteBySessionId(session.getId());
        chatSessionRepository.delete(session);
        chatSessionRepository.flush();
    }

    private ChatMessageDto toMessageDto(ChatMessage entity) {
        return ChatMessageDto.builder()
                .id(entity.getId())
                .senderType(entity.getSenderType())
                .messageText(entity.getMessageText())
                .citations(deserializeCitations(entity.getCitationsJson()))
                .createdAt(entity.getCreatedAt())
                .build();
    }

    private String serializeCitations(List<ChatCitationDto> citations) {
        if (citations == null || citations.isEmpty()) {
            return "[]";
        }
        try {
            return objectMapper.writeValueAsString(citations);
        } catch (Exception ex) {
            log.warn("Failed to serialize citations: {}", ex.getMessage());
            return "[]";
        }
    }

    private List<ChatCitationDto> deserializeCitations(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }
}
