
package com.talenthub.identity.service;

import com.talenthub.common.exception.BusinessRuleViolationException;
import com.talenthub.common.security.AuthorizationService;
import com.talenthub.common.exception.DuplicateResourceException;
import com.talenthub.common.exception.ResourceNotFoundException;
import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.MembershipRole;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.entity.User;
import com.talenthub.identity.entity.UserStatus;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.identity.repository.UserRepository;
import com.talenthub.tenant.context.TenantContext;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.entity.TenantStatus;
import com.talenthub.tenant.repository.TenantRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class TenantMembershipService {

    private final TenantMembershipRepository membershipRepository;
    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final TenantAdminLockService tenantAdminLockService;
    private final AuthorizationService authorizationService;

    public TenantMembershipService(
            TenantMembershipRepository membershipRepository,
            TenantRepository tenantRepository,
            UserRepository userRepository,
            TenantAdminLockService tenantAdminLockService,
            AuthorizationService authorizationService
    ) {
        this.membershipRepository = Objects.requireNonNull(membershipRepository);
        this.tenantRepository = Objects.requireNonNull(tenantRepository);
        this.userRepository = Objects.requireNonNull(userRepository);
        this.tenantAdminLockService = Objects.requireNonNull(tenantAdminLockService);
        this.authorizationService = Objects.requireNonNull(authorizationService);
    }

    public Page<TenantMembership> getTenantMemberships(Pageable pageable) {
        requireTenantAdmin();
        return membershipRepository.findAllByTenant_Id(
                TenantContext.requireTenantId(), pageable
        );
    }

    public Page<TenantMembership> getMembershipsByStatus(
            MembershipStatus status, Pageable pageable
    ) {
        Objects.requireNonNull(status, "Membership status is required");
        requireTenantAdmin();

        return membershipRepository.findAllByTenant_IdAndStatus(
                TenantContext.requireTenantId(), status, pageable
        );
    }

    public TenantMembership getMembership(UUID membershipId) {
        requireTenantAdmin();

        return membershipRepository.findByIdAndTenant_Id(
                        membershipId, TenantContext.requireTenantId()
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Tenant membership not found"
                ));
    }

    @Transactional
    public TenantMembership inviteUser(UUID userId) {
        requireTenantAdmin();

        UUID tenantId = TenantContext.requireTenantId();

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Tenant not found"
                ));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found"
                ));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessRuleViolationException(
                    "Only active users can be invited"
            );
        }

        if (membershipRepository.existsByTenant_IdAndUser_Id(
                tenantId, userId
        )) {
            throw new DuplicateResourceException(
                    "User already has a membership in this tenant"
            );
        }

        return membershipRepository.save(
                new TenantMembership(tenant, user)
        );
    }

    @Transactional
    public TenantMembership updateMembershipStatus(
            UUID membershipId, MembershipStatus newStatus
    ) {
        Objects.requireNonNull(newStatus, "Membership status is required");

        UUID tenantId = TenantContext.requireTenantId();

        /*
         * Lock before loading the actor or target membership.
         * This ensures subsequent reads happen after any competing
         * administrator change for this tenant has committed.
         */
        if (newStatus == MembershipStatus.SUSPENDED
                || newStatus == MembershipStatus.REVOKED) {
            tenantAdminLockService.lockTenant(tenantId);
        }

        requireTenantAdmin();

        if (newStatus == MembershipStatus.INVITED) {
            throw new BusinessRuleViolationException(
                    "Membership cannot be moved back to INVITED"
            );
        }

        TenantMembership membership = membershipRepository
                .findByIdAndTenant_Id(membershipId, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Tenant membership not found"
                ));

        MembershipStatus oldStatus = membership.getStatus();

        if (oldStatus == MembershipStatus.REVOKED
                && newStatus != MembershipStatus.REVOKED) {
            throw new BusinessRuleViolationException(
                    "A revoked membership cannot be reactivated"
            );
        }

        if (oldStatus == newStatus) {
            return membership;
        }

        if (oldStatus == MembershipStatus.ACTIVE
                && (newStatus == MembershipStatus.SUSPENDED
                || newStatus == MembershipStatus.REVOKED)
                && hasTenantAdminRole(membership)
                && membershipRepository.countActiveTenantAdmins(tenantId) <= 1) {
            throw new BusinessRuleViolationException(
                    "The last active tenant administrator cannot be suspended or revoked"
            );
        }

        if (newStatus == MembershipStatus.ACTIVE) {
            Tenant tenant = tenantRepository.findById(tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Tenant not found"
                    ));

            if (tenant.getStatus() != TenantStatus.ACTIVE) {
                throw new BusinessRuleViolationException(
                        "Cannot activate membership for an inactive tenant"
                );
            }

            if (membership.getUser().getStatus() != UserStatus.ACTIVE) {
                throw new BusinessRuleViolationException(
                        "Cannot activate membership for an inactive user"
                );
            }

            membership.activate();
        } else if (newStatus == MembershipStatus.SUSPENDED) {
            membership.suspend();
        } else if (newStatus == MembershipStatus.REVOKED) {
            membership.revoke();
        }

        return membershipRepository.save(membership);
    }

    public long countMemberships() {
        requireTenantAdmin();
        return membershipRepository.countByTenant_Id(
                TenantContext.requireTenantId()
        );
    }

    public long countMembershipsByStatus(MembershipStatus status) {
        Objects.requireNonNull(status, "Membership status is required");
        requireTenantAdmin();

        return membershipRepository.countByTenant_IdAndStatus(
                TenantContext.requireTenantId(), status
        );
    }

    private boolean hasTenantAdminRole(TenantMembership membership) {
        return membership.getMembershipRoles().stream()
                .map(MembershipRole::getRole)
                .filter(Objects::nonNull)
                .anyMatch(role -> "TENANT_ADMIN".equals(role.getName()));
    }

    private void requireTenantAdmin() {
        authorizationService.requireTenantAdmin();
    }
}
