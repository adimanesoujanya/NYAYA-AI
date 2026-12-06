package com.nyayaai.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

/**
 * Validated request payload for generating and saving an Indian formal complaint draft.
 */
@Getter
@Setter
public class ComplaintRequest {

    @NotBlank(message = "Complaint category is required.")
    @Size(max = 80, message = "Category cannot exceed 80 characters.")
    private String category;

    @Size(max = 120, message = "Complainant name cannot exceed 120 characters.")
    private String complainantName;

    @Size(max = 120, message = "Contact details cannot exceed 120 characters.")
    private String contact;

    @Size(max = 120, message = "City cannot exceed 120 characters.")
    private String city;

    @NotBlank(message = "Respondent / Opposite Party name is required.")
    @Size(max = 200, message = "Respondent name cannot exceed 200 characters.")
    private String respondentName;

    private LocalDate incidentDate;

    @NotBlank(message = "Incident description is required.")
    @Size(min = 15, max = 4000, message = "Incident description must be between 15 and 4000 characters.")
    private String description;

    @Size(max = 500, message = "Relief sought cannot exceed 500 characters.")
    private String reliefSought;
}
