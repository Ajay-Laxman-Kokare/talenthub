
package com.talenthub.common.security;

import com.talenthub.tenant.context.TenantContext;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class AuthorizationService {

    private static final Set<String> RECRUITMENT_WRITE_ROLES = Set.of(
            "TENANT_ADMIN",
            "RECRUITER",
            "HIRING_MANAGER"
    );

    public void requireRecruitmentWritePermission() {
        requireAnyRole(RECRUITMENT_WRITE_ROLES);
    }

    public void requireTenantAdmin() {
        requireAnyRole(Set.of("TENANT_ADMIN"));
    }

    public void requireRecruiterOrTenantAdmin() {
        requireAnyRole(Set.of("RECRUITER", "TENANT_ADMIN"));
    }

    public boolean hasRole(String roleName) {
        if (roleName == null || roleName.isBlank()) {
            return false;
        }

        return currentRoles().contains(roleName);
    }

    public boolean isTenantAdmin() {
        return hasRole("TENANT_ADMIN");
    }

    public boolean isRecruiter() {
        return hasRole("RECRUITER");
    }

    public void requireRecruiterProfileAccess(UUID profileMembershipId) {
        if (profileMembershipId == null) {
            throw new IllegalArgumentException(
                    "Recruiter profile membership is required"
            );
        }

        UUID currentMembershipId = TenantContext.requireMembershipId();

        if (isTenantAdmin()) {
            return;
        }

        if (isRecruiter()
                && currentMembershipId.equals(profileMembershipId)) {
            return;
        }

        throw new AccessDeniedException(
                "You are not authorized to modify this recruiter profile"
        );
    }

    private void requireAnyRole(Set<String> allowedRoles) {
        boolean authorized = currentRoles().stream()
                .anyMatch(allowedRoles::contains);

        if (!authorized) {
            throw new AccessDeniedException(
                    "You do not have permission to perform this operation"
            );
        }
    }

    private Set<String> currentRoles() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException(
                    "An authenticated tenant membership is required"
            );
        }

        return authentication.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .filter(authority -> authority.startsWith("ROLE_"))
                .map(authority -> authority.substring(5))
                .collect(Collectors.toUnmodifiableSet());
    }
}
