package com.talenthub.identity.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record TenantMembershipInviteRequest(

        @NotNull(message = "User ID is required")
        UUID userId

) {
}