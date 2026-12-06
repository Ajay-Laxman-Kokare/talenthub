package com.talenthub.identity.dto;

import com.talenthub.identity.entity.MembershipStatus;
import jakarta.validation.constraints.NotNull;

public record TenantMembershipStatusRequest(

        @NotNull(message = "Membership status is required")
        MembershipStatus status

) {
}