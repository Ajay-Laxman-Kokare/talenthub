
package com.talenthub.tenant.dto;

import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.entity.TenantStatus;

import java.time.Instant;
import java.util.UUID;

public record TenantResponse(
        UUID id,
        String name,
        String slug,
        TenantStatus status,
        Instant deletedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static TenantResponse from(Tenant tenant) {
        return new TenantResponse(
                tenant.getId(),
                tenant.getName(),
                tenant.getSlug(),
                tenant.getStatus(),
                tenant.getDeletedAt(),
                tenant.getCreatedAt(),
                tenant.getUpdatedAt()
        );
    }
}
