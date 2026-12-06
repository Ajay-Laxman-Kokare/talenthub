
package com.talenthub.identity.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record TenantProvisioningRequest(

        @NotBlank
        @Size(max = 150)
        String tenantName,

        @NotBlank
        @Size(min = 3, max = 80)
        @Pattern(
                regexp = "^[a-z0-9]+(?:-[a-z0-9]+)*$",
                message = "Tenant slug must contain lowercase letters, numbers, and single hyphens"
        )
        String tenantSlug,

        @NotBlank
        @Email
        @Size(max = 320)
        String adminEmail,

        @NotBlank
        @Size(max = 100)
        String adminFirstName,

        @NotBlank
        @Size(max = 100)
        String adminLastName,

        @NotBlank
        @Size(min = 12, max = 128)
        String adminPassword
) {
}
