package com.talenthub.identity.security;

import com.talenthub.identity.entity.MembershipRole;
import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.entity.UserStatus;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.tenant.entity.TenantStatus;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TenantAccessValidationService {

    private static final Set<String> ALLOWED_ROLES = Set.of(
            "TENANT_ADMIN",
            "RECRUITER",
            "HIRING_MANAGER",
            "READ_ONLY"
    );

    private final TenantMembershipRepository membershipRepository;

    public TenantAccessValidationService(
            TenantMembershipRepository membershipRepository
    ) {
        this.membershipRepository = membershipRepository;
    }

    @Transactional(readOnly = true)
    public java.util.Optional<ValidatedTenantAccess> validate(
            UUID userId,
            UUID tenantId,
            UUID membershipId
    ) {
        if (userId == null || tenantId == null || membershipId == null) {
            return java.util.Optional.empty();
        }

        return membershipRepository
                .findWithSecurityDetailsByIdAndTenant_Id(
                        membershipId,
                        tenantId
                )
                .filter(membership ->
                        isValidMembership(membership, userId, tenantId)
                )
                .map(this::toValidatedAccess);
    }

    private boolean isValidMembership(
            TenantMembership membership,
            UUID userId,
            UUID tenantId
    ) {
        return membership.getStatus() == MembershipStatus.ACTIVE
                && membership.getTenant().getId().equals(tenantId)
                && membership.getTenant().getStatus() == TenantStatus.ACTIVE
                && membership.getUser().getId().equals(userId)
                && membership.getUser().getStatus() == UserStatus.ACTIVE;
    }

    private ValidatedTenantAccess toValidatedAccess(
            TenantMembership membership
    ) {
        Set<GrantedAuthority> authorities = membership
                .getMembershipRoles()
                .stream()
                .map(MembershipRole::getRole)
                .map(role -> role.getName())
                .filter(ALLOWED_ROLES::contains)
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .collect(Collectors.toUnmodifiableSet());

        return new ValidatedTenantAccess(
                membership.getUser().getId(),
                membership.getTenant().getId(),
                membership.getId(),
                authorities
        );
    }

    public record ValidatedTenantAccess(
            UUID userId,
            UUID tenantId,
            UUID membershipId,
            Set<GrantedAuthority> authorities
    ) {
    }
}
