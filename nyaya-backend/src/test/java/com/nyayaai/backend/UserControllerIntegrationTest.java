package com.nyayaai.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void profileUpdatePasswordChangeAndActivityFlow() throws Exception {
        // Unauthenticated request must return 401
        mockMvc.perform(get("/api/users/profile"))
                .andExpect(status().isUnauthorized());

        // Register a citizen user
        String registerPayload = """
                {
                  "fullName": "Rohan Kulkarni",
                  "email": "rohan.kulkarni@nyayaai.in",
                  "phone": "9812345678",
                  "password": "InitialPassword@123",
                  "city": "Mumbai"
                }
                """;
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String token = regJson.get("token").asText();

        // 1. Get profile
        mockMvc.perform(get("/api/users/profile")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Rohan Kulkarni"))
                .andExpect(jsonPath("$.city").value("Mumbai"))
                .andExpect(jsonPath("$.chatSessionCount").value(0));

        // 2. Update profile
        String updatePayload = """
                {
                  "fullName": "Rohan S. Kulkarni",
                  "phone": "+91 9812345678",
                  "city": "Bengaluru"
                }
                """;
        mockMvc.perform(put("/api/users/profile")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Rohan S. Kulkarni"))
                .andExpect(jsonPath("$.city").value("Bengaluru"));

        // 3. Get user activity
        mockMvc.perform(get("/api/users/activity")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.recentChats").isArray())
                .andExpect(jsonPath("$.recentDocuments").isArray())
                .andExpect(jsonPath("$.recentComplaints").isArray());

        // 4. Change password and verify login with new password
        String changePwdPayload = """
                {
                  "currentPassword": "InitialPassword@123",
                  "newPassword": "UpdatedPassword@456"
                }
                """;
        mockMvc.perform(put("/api/users/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(changePwdPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password updated successfully."));

        String loginNewPwd = """
                {
                  "email": "rohan.kulkarni@nyayaai.in",
                  "password": "UpdatedPassword@456"
                }
                """;
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginNewPwd))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
