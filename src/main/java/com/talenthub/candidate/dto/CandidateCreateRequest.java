package com.talenthub.candidate.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;

public record CandidateCreateRequest(

        @NotBlank(message = "First name is required")
        @Size(max = 100, message = "First name cannot exceed 100 characters")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100, message = "Last name cannot exceed 100 characters")
        String lastName,

        @Email(message = "Invalid email address")
        @Size(max = 320, message = "Email cannot exceed 320 characters")
        String email,

        @Size(max = 30, message = "Phone cannot exceed 30 characters")
        String phone,

        @Size(max = 150, message = "Current title cannot exceed 150 characters")
        String currentTitle,

        @Size(max = 150, message = "Current company cannot exceed 150 characters")
        String currentCompany,

        @Size(max = 150, message = "Location cannot exceed 150 characters")
        String location,

        @DecimalMin(value = "0.0", message = "Experience cannot be negative")
        @DecimalMax(value = "60.0", message = "Experience cannot exceed 60 years")
        BigDecimal yearsExperience,

        String summary,

        @Size(max = 50, message = "Source cannot exceed 50 characters")
        String source,

        UUID assignedRecruiterId

) {
}