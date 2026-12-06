package com.nyayaai.backend.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nyayaai.backend.client.PythonAiClient;
import com.nyayaai.backend.client.PythonAiClient.AiDocumentAnalysisReply;
import com.nyayaai.backend.dto.DocumentAnalysisResponseDto;
import com.nyayaai.backend.dto.DocumentClauseDto;
import com.nyayaai.backend.dto.UploadedDocumentDto;
import com.nyayaai.backend.exception.ApiException;
import com.nyayaai.backend.exception.ResourceNotFoundException;
import com.nyayaai.backend.model.DocumentAnalysis;
import com.nyayaai.backend.model.UploadedDocument;
import com.nyayaai.backend.model.User;
import com.nyayaai.backend.repository.DocumentAnalysisRepository;
import com.nyayaai.backend.repository.UploadedDocumentRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

/**
 * Handles secure PDF storage outside public web directories, validation,
 * Python PyMuPDF analysis calls, and per-user document history.
 */
@Service
@Slf4j
public class DocumentService {

    private static final long MAX_PDF_BYTES = 10L * 1024 * 1024;
    private static final String DEFAULT_DISCLAIMER =
            "NYAYA AI provides legal information for awareness and is not a substitute for advice from a qualified lawyer.";

    private final UserService userService;
    private final UploadedDocumentRepository uploadedDocumentRepository;
    private final DocumentAnalysisRepository documentAnalysisRepository;
    private final PythonAiClient pythonAiClient;
    private final ObjectMapper objectMapper;
    private final Path uploadRoot;

    public DocumentService(
            UserService userService,
            UploadedDocumentRepository uploadedDocumentRepository,
            DocumentAnalysisRepository documentAnalysisRepository,
            PythonAiClient pythonAiClient,
            ObjectMapper objectMapper,
            @Value("${nyaya.upload.dir:./uploads}") String uploadDir
    ) {
        this.userService = userService;
        this.uploadedDocumentRepository = uploadedDocumentRepository;
        this.documentAnalysisRepository = documentAnalysisRepository;
        this.pythonAiClient = pythonAiClient;
        this.objectMapper = objectMapper;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Transactional
    public UploadedDocumentDto uploadPdf(String userEmail, MultipartFile file) {
        User user = userService.getActiveUserByEmail(userEmail);
        UploadedDocument saved = storeValidatedPdf(user, file);
        return toUploadedDto(saved);
    }

    @Transactional
    public DocumentAnalysisResponseDto analyzeUploadedFile(String userEmail, MultipartFile file) {
        User user = userService.getActiveUserByEmail(userEmail);
        UploadedDocument savedDoc = storeValidatedPdf(user, file);
        return performAndPersistAnalysis(savedDoc);
    }

    @Transactional
    public DocumentAnalysisResponseDto analyzeExistingDocument(String userEmail, Long documentId) {
        User user = userService.getActiveUserByEmail(userEmail);
        UploadedDocument doc = uploadedDocumentRepository.findByIdAndUserId(documentId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Document not found for current user."));
        return performAndPersistAnalysis(doc);
    }

    @Transactional(readOnly = true)
    public List<UploadedDocumentDto> getDocumentHistory(String userEmail) {
        User user = userService.getActiveUserByEmail(userEmail);
        return uploadedDocumentRepository.findByUserIdOrderByUploadedAtDesc(user.getId())
                .stream()
                .map(this::toUploadedDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentAnalysisResponseDto getDocumentAnalysis(String userEmail, Long documentId) {
        User user = userService.getActiveUserByEmail(userEmail);
        UploadedDocument doc = uploadedDocumentRepository.findByIdAndUserId(documentId, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Document not found."));

        DocumentAnalysis analysis = documentAnalysisRepository.findByDocumentId(doc.getId())
                .orElse(null);

        if (analysis == null) {
            return DocumentAnalysisResponseDto.builder()
                    .documentId(doc.getId())
                    .originalFilename(doc.getOriginalFilename())
                    .fileSizeBytes(doc.getFileSizeBytes())
                    .uploadStatus(doc.getUploadStatus())
                    .summary("This document has been uploaded and is awaiting analysis.")
                    .keyDates(List.of())
                    .clauses(List.of())
                    .overallRisk("PENDING")
                    .disclaimer(DEFAULT_DISCLAIMER)
                    .build();
        }

        return toAnalysisResponseDto(doc, analysis, DEFAULT_DISCLAIMER);
    }

    private UploadedDocument storeValidatedPdf(User user, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please upload a non-empty PDF file.");
        }
        if (file.getSize() > MAX_PDF_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "PDF file size must not exceed 10 MB.");
        }

        String originalName = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "document.pdf");
        if (!originalName.toLowerCase().endsWith(".pdf")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only PDF (.pdf) documents are supported.");
        }

        validatePdfMagicHeader(file);

        try {
            Files.createDirectories(uploadRoot);
            String sanitizedBase = originalName.replaceAll("[^a-zA-Z0-9._-]", "_");
            String storedName = UUID.randomUUID() + "_" + sanitizedBase;
            Path targetPath = uploadRoot.resolve(storedName).normalize();
            if (!targetPath.startsWith(uploadRoot)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid file path.");
            }

            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }

            UploadedDocument entity = UploadedDocument.builder()
                    .user(user)
                    .originalFilename(originalName)
                    .storedFilename(storedName)
                    .storagePath(targetPath.toString())
                    .contentType("application/pdf")
                    .fileSizeBytes(file.getSize())
                    .uploadStatus("UPLOADED")
                    .build();

            return uploadedDocumentRepository.save(entity);
        } catch (IOException ex) {
            log.error("Failed to store PDF safely: {}", ex.getMessage());
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to store uploaded PDF securely.");
        }
    }

    private void validatePdfMagicHeader(MultipartFile file) {
        try (InputStream is = file.getInputStream()) {
            byte[] header = new byte[5];
            int read = is.read(header);
            String prefix = read > 0 ? new String(header, 0, read, StandardCharsets.US_ASCII) : "";
            if (!prefix.startsWith("%PDF-")) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid PDF file content. Please upload a valid PDF document.");
            }
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unable to read uploaded file.");
        }
    }

    private DocumentAnalysisResponseDto performAndPersistAnalysis(UploadedDocument doc) {
        Path pdfPath = Paths.get(doc.getStoragePath());
        AiDocumentAnalysisReply aiReply = pythonAiClient.analyzePdf(pdfPath);

        DocumentAnalysis analysis = documentAnalysisRepository.findByDocumentId(doc.getId())
                .orElse(DocumentAnalysis.builder().document(doc).build());

        analysis.setSummaryText(aiReply.getSummary());
        analysis.setClausesJson(serializeJson(aiReply.getClauses()));
        analysis.setKeyDatesJson(serializeJson(aiReply.getKeyDates()));
        analysis.setRiskLevel(aiReply.getOverallRisk() != null ? aiReply.getOverallRisk() : "MEDIUM");

        DocumentAnalysis savedAnalysis = documentAnalysisRepository.save(analysis);

        doc.setUploadStatus("ANALYZED");
        uploadedDocumentRepository.save(doc);

        String disclaimer = aiReply.getDisclaimer() != null ? aiReply.getDisclaimer() : DEFAULT_DISCLAIMER;
        return toAnalysisResponseDto(doc, savedAnalysis, disclaimer);
    }

    private UploadedDocumentDto toUploadedDto(UploadedDocument doc) {
        return UploadedDocumentDto.builder()
                .id(doc.getId())
                .originalFilename(doc.getOriginalFilename())
                .fileSizeBytes(doc.getFileSizeBytes())
                .uploadStatus(doc.getUploadStatus())
                .uploadedAt(doc.getUploadedAt())
                .build();
    }

    private DocumentAnalysisResponseDto toAnalysisResponseDto(
            UploadedDocument doc,
            DocumentAnalysis analysis,
            String disclaimer
    ) {
        return DocumentAnalysisResponseDto.builder()
                .documentId(doc.getId())
                .originalFilename(doc.getOriginalFilename())
                .fileSizeBytes(doc.getFileSizeBytes())
                .uploadStatus(doc.getUploadStatus())
                .summary(analysis.getSummaryText())
                .keyDates(deserializeList(analysis.getKeyDatesJson(), new TypeReference<>() {}))
                .clauses(deserializeList(analysis.getClausesJson(), new TypeReference<>() {}))
                .overallRisk(analysis.getRiskLevel())
                .analyzedAt(analysis.getAnalyzedAt())
                .disclaimer(disclaimer)
                .build();
    }

    private String serializeJson(Object value) {
        if (value == null) return "[]";
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private <T> List<T> deserializeList(String json, TypeReference<List<T>> typeRef) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readValue(json, typeRef);
        } catch (Exception ex) {
            return List.of();
        }
    }
}
