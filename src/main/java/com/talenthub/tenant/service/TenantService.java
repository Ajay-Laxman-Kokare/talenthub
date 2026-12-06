
package com.talenthub.tenant.service;

import com.talenthub.common.exception.BusinessRuleViolationException;
import com.talenthub.common.security.AuthorizationService;
import com.talenthub.common.exception.DuplicateResourceException;
import com.talenthub.common.exception.ResourceNotFoundException;
import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.tenant.context.TenantContext;
import com.talenthub.tenant.dto.TenantUpdateRequest;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.entity.TenantStatus;
import com.talenthub.tenant.repository.TenantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TenantService {

    private final TenantRepository tenantRepository;
    private final TenantMembershipRepository membershipRepository;
    private final AuthorizationService authorizationService;

    public TenantService(
            TenantRepository tenantRepository,
            TenantMembershipRepository membershipRepository,
            AuthorizationService authorizationService
    ) {
        this.tenantRepository = Objects.requireNonNull(
                tenantRepository, "TenantRepository is required"
        );
        this.membershipRepository = Objects.requireNonNull(
                membershipRepository, "TenantMembershipRepository is required"
        );
        this.authorizationService = Objects.requireNonNull(authorizationService);
    }

    public Tenant getCurrentTenant() {
        return requireActiveActor().tenant();
    }

    @Transactional
    public Tenant updateCurrentTenant(TenantUpdateRequest request) {
        Objects.requireNonNull(request, "Tenant update request is required");

        Actor actor = requireActiveActor();

        authorizationService.requireTenantAdmin();

        String normalizedSlug = request.slug().trim()
                .toLowerCase(Locale.ROOT);

        if (tenantRepository.existsBySlugIgnoreCaseAndIdNot(
                normalizedSlug, actor.tenantId()
        )) {
            throw new DuplicateResourceException(
                    "Tenant slug is already in use"
            );
        }

        try {
            actor.tenant().updateProfile(request.name(), normalizedSlug);
        } catch (IllegalStateException exception) {
            throw new BusinessRuleViolationException(exception.getMessage());
        }

        return tenantRepository.save(actor.tenant());
    }

    /*
     * Internal/platform-level lookup methods.
     * These are not exposed by the tenant-facing controller.
     */

    public Tenant getTenant(UUID tenantId) {
        Objects.requireNonNull(tenantId, "Tenant ID is required");

        return tenantRepository.findById(tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));
    }

    public Tenant getTenantBySlug(String slug) {
        if (slug == null || slug.isBlank()) {
            throw new BusinessRuleViolationException(
                    "Tenant slug is required"
            );
        }

        return tenantRepository.findBySlugIgnoreCase(slug.trim())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));
    }

    public List<Tenant> getTenantsByStatus(TenantStatus status) {
        Objects.requireNonNull(status, "Tenant status is required");
        return tenantRepository.findAllByStatus(status);
    }

    public boolean tenantSlugExists(String slug) {
        if (slug == null || slug.isBlank()) {
            throw new BusinessRuleViolationException(
                    "Tenant slug is required"
            );
        }

        return tenantRepository.existsBySlugIgnoreCase(slug.trim());
    }

    @Transactional
    public Tenant updateTenantProfile(
            UUID tenantId,
            String name,
            String slug
    ) {
        Tenant tenant = getTenant(tenantId);
        String normalizedSlug = slug.trim().toLowerCase(Locale.ROOT);

        if (tenantRepository.existsBySlugIgnoreCaseAndIdNot(
                normalizedSlug, tenantId
        )) {
            throw new DuplicateResourceException(
                    "Tenant slug is already in use"
            );
        }

        try {
            tenant.updateProfile(name, normalizedSlug);
        } catch (IllegalStateException exception) {
            throw new BusinessRuleViolationException(exception.getMessage());
        }

        return tenantRepository.save(tenant);
    }

    @Transactional
    public Tenant suspendTenant(UUID tenantId) {
        Tenant tenant = getTenant(tenantId);

        try {
            tenant.suspend();
        } catch (IllegalStateException exception) {
            throw new BusinessRuleViolationException(exception.getMessage());
        }

        return tenantRepository.save(tenant);
    }

    @Transactional
    public Tenant activateTenant(UUID tenantId) {
        Tenant tenant = getTenant(tenantId);

        try {
            tenant.activate();
        } catch (IllegalStateException exception) {
            throw new BusinessRuleViolationException(exception.getMessage());
        }

        return tenantRepository.save(tenant);
    }

    @Transactional
    public Tenant deactivateTenant(UUID tenantId) {
        Tenant tenant = getTenant(tenantId);
        tenant.deactivate();
        return tenantRepository.save(tenant);
    }

    private Actor requireActiveActor() {
        UUID tenantId = TenantContext.requireTenantId();
        UUID membershipId = TenantContext.requireMembershipId();
        UUID userId = TenantContext.requireUserId();

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found"));

        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw new BusinessRuleViolationException(
                    "Tenant is not active"
            );
        }

        TenantMembership membership =
                membershipRepository.findByIdAndTenant_Id(
                        membershipId, tenantId
                ).orElseThrow(() ->
                        new ResourceNotFoundException("Membership not found"));

        if (membership.getStatus() != MembershipStatus.ACTIVE) {
            throw new BusinessRuleViolationException(
                    "An active tenant membership is required"
            );
        }

        if (membership.getUser() == null
                || !userId.equals(membership.getUser().getId())) {
            throw new BusinessRuleViolationException(
                    "Membership does not belong to the authenticated user"
            );
        }

        if (membership.getTenant() == null
                || !tenantId.equals(membership.getTenant().getId())) {
            throw new BusinessRuleViolationException(
                    "Membership does not belong to the authenticated tenant"
            );
        }

        return new Actor(tenant, membership, tenantId);
    }



    private record Actor(
            Tenant tenant,
            TenantMembership membership,
            UUID tenantId
    ) {
    }
}
