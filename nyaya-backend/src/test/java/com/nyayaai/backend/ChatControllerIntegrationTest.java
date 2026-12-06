package com.nyayaai.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nyayaai.backend.client.PythonAiClient;
import com.nyayaai.backend.client.PythonAiClient.AiChatReply;
import com.nyayaai.backend.dto.ChatCitationDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ChatControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PythonAiClient pythonAiClient;

    @Test
    void chatFlowPersistsHistoryAndEnforcesOwnership() throws Exception {
        when(pythonAiClient.askLegalAssistant(anyString(), anyList()))
                .thenReturn(AiChatReply.builder()
                        .answer("Call 1930 immediately and report on cybercrime.gov.in under IT Act Sections 66C & 66D.")
                        .citations(List.of(ChatCitationDto.builder()
                                .statute("Information Technology Act, 2000")
                                .section("Sections 66C & 66D")
                                .summary("Identity theft and cheating by personation.")
                                .sourceUrl("https://cybercrime.gov.in/")
                                .helpline("1930")
                                .build()))
                        .mode("rag-knowledge-base")
                        .disclaimer("Awareness only.")
                        .build());

        // Register User A & User B
        String tokenA = registerAndGetToken("User Alpha", "alpha@nyayaai.in", "9876500001");
        String tokenB = registerAndGetToken("User Beta", "beta@nyayaai.in", "9876500002");

        // 1. User A asks a question -> creates new session + persists citations
        MvcResult msgResult = mockMvc.perform(post("/api/chat/message")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"query\":\"I faced UPI fraud, what should I do?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").isNumber())
                .andExpect(jsonPath("$.aiMessage.citations[0].statute").value("Information Technology Act, 2000"))
                .andReturn();

        Long sessionId = objectMapper.readTree(msgResult.getResponse().getContentAsString())
                .get("sessionId").asLong();

        // 2. User A lists chat history
        mockMvc.perform(get("/api/chat/history")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(sessionId))
                .andExpect(jsonPath("$[0].messageCount").value(2));

        // 3. User B cannot access User A's session -> 404 Not Found
        mockMvc.perform(get("/api/chat/sessions/" + sessionId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // 4. User A retrieves session detail
        mockMvc.perform(get("/api/chat/sessions/" + sessionId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages.length()").value(2));

        // 5. User A deletes session
        mockMvc.perform(delete("/api/chat/sessions/" + sessionId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/chat/sessions/" + sessionId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());
    }

    private String registerAndGetToken(String name, String email, String phone) throws Exception {
        String payload = String.format(
                "{\"fullName\":\"%s\",\"email\":\"%s\",\"phone\":\"%s\",\"password\":\"SecretPass@123\"}",
                name, email, phone
        );
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return json.get("token").asText();
    }
}
