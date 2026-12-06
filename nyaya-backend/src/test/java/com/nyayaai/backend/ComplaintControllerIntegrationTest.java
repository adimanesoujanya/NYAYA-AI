package com.nyayaai.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nyayaai.backend.client.PythonAiClient;
import com.nyayaai.backend.client.PythonAiClient.AiComplaintReply;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ComplaintControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PythonAiClient pythonAiClient;

    @Test
    void complaintGenerateHistoryAndOwnershipFlow() throws Exception {
        when(pythonAiClient.generateComplaintDraft(anyMap()))
                .thenReturn(AiComplaintReply.builder()
                        .category("consumer")
                        .draft("To, District Consumer Commission... Formal Complaint against XYZ Store")
                        .disclaimer("Awareness only.")
                        .build());

        String ownerToken = registerAndGetToken("Complaint Owner", "comp.owner@nyayaai.in", "9876533333");
        String otherToken = registerAndGetToken("Other Citizen", "comp.other@nyayaai.in", "9876544444");

        String payload = """
                {
                  "category": "consumer",
                  "respondentName": "XYZ Electronics Store",
                  "incidentDate": "2026-11-15",
                  "description": "Delivered a damaged television and refused replacement despite warranty.",
                  "reliefSought": "Full refund of Rs. 34,999"
                }
                """;

        // 1. Generate & persist complaint -> 201 Created
        MvcResult res = mockMvc.perform(post("/api/complaints/generate")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.category").value("consumer"))
                .andExpect(jsonPath("$.generatedDraft").isNotEmpty())
                .andReturn();

        Long complaintId = objectMapper.readTree(res.getResponse().getContentAsString())
                .get("id").asLong();

        // 2. Owner lists history and gets detail
        mockMvc.perform(get("/api/complaints/history")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(complaintId));

        mockMvc.perform(get("/api/complaints/" + complaintId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.respondentName").value("XYZ Electronics Store"));

        // 3. Another user cannot access owner's complaint -> 404 Not Found
        mockMvc.perform(get("/api/complaints/" + complaintId)
                        .header("Authorization", "Bearer " + otherToken))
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
