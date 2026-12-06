package com.nyayaai.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AdminLegalDocumentRequest {

    @NotBlank(message = "Category is required.")
    @Size(max = 80)
    private String category;

    @NotBlank(message = "Title is required.")
    @Size(max = 200)
    private String title;

    @NotBlank(message = "Statute name is required.")
    @Size(max = 200)
    private String statuteName;

    @Size(max = 120)
    private String sectionRef;

    @NotBlank(message = "Summary is required.")
    private String summary;

    @NotBlank(message = "Content is required.")
    private String content;

    @NotBlank(message = "Official source URL is required.")
    @Size(max = 500)
    private String sourceUrl;

    @Size(max = 150)
    private String helpline;

    @Size(max = 30)
    private String verificationStatus;
}
