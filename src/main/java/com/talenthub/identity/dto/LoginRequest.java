package com.talenthub.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record LoginRequest(

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email address")
        @Size(max = 320, message = "Email cannot exceed 320 characters")
        String email,

        @NotBlank(message = "Password is required")
        @Size(max = 128, message = "Password cannot exceed 128 characters")
        String password,

        @NotBlank(message = "Tenant slug is required")
        @Size(max = 100, message = "Tenant slug cannot exceed 100 characters")
        @Pattern(
                regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
                message = "Invalid tenant slug"
        )
        String tenantSlug

) {
}