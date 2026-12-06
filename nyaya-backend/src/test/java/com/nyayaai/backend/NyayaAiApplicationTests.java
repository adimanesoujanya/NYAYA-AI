package com.nyayaai.backend;

import com.nyayaai.backend.model.LegalDocument;
import com.nyayaai.backend.model.Role;
import com.nyayaai.backend.model.User;
import com.nyayaai.backend.repository.LegalDocumentRepository;
import com.nyayaai.backend.repository.RoleRepository;
import com.nyayaai.backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class NyayaAiApplicationTests {

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private LegalDocumentRepository legalDocumentRepository;

    @Test
    @Transactional
    void contextLoadsAndRepositoriesPersist() {
        Role userRole = roleRepository.findByName("ROLE_USER").orElseThrow();
        assertThat(userRole.getId()).isNotNull();

        List<LegalDocument> seededDocs = legalDocumentRepository.findAll();
        assertThat(seededDocs).hasSize(6);

        User testUser = User.builder()
                .fullName("Phase Two Test Citizen")
                .email("phase2.test@nyayaai.in")
                .phone("9876543210")
                .passwordHash("$2a$10$examplehashplaceholderonly")
                .city("Bengaluru")
                .role(userRole)
                .build();

        User saved = userRepository.save(testUser);
        assertThat(saved.getId()).isNotNull();
        assertThat(userRepository.existsByEmail("phase2.test@nyayaai.in")).isTrue();
    }
}
