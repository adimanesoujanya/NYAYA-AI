package com.nyayaai.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nyayaai.backend.model.Role;
import com.nyayaai.backend.model.User;
import com.nyayaai.backend.repository.RoleRepository;
import com.nyayaai.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminAndFeedbackIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void feedbackSubmissionAndAdminOperationsWorkWithRbac() throws Exception {
        // 1. Register citizen user and submit feedback
        String citizenReg = """
                {
                  "fullName": "Citizen One",
                  "email": "citizen.fb@nyayaai.in",
                  "phone": "9876555555",
                  "password": "CitizenPass@123"
                }
                """;
        MvcResult citizenRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(citizenReg))
                .andExpect(status().isCreated())
                .andReturn();
        String citizenToken = objectMapper.readTree(citizenRes.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(post("/api/feedback")
                        .header("Authorization", "Bearer " + citizenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5,\"category\":\"Chatbot\",\"comments\":\"Clear statutory citations!\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5));

        // Citizen is blocked from admin endpoints -> 403 Forbidden
        mockMvc.perform(get("/api/admin/statistics")
                        .header("Authorization", "Bearer " + citizenToken))
                .andExpect(status().isForbidden());

        // 2. Create Admin account directly via repository and log in
        Role adminRole = roleRepository.findByName("ROLE_ADMIN").orElseThrow();
        userRepository.save(User.builder()
                .fullName("Platform Admin")
                .email("admin@nyayaai.in")
                .phone("9876500000")
                .passwordHash(passwordEncoder.encode("AdminPass@123"))
                .city("New Delhi")
                .role(adminRole)
                .isActive(true)
                .build());

        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@nyayaai.in\",\"password\":\"AdminPass@123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString()).get("token").asText();

        // 3. Admin views users, statistics, and feedback
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/admin/statistics")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(2))
                .andExpect(jsonPath("$.totalFeedback").value(1))
                .andExpect(jsonPath("$.verifiedLegalDocuments").value(6));

        mockMvc.perform(get("/api/admin/feedback")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].comments").value("Clear statutory citations!"));

        // 4. Admin creates new verified legal document and checks audit log
        String legalDocPayload = """
                {
                  "category": "Citizen Charter",
                  "title": "Right to Information (RTI) Application Guide",
                  "statuteName": "Right to Information Act, 2005",
                  "sectionRef": "Section 6",
                  "summary": "Allows Indian citizens to request public information from government authorities.",
                  "content": "Under Section 6 of the RTI Act, 2005, citizens may file an RTI request online or in writing with prescribed fee.",
                  "sourceUrl": "https://www.indiacode.nic.in/",
                  "helpline": "rtionline.gov.in",
                  "verificationStatus": "VERIFIED"
                }
                """;
        mockMvc.perform(post("/api/admin/legal-documents")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(legalDocPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statuteName").value("Right to Information Act, 2005"));

        mockMvc.perform(get("/api/admin/activity")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].actionType").value("CREATE_LEGAL_DOCUMENT"));
    }
}
