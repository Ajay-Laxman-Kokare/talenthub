package com.talenthub.identity.dto;

import java.util.Set;
import java.util.UUID;

public record AuthMeResponse(
        UUID userId,
        UUID tenantId,
        UUID membershipId,
        String email,
        Set<String> roles
) {
}