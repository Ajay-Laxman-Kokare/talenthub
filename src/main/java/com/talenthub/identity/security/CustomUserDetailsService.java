package com.talenthub.identity.security;

import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.entity.User;
import com.talenthub.identity.entity.UserStatus;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.identity.repository.UserRepository;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.entity.TenantStatus;
import com.talenthub.tenant.repository.TenantRepository;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final TenantMembershipRepository membershipRepository;
    private final TenantRepository tenantRepository;

    public CustomUserDetailsService(
            UserRepository userRepository,
            TenantMembershipRepository membershipRepository,
            TenantRepository tenantRepository
    ) {
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.tenantRepository = tenantRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        // Login username format: email|tenantSlug
        String[] credentials = username.split("\\|", 2);

        if (credentials.length != 2
                || credentials[0].isBlank()
                || credentials[1].isBlank()) {
            throw new UsernameNotFoundException("Invalid login credentials");
        }

        String email = credentials[0].trim();
        String tenantSlug = credentials[1].trim();

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Invalid login credentials"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new UsernameNotFoundException("Invalid login credentials");
        }

        Tenant tenant = tenantRepository.findBySlugIgnoreCase(tenantSlug)
                .orElseThrow(() ->
                        new UsernameNotFoundException("Invalid login credentials"));

        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw new UsernameNotFoundException("Invalid login credentials");
        }

        TenantMembership membership = membershipRepository
                .findByTenant_IdAndUser_Id(tenant.getId(), user.getId())
                .orElseThrow(() ->
                        new UsernameNotFoundException("Invalid login credentials"));

        if (membership.getStatus() != MembershipStatus.ACTIVE) {
            throw new UsernameNotFoundException("Invalid login credentials");
        }

        if (user.getPasswordHash() == null || user.getPasswordHash().isBlank()) {
            throw new UsernameNotFoundException("Invalid login credentials");
        }

        var authorities = membership.getMembershipRoles()
                .stream()
                .map(membershipRole -> new SimpleGrantedAuthority(
                        "ROLE_" + membershipRole.getRole().getName()
                ))
                .toList();

        return new TenantPrincipal(
                user.getId(),
                membership.getId(),
                tenant.getId(),
                user.getEmail(),
                user.getPasswordHash(),
                authorities,
                true,
                true
        );
    }
}