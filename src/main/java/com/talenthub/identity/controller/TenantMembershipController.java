
package com.talenthub.identity.controller;

import com.talenthub.identity.dto.TenantMembershipInviteRequest;
import com.talenthub.identity.dto.TenantMembershipResponse;
import com.talenthub.identity.dto.TenantMembershipStatusRequest;
import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.service.TenantMembershipService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tenant-memberships")
public class TenantMembershipController {

    private final TenantMembershipService membershipService;

    public TenantMembershipController(
            TenantMembershipService membershipService
    ) {
        this.membershipService = membershipService;
    }

    @GetMapping
    public Page<TenantMembershipResponse> getMemberships(
            @RequestParam(required = false) MembershipStatus status,
            Pageable pageable
    ) {
        Page<TenantMembership> result = status == null
                ? membershipService.getTenantMemberships(pageable)
                : membershipService.getMembershipsByStatus(status, pageable);

        return result.map(TenantMembershipResponse::from);
    }

    @GetMapping("/{membershipId}")
    public TenantMembershipResponse getMembership(
            @PathVariable UUID membershipId
    ) {
        return TenantMembershipResponse.from(
                membershipService.getMembership(membershipId)
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TenantMembershipResponse inviteUser(
            @Valid @RequestBody TenantMembershipInviteRequest request
    ) {
        return TenantMembershipResponse.from(
                membershipService.inviteUser(request.userId())
        );
    }

    @PatchMapping("/{membershipId}/status")
    public TenantMembershipResponse updateMembershipStatus(
            @PathVariable UUID membershipId,
            @Valid @RequestBody TenantMembershipStatusRequest request
    ) {
        return TenantMembershipResponse.from(
                membershipService.updateMembershipStatus(
                        membershipId, request.status()
                )
        );
    }
}
