
package com.talenthub.identity.dto;

import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.entity.MembershipStatus;

import java.time.Instant;
import java.util.UUID;

public record TenantMembershipResponse(
        UUID id,
        UUID tenantId,
        UUID userId,
        MembershipStatus status,
        Instant invitedAt,
        Instant joinedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static TenantMembershipResponse from(TenantMembership membership) {
        return new TenantMembershipResponse(
                membership.getId(),
                membership.getTenant().getId(),
                membership.getUser().getId(),
                membership.getStatus(),
                membership.getInvitedAt(),
                membership.getJoinedAt(),
                membership.getCreatedAt(),
                membership.getUpdatedAt()
        );
    }
}
