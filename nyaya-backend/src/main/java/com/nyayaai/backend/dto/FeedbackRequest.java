package com.nyayaai.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class FeedbackRequest {

    @NotNull(message = "Rating is required.")
    @Min(value = 1, message = "Rating must be between 1 and 5.")
    @Max(value = 5, message = "Rating must be between 1 and 5.")
    private Integer rating;

    @NotBlank(message = "Feedback category is required.")
    @Size(max = 80, message = "Category cannot exceed 80 characters.")
    private String category;

    @Size(max = 2000, message = "Comments cannot exceed 2000 characters.")
    private String comments;
}
