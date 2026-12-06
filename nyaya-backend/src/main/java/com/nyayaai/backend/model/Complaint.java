package com.nyayaai.backend.model;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Stores user-generated formal Indian complaint drafts and history.
 */
@Entity
@Table(name = "complaints", indexes = {
        @Index(name = "idx_complaints_user", columnList = "user_id, created_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Complaint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_complaints_user"))
    private User user;

    @Column(nullable = false, length = 80)
    private String category;

    @Column(name = "respondent_name", nullable = false, length = 200)
    private String respondentName;

    @Column(name = "incident_date")
    private LocalDate incidentDate;

    @Column(name = "incident_description", nullable = false, columnDefinition = "TEXT")
    private String incidentDescription;

    @Column(name = "relief_sought", length = 500)
    private String reliefSought;

    @Column(name = "generated_draft", nullable = false, columnDefinition = "LONGTEXT")
    private String generatedDraft;

    @Builder.Default
    @Column(nullable = false, length = 30)
    private String status = "DRAFT";

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;
}
