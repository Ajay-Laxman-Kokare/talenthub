package com.talenthub.identity.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record MembershipRoleAssignRequest(

        @NotNull(message = "Role ID is required")
        UUID roleId

) {
}