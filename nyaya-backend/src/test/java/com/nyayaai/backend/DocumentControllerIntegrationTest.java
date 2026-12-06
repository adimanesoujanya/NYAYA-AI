package com.nyayaai.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nyayaai.backend.client.PythonAiClient;
import com.nyayaai.backend.client.PythonAiClient.AiDocumentAnalysisReply;
import com.nyayaai.backend.dto.DocumentClauseDto;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DocumentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PythonAiClient pythonAiClient;

    @Test
    void pdfValidationUploadAnalyzeHistoryAndOwnershipFlow() throws Exception {
        when(pythonAiClient.analyzePdf(any()))
                .thenReturn(AiDocumentAnalysisReply.builder()
                        .summary("Sample rental agreement with 11-month lock-in and deposit terms.")
                        .keyDates(List.of("11 months"))
                        .clauses(List.of(DocumentClauseDto.builder()
                                .clauseTitle("Lock-In / Penalty Clause")
                                .riskLevel("HIGH")
                                .excerpt("Tenant agrees to 11-month lock-in period.")
                                .plainExplanation("Early exit may forfeit deposit.")
                                .build()))
                        .overallRisk("HIGH")
                        .disclaimer("Educational awareness only.")
                        .build());

        String tokenOwner = registerAndGetToken("Doc Owner", "doc.owner@nyayaai.in", "9876511111");
        String tokenOther = registerAndGetToken("Other User", "doc.other@nyayaai.in", "9876522222");

        // 1. Reject non-PDF file -> 400 Bad Request
        MockMultipartFile invalidFile = new MockMultipartFile(
                "file",
                "notes.txt",
                "text/plain",
                "Plain text not a PDF".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/documents/upload")
                        .file(invalidFile)
                        .header("Authorization", "Bearer " + tokenOwner))
                .andExpect(status().isBadRequest());

        // 2. Reject fake .pdf missing %PDF- header -> 400 Bad Request
        MockMultipartFile spoofedPdf = new MockMultipartFile(
                "file",
                "fake.pdf",
                "application/pdf",
                "Not actually a PDF header".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/documents/analyze")
                        .file(spoofedPdf)
                        .header("Authorization", "Bearer " + tokenOwner))
                .andExpect(status().isBadRequest());

        // 3. Valid PDF upload & analysis
        MockMultipartFile validPdf = new MockMultipartFile(
                "file",
                "rental_agreement.pdf",
                "application/pdf",
                "%PDF-1.4\n1 0 obj\n<<>>\nendobj\ntrailer\n<<>>\n%%EOF".getBytes(StandardCharsets.UTF_8)
        );

        MvcResult analyzeRes = mockMvc.perform(multipart("/api/documents/analyze")
                        .file(validPdf)
                        .header("Authorization", "Bearer " + tokenOwner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.originalFilename").value("rental_agreement.pdf"))
                .andExpect(jsonPath("$.uploadStatus").value("ANALYZED"))
                .andExpect(jsonPath("$.overallRisk").value("HIGH"))
                .andExpect(jsonPath("$.clauses[0].clauseTitle").value("Lock-In / Penalty Clause"))
                .andReturn();

        Long documentId = objectMapper.readTree(analyzeRes.getResponse().getContentAsString())
                .get("documentId").asLong();

        // 4. Owner lists history and fetches detail
        mockMvc.perform(get("/api/documents/history")
                        .header("Authorization", "Bearer " + tokenOwner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(documentId));

        mockMvc.perform(get("/api/documents/" + documentId)
                        .header("Authorization", "Bearer " + tokenOwner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").isNotEmpty());

        // 5. Another user cannot access owner's document -> 404 Not Found
        mockMvc.perform(get("/api/documents/" + documentId)
                        .header("Authorization", "Bearer " + tokenOther))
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
