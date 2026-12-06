package com.talenthub.recruiter.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RecruiterCreateRequest(

        @Size(max = 120, message = "Job title cannot exceed 120 characters")
        String jobTitle,

        @Pattern(
                regexp = "^$|^[+]?[0-9\\s()-]{7,30}$",
                message = "Invalid phone number"
        )
        String phone

) {
}