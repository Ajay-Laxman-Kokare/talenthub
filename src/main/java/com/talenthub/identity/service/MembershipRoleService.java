
package com.talenthub.identity.service;

import com.talenthub.common.exception.BusinessRuleViolationException;
import com.talenthub.common.security.AuthorizationService;
import com.talenthub.common.exception.ResourceNotFoundException;
import com.talenthub.identity.entity.MembershipRole;
import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.Role;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.repository.MembershipRoleRepository;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.tenant.context.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class MembershipRoleService {

    private final TenantMembershipRepository membershipRepository;
    private final MembershipRoleRepository membershipRoleRepository;
    private final RoleService roleService;
    private final TenantAdminLockService tenantAdminLockService;
    private final AuthorizationService authorizationService;

    public MembershipRoleService(
            TenantMembershipRepository membershipRepository,
            MembershipRoleRepository membershipRoleRepository,
            RoleService roleService,
            TenantAdminLockService tenantAdminLockService,
            AuthorizationService authorizationService
    ) {
        this.membershipRepository = Objects.requireNonNull(membershipRepository);
        this.membershipRoleRepository = Objects.requireNonNull(membershipRoleRepository);
        this.roleService = Objects.requireNonNull(roleService);
        this.tenantAdminLockService = Objects.requireNonNull(tenantAdminLockService);
        this.authorizationService = Objects.requireNonNull(authorizationService);
    }

    public List<Role> getMembershipRoles(UUID membershipId) {
        requireTenantAdmin();
        return getTargetMembership(membershipId).getMembershipRoles()
                .stream()
                .map(MembershipRole::getRole)
                .toList();
    }

    @Transactional
    public void assignRole(UUID membershipId, UUID roleId) {
        requireTenantAdmin();

        TenantMembership target = getTargetMembership(membershipId);

        if (target.getStatus() == MembershipStatus.REVOKED) {
            throw new BusinessRuleViolationException(
                    "Cannot assign roles to a revoked membership"
            );
        }

        Role role = roleService.getRole(roleId);

        if ("TENANT_ADMIN".equals(role.getName())) {
            throw new BusinessRuleViolationException(
                    "TENANT_ADMIN can only be assigned through the controlled provisioning process"
            );
        }

        target.assignRole(role);
        membershipRepository.save(target);
    }

    @Transactional
    public void removeRole(UUID membershipId, UUID roleId) {
        UUID tenantId = TenantContext.requireTenantId();

        /*
         * Serialize role removals with membership suspension/revocation.
         * Revalidate the actor after acquiring the lock.
         */
        tenantAdminLockService.lockTenant(tenantId);
        requireTenantAdmin();

        TenantMembership target = getTargetMembership(membershipId);
        Role role = roleService.getRole(roleId);

        if ("TENANT_ADMIN".equals(role.getName())
                && target.getStatus() == MembershipStatus.ACTIVE
                && membershipRoleRepository.existsByIdMembershipIdAndIdRoleId(
                membershipId, roleId
        )
                && membershipRepository.countActiveTenantAdmins(tenantId) <= 1) {
            throw new BusinessRuleViolationException(
                    "The last active tenant administrator role cannot be removed"
            );
        }

        target.removeRole(roleId);
        membershipRepository.save(target);
    }

    private TenantMembership getTargetMembership(UUID membershipId) {
        return membershipRepository.findByIdAndTenant_Id(
                        membershipId, TenantContext.requireTenantId()
                )
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Tenant membership not found"
                ));
    }

    private void requireTenantAdmin() {
        authorizationService.requireTenantAdmin();
    }
}
