package com.talenthub.job.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record JobCreateRequest(

        @NotBlank(message = "Job title is required")
        @Size(max = 150, message = "Job title cannot exceed 150 characters")
        String title,

        @NotBlank(message = "Job description is required")
        String description,

        @NotNull(message = "Employment type is required")
        EmploymentType employmentType,

        @NotNull(message = "Workplace type is required")
        WorkplaceType workplaceType,

        @Size(max = 150, message = "Location cannot exceed 150 characters")
        String location,

        @DecimalMin(value = "0.0", message = "Minimum salary cannot be negative")
        BigDecimal salaryMin,

        @DecimalMin(value = "0.0", message = "Maximum salary cannot be negative")
        BigDecimal salaryMax,

        @Pattern(
                regexp = "[A-Za-z]{3}",
                message = "Salary currency must be a 3-letter currency code"
        )
        String salaryCurrency,

        @NotNull(message = "Number of openings is required")
        @Min(value = 1, message = "At least one opening is required")
        Integer openings,

        LocalDate closingDate,

        UUID recruiterId

) {

    public enum EmploymentType {
        FULL_TIME,
        PART_TIME,
        CONTRACT,
        INTERNSHIP,
        TEMPORARY
    }

    public enum WorkplaceType {
        ONSITE,
        REMOTE,
        HYBRID
    }
}