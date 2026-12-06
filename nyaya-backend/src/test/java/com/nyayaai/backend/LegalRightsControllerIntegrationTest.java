package com.nyayaai.backend;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LegalRightsControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void legalRightsPublicEndpointsReturnVerifiedRecords() throws Exception {
        // 1. Fetch all 6 seeded verified categories publicly
        mockMvc.perform(get("/api/legal-rights"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$[0].sourceUrl").isNotEmpty())
                .andExpect(jsonPath("$[0].lastVerifiedAt").isNotEmpty());

        // 2. Fetch by short slug
        mockMvc.perform(get("/api/legal-rights/cyber"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("Cybercrime Awareness"))
                .andExpect(jsonPath("$[0].sourceUrl").value("https://cybercrime.gov.in/"));

        // 3. Search by helpline/keyword
        mockMvc.perform(get("/api/legal-rights/search").param("q", "1930"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].category").value("Cybercrime Awareness"));

        // 4. Unknown category returns 404
        mockMvc.perform(get("/api/legal-rights/unknown-category"))
                .andExpect(status().isNotFound());
    }
}
