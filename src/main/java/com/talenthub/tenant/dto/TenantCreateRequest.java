package com.talenthub.tenant.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TenantCreateRequest(

        @NotBlank(message = "Tenant name is required")
        @Size(max = 150, message = "Tenant name cannot exceed 150 characters")
        String name,

        @NotBlank(message = "Tenant slug is required")
        @Size(max = 100, message = "Tenant slug cannot exceed 100 characters")
        @Pattern(
                regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
                message = "Slug must contain lowercase letters, numbers and single hyphens"
        )
        String slug

) {
}