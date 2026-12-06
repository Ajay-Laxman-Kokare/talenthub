
package com.talenthub.identity.security;

import com.talenthub.identity.dto.LoginRequest;
import com.talenthub.identity.dto.LoginResponse;
import com.talenthub.identity.entity.User;
import com.talenthub.identity.repository.UserRepository;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.repository.TenantRepository;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthenticationService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;

    public AuthenticationService(
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            UserRepository userRepository,
            TenantRepository tenantRepository
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.tenantRepository = tenantRepository;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {

        String username = request.email().trim()
                + "|" + request.tenantSlug().trim();

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        username,
                        request.password()
                )
        );

        if (!(authentication.getPrincipal() instanceof TenantPrincipal principal)) {
            throw new IllegalStateException(
                    "Unexpected authenticated principal type"
            );
        }

        User user = userRepository.findById(principal.userId())
                .orElseThrow(() ->
                        new IllegalStateException("Authenticated user not found"));

        Tenant tenant = tenantRepository.findById(principal.tenantId())
                .orElseThrow(() ->
                        new IllegalStateException("Authenticated tenant not found"));

        JwtService.TokenResult token = jwtService.generateToken(principal);

        Set<String> roles = principal.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .map(authority -> authority.startsWith("ROLE_")
                        ? authority.substring(5)
                        : authority)
                .collect(Collectors.toUnmodifiableSet());

        return new LoginResponse(
                token.accessToken(),
                "Bearer",
                token.expiresAt(),
                user.getId(),
                tenant.getId(),
                principal.membershipId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                tenant.getName(),
                roles
        );
    }
}
