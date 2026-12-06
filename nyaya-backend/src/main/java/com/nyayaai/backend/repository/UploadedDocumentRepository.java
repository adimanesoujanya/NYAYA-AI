package com.nyayaai.backend.repository;

import com.nyayaai.backend.model.UploadedDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UploadedDocumentRepository extends JpaRepository<UploadedDocument, Long> {
    List<UploadedDocument> findByUserIdOrderByUploadedAtDesc(Long userId);
    Optional<UploadedDocument> findByIdAndUserId(Long id, Long userId);
}
