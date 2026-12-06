package com.talenthub.identity.dto;

import java.util.UUID;

public record TenantProvisioningResponse(
        UUID tenantId,
        UUID adminUserId,
        UUID membershipId,
        String tenantName,
        String adminEmail,
        String message
) {
}
