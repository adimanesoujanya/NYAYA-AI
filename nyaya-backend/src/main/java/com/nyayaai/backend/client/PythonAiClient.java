package com.nyayaai.backend.client;

import com.nyayaai.backend.dto.ChatCitationDto;
import com.nyayaai.backend.dto.DocumentClauseDto;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * HTTP client bridging the Java Spring Boot backend with the Python Flask AI microservice.
 */
@Component
@Slf4j
public class PythonAiClient {

    private static final String DEFAULT_DISCLAIMER =
            "NYAYA AI provides legal information for awareness and is not a substitute for advice from a qualified lawyer.";

    private final RestClient restClient;

    public PythonAiClient(@Value("${nyaya.ai.service.url:http://localhost:5000}") String aiServiceUrl) {
        this.restClient = RestClient.builder()
                .baseUrl(aiServiceUrl)
                .build();
    }

    public AiChatReply askLegalAssistant(String query, List<Map<String, String>> history) {
        try {
            Map<String, Object> payload = Map.of(
                    "query", query,
                    "history", history != null ? history : List.of()
            );

            AiChatReply reply = restClient.post()
                    .uri("/ai/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(AiChatReply.class);

            if (reply != null && reply.getAnswer() != null) {
                return reply;
            }
        } catch (Exception ex) {
            log.warn("Python AI service unavailable at /ai/chat ({}). Using safe offline fallback.", ex.getMessage());
        }

        return AiChatReply.builder()
                .answer("The Python AI service is currently unreachable. Please start nyaya-ai-service on port 5000, or browse our Legal Rights Awareness section or call NALSA Free Legal Aid at 15100.")
                .citations(List.of())
                .mode("offline-fallback")
                .disclaimer(DEFAULT_DISCLAIMER)
                .build();
    }

    public AiDocumentAnalysisReply analyzePdf(Path pdfPath) {
        try {
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new FileSystemResource(pdfPath));

            AiDocumentAnalysisReply reply = restClient.post()
                    .uri("/ai/documents/analyze")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(AiDocumentAnalysisReply.class);

            if (reply != null && reply.getSummary() != null) {
                return reply;
            }
        } catch (Exception ex) {
            log.warn("Python AI service unavailable at /ai/documents/analyze ({}). Using safe offline fallback.", ex.getMessage());
        }

        return AiDocumentAnalysisReply.builder()
                .summary("Document uploaded securely, but the Python PDF analysis service is currently offline. Start nyaya-ai-service on port 5000 and retry analysis.")
                .keyDates(List.of())
                .clauses(List.of())
                .overallRisk("MEDIUM")
                .disclaimer(DEFAULT_DISCLAIMER)
                .build();
    }

    public AiComplaintReply generateComplaintDraft(Map<String, Object> payload) {
        try {
            AiComplaintReply reply = restClient.post()
                    .uri("/ai/complaints/generate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(AiComplaintReply.class);

            if (reply != null && reply.getDraft() != null) {
                return reply;
            }
        } catch (Exception ex) {
            log.warn("Python AI service unavailable at /ai/complaints/generate ({}). Using built-in template fallback.", ex.getMessage());
        }

        String category = String.valueOf(payload.getOrDefault("category", "general"));
        String complainant = String.valueOf(payload.getOrDefault("complainantName", "Complainant"));
        String contact = String.valueOf(payload.getOrDefault("contact", ""));
        String city = String.valueOf(payload.getOrDefault("city", ""));
        String respondent = String.valueOf(payload.getOrDefault("respondentName", "Opposite Party"));
        String incidentDate = String.valueOf(payload.getOrDefault("incidentDate", ""));
        String description = String.valueOf(payload.getOrDefault("description", ""));
        String relief = String.valueOf(payload.getOrDefault("reliefSought", "Appropriate redressal as per applicable Indian law."));

        String fallbackDraft = """
                To,
                The Competent Grievance Redressal Authority

                Subject: Formal %s Complaint against %s

                Respected Sir / Madam,

                I, %s (%s, Contact: %s), respectfully submit this complaint:
                - Opposite Party: %s
                - Date of Incident: %s
                - Facts: %s
                - Relief Requested: %s

                Yours sincerely,
                %s
                """.formatted(category, respondent, complainant, city, contact, respondent, incidentDate, description, relief, complainant);

        return AiComplaintReply.builder()
                .category(category)
                .draft(fallbackDraft)
                .disclaimer(DEFAULT_DISCLAIMER)
                .build();
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AiComplaintReply {
        private String category;
        private String draft;
        private String disclaimer;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AiChatReply {
        private String answer;
        private List<ChatCitationDto> citations;
        private String mode;
        private String disclaimer;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AiDocumentAnalysisReply {
        private String summary;
        private List<String> keyDates;
        private List<DocumentClauseDto> clauses;
        private String overallRisk;
        private String disclaimer;
    }
}
