package com.nyayaai.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Validated request payload for updating authenticated user profile fields.
 */
@Getter
@Setter
public class UpdateProfileRequest {

    @NotBlank(message = "Full name is required.")
    @Size(min = 3, max = 120, message = "Full name must be between 3 and 120 characters.")
    private String fullName;

    @NotBlank(message = "Phone number is required.")
    @Pattern(
            regexp = "^(\\+91[\\-\\s]?)?[6-9]\\d{9}$",
            message = "Provide a valid 10-digit Indian mobile number."
    )
    private String phone;

    @Size(max = 120, message = "City cannot exceed 120 characters.")
    private String city;
}
