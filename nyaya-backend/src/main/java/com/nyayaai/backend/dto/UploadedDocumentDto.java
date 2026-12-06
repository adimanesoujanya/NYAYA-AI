package com.nyayaai.backend.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UploadedDocumentDto {
    private Long id;
    private String originalFilename;
    private Long fileSizeBytes;
    private String uploadStatus;
    private LocalDateTime uploadedAt;
}
