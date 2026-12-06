package com.talenthub.identity.security;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public record TenantPrincipal(

        UUID userId,
        UUID membershipId,
        UUID tenantId,
        String email,
        String passwordHash,
        Collection<? extends GrantedAuthority> authorities,
        boolean enabled,
        boolean accountNonLocked

) implements UserDetails {

    public TenantPrincipal {
        Objects.requireNonNull(userId, "User ID is required");
        Objects.requireNonNull(membershipId, "Membership ID is required");
        Objects.requireNonNull(tenantId, "Tenant ID is required");
        Objects.requireNonNull(email, "Email is required");
        Objects.requireNonNull(passwordHash, "Password hash is required");

        authorities = authorities == null
                ? List.of()
                : List.copyOf(authorities);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return accountNonLocked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}