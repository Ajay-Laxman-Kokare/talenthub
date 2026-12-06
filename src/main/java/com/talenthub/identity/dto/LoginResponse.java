package com.talenthub.identity.dto;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record LoginResponse(

        String accessToken,
        String tokenType,
        Instant expiresAt,
        UUID userId,
        UUID tenantId,
        UUID membershipId,
        String email,
        String firstName,
        String lastName,
        String tenantName,
        Set<String> roles

) {
    public LoginResponse {
        roles = roles == null ? Set.of() : Set.copyOf(roles);
    }
}