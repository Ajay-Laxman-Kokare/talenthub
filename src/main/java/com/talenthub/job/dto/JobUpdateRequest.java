package com.talenthub.job.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record JobUpdateRequest(

        @Size(max = 150, message = "Job title cannot exceed 150 characters")
        String title,

        String description,

        JobCreateRequest.EmploymentType employmentType,

        JobCreateRequest.WorkplaceType workplaceType,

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

        @Min(value = 1, message = "At least one opening is required")
        Integer openings,

        LocalDate closingDate,

        UUID recruiterId

) {
}