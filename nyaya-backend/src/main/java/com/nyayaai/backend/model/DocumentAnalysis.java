package com.nyayaai.backend.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Stores AI-generated plain-language summaries, clauses, and risk assessment per PDF.
 */
@Entity
@Table(name = "document_analysis")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false, unique = true, foreignKey = @ForeignKey(name = "fk_doc_analysis_document"))
    private UploadedDocument document;

    @Column(name = "summary_text", nullable = false, columnDefinition = "TEXT")
    private String summaryText;

    @Column(name = "clauses_json", columnDefinition = "LONGTEXT")
    private String clausesJson;

    @Column(name = "key_dates_json", columnDefinition = "TEXT")
    private String keyDatesJson;

    @Builder.Default
    @Column(name = "risk_level", nullable = false, length = 30)
    private String riskLevel = "MEDIUM";

    @CreationTimestamp
    @Column(name = "analyzed_at", nullable = false, updatable = false)
    private LocalDateTime analyzedAt;
}
