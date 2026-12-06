package com.nyayaai.backend.controller;

import com.nyayaai.backend.dto.DocumentAnalysisResponseDto;
import com.nyayaai.backend.dto.UploadedDocumentDto;
import com.nyayaai.backend.exception.ApiException;
import com.nyayaai.backend.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * REST endpoints for PDF upload, legal clause analysis, summarization, and document history.
 */
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UploadedDocumentDto> uploadDocument(
            Authentication authentication,
            @RequestParam("file") MultipartFile file
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentService.uploadPdf(authentication.getName(), file));
    }

    @PostMapping("/analyze")
    public ResponseEntity<DocumentAnalysisResponseDto> analyzeDocument(
            Authentication authentication,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "documentId", required = false) Long documentId
    ) {
        if (file != null && !file.isEmpty()) {
            return ResponseEntity.ok(documentService.analyzeUploadedFile(authentication.getName(), file));
        }
        if (documentId != null) {
            return ResponseEntity.ok(documentService.analyzeExistingDocument(authentication.getName(), documentId));
        }
        throw new ApiException(HttpStatus.BAD_REQUEST, "Provide either a PDF 'file' or an existing 'documentId' to analyze.");
    }

    @GetMapping("/history")
    public ResponseEntity<List<UploadedDocumentDto>> getDocumentHistory(Authentication authentication) {
        return ResponseEntity.ok(documentService.getDocumentHistory(authentication.getName()));
    }

    @GetMapping("/{documentId}")
    public ResponseEntity<DocumentAnalysisResponseDto> getDocumentDetail(
            Authentication authentication,
            @PathVariable Long documentId
    ) {
        return ResponseEntity.ok(documentService.getDocumentAnalysis(authentication.getName(), documentId));
    }
}
