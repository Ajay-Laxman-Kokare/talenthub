
package com.talenthub.identity.controller;

import com.talenthub.identity.dto.TenantProvisioningRequest;
import com.talenthub.identity.dto.TenantProvisioningResponse;
import com.talenthub.identity.service.TenantProvisioningService;

import jakarta.validation.Valid;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RestController
@RequestMapping("/api/v1/platform")
public class PlatformBootstrapController {

    private final TenantProvisioningService provisioningService;
    private final String bootstrapToken;

    public PlatformBootstrapController(
            TenantProvisioningService provisioningService,
            @Value("${app.security.bootstrap.token}") String bootstrapToken
    ) {
        this.provisioningService = provisioningService;
        this.bootstrapToken = bootstrapToken;
    }

    @PostMapping("/bootstrap")
    public ResponseEntity<?> bootstrap(
            @RequestHeader("X-Bootstrap-Token") String suppliedToken,
            @Valid @RequestBody TenantProvisioningRequest request
    ) {

        if (bootstrapToken == null
                || bootstrapToken.isBlank()
                || suppliedToken == null
                || !MessageDigest.isEqual(
                bootstrapToken.getBytes(StandardCharsets.UTF_8),
                suppliedToken.getBytes(StandardCharsets.UTF_8)
        )) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("Invalid bootstrap credentials");
        }

        TenantProvisioningResponse response =
                provisioningService.provisionTenant(request);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(response);
    }
}
