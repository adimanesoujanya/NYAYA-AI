package com.nyayaai.backend.repository;

import com.nyayaai.backend.model.LegalDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface LegalDocumentRepository extends JpaRepository<LegalDocument, Long> {

    List<LegalDocument> findByCategoryIgnoreCaseAndVerificationStatus(String category, String verificationStatus);

    List<LegalDocument> findByVerificationStatusOrderByCategoryAsc(String verificationStatus);

    @Query("""
            SELECT d FROM LegalDocument d
            WHERE d.verificationStatus = 'VERIFIED'
              AND (LOWER(d.category) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(d.title) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(d.statuteName) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(d.summary) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(COALESCE(d.helpline, '')) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY d.category ASC
            """)
    List<LegalDocument> searchVerified(@Param("q") String query);
}
