
package com.talenthub.tenant.controller;

import com.talenthub.tenant.dto.TenantResponse;
import com.talenthub.tenant.dto.TenantUpdateRequest;
import com.talenthub.tenant.service.TenantService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/tenants")
public class TenantController {

    private final TenantService tenantService;

    public TenantController(TenantService tenantService) {
        this.tenantService = tenantService;
    }

    @GetMapping("/me")
    public TenantResponse getCurrentTenant() {
        return TenantResponse.from(tenantService.getCurrentTenant());
    }

    @PatchMapping("/me")
    public TenantResponse updateCurrentTenant(
            @Valid @RequestBody TenantUpdateRequest request
    ) {
        return TenantResponse.from(
                tenantService.updateCurrentTenant(request)
        );
    }
}
