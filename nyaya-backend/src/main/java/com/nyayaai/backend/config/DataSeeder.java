package com.nyayaai.backend.config;

import com.nyayaai.backend.model.LegalDocument;
import com.nyayaai.backend.model.Role;
import com.nyayaai.backend.repository.LegalDocumentRepository;
import com.nyayaai.backend.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Seeds essential authorization roles and verified starter Indian legal knowledge records
 * on application startup when the corresponding tables are empty.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final LegalDocumentRepository legalDocumentRepository;

    @Override
    @Transactional
    public void run(String... args) {
        seedRoles();
        seedStarterLegalDocuments();
    }

    private void seedRoles() {
        ensureRole("ROLE_USER", "Standard citizen user with access to AI chat, document analyzer, rights, and complaints");
        ensureRole("ROLE_ADMIN", "Administrator with access to user management, legal knowledge verification, and platform stats");
    }

    private void ensureRole(String roleName, String description) {
        if (roleRepository.findByName(roleName).isEmpty()) {
            roleRepository.save(Role.builder()
                    .name(roleName)
                    .description(description)
                    .build());
            log.info("Seeded role: {}", roleName);
        }
    }

    private void seedStarterLegalDocuments() {
        if (legalDocumentRepository.count() > 0) {
            return;
        }

        LocalDate verifiedDate = LocalDate.of(2026, 1, 15);
        List<LegalDocument> starterDocs = List.of(
                LegalDocument.builder()
                        .category("Fundamental Rights")
                        .title("Equality, Personal Liberty & Constitutional Remedies")
                        .statuteName("Constitution of India (Part III)")
                        .sectionRef("Articles 14, 19, 21, 22 & 32")
                        .summary("Guarantees equality before law, personal liberty, arrest safeguards, and direct Supreme Court writ remedies.")
                        .content("Part III of the Constitution of India protects Fundamental Rights enforceable against the State. Article 21 protects life and personal liberty, Article 22 guarantees rights upon arrest (including right to consult a legal practitioner), and Article 32 enables citizens to move the Supreme Court for enforcement of Fundamental Rights.")
                        .sourceUrl("https://www.indiacode.nic.in/")
                        .helpline("NALSA Free Legal Aid: 15100")
                        .verificationStatus("VERIFIED")
                        .lastVerifiedAt(verifiedDate)
                        .build(),
                LegalDocument.builder()
                        .category("Women's Rights")
                        .title("Workplace Harassment & Domestic Protection Laws")
                        .statuteName("POSH Act, 2013 & Protection of Women from Domestic Violence Act, 2005")
                        .sectionRef("POSH Sections 4 & 9; PWDVA Section 12")
                        .summary("Mandates Internal Complaints Committees at workplaces and protection/relief orders against domestic abuse.")
                        .content("Under the Sexual Harassment of Women at Workplace (Prevention, Prohibition and Redressal) Act, 2013, organizations with 10 or more employees must constitute an Internal Committee. The Protection of Women from Domestic Violence Act, 2005 provides civil protection, residence, and monetary relief.")
                        .sourceUrl("https://www.indiacode.nic.in/")
                        .helpline("Women Helpline: 181")
                        .verificationStatus("VERIFIED")
                        .lastVerifiedAt(verifiedDate)
                        .build(),
                LegalDocument.builder()
                        .category("Consumer Rights")
                        .title("Protection Against Defective Goods & Unfair Trade")
                        .statuteName("Consumer Protection Act, 2019")
                        .sectionRef("Section 2(9) & Section 35")
                        .summary("Defines six statutory consumer rights and enables online filing before District Consumer Commissions via e-Daakhil.")
                        .content("The Consumer Protection Act, 2019 empowers consumers with rights to safety, information, choice, fair hearing, and redressal. Complaints regarding defective goods, deficient services, or e-commerce disputes can be raised via the National Consumer Helpline or e-Daakhil.")
                        .sourceUrl("https://www.indiacode.nic.in/")
                        .helpline("National Consumer Helpline: 1915")
                        .verificationStatus("VERIFIED")
                        .lastVerifiedAt(verifiedDate)
                        .build(),
                LegalDocument.builder()
                        .category("Cybercrime Awareness")
                        .title("Reporting Financial Fraud & Identity Theft")
                        .statuteName("Information Technology Act, 2000")
                        .sectionRef("Sections 66C & 66D")
                        .summary("Covers identity theft and cheating by personation using computer resources, alongside immediate reporting via 1930.")
                        .content("Sections 66C and 66D of the IT Act, 2000 address identity theft and cheating by personation via digital systems. Victims of online financial fraud should immediately dial 1930 and file details at cybercrime.gov.in to help freeze fraudulent fund transfers.")
                        .sourceUrl("https://cybercrime.gov.in/")
                        .helpline("National Cybercrime Helpline: 1930")
                        .verificationStatus("VERIFIED")
                        .lastVerifiedAt(verifiedDate)
                        .build(),
                LegalDocument.builder()
                        .category("Labour Rights")
                        .title("Wage Protection, Gratuity & Social Security")
                        .statuteName("Payment of Wages Principles & Payment of Gratuity Act, 1972")
                        .sectionRef("Gratuity Act Section 4")
                        .summary("Protects employees against unauthorized wage deductions and outlines social security & gratuity eligibility.")
                        .content("Indian labour laws mandate timely wage payment without unlawful deductions and provide social security benefits such as EPF, ESI, and gratuity (generally upon completing 5 years of continuous service in covered establishments).")
                        .sourceUrl("https://www.indiacode.nic.in/")
                        .helpline("Labour Grievance Portal: samadhan.labour.gov.in")
                        .verificationStatus("VERIFIED")
                        .lastVerifiedAt(verifiedDate)
                        .build(),
                LegalDocument.builder()
                        .category("Constitutional Rights")
                        .title("Equal Justice, Free Legal Aid & Writ Jurisdiction")
                        .statuteName("Constitution of India")
                        .sectionRef("Articles 39A, 226 & 300A")
                        .summary("Establishes free legal aid for eligible citizens, High Court writ remedies, and lawful property safeguards.")
                        .content("Article 39A directs the State to provide free legal aid so justice is not denied due to economic or other disabilities (administered through NALSA). Article 226 empowers High Courts to issue writs for fundamental and legal rights enforcement.")
                        .sourceUrl("https://nalsa.gov.in/")
                        .helpline("NALSA Free Legal Services: 15100")
                        .verificationStatus("VERIFIED")
                        .lastVerifiedAt(verifiedDate)
                        .build()
        );

        legalDocumentRepository.saveAll(starterDocs);
        log.info("Seeded {} verified starter Indian legal documents.", starterDocs.size());
    }
}
