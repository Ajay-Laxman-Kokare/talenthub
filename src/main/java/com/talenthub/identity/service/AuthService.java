
package com.talenthub.identity.service;

import com.talenthub.identity.dto.LoginRequest;
import com.talenthub.identity.dto.LoginResponse;
import com.talenthub.identity.entity.User;
import com.talenthub.identity.repository.UserRepository;
import com.talenthub.identity.security.JwtService;
import com.talenthub.identity.security.TenantPrincipal;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.repository.TenantRepository;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.stream.Collectors;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final TenantRepository tenantRepository;

    public AuthService(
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

        String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);

        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        email + "|" + request.tenantSlug(),
                        request.password()
                )
        );

        TenantPrincipal principal =
                (TenantPrincipal) authentication.getPrincipal();

        User user = userRepository.findByEmailIgnoreCase(principal.email())
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated user could not be found"
                ));

        Tenant tenant = tenantRepository.findById(principal.tenantId())
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated tenant could not be found"
                ));

        JwtService.TokenResult tokenResult =
                jwtService.generateToken(principal);

        Set<String> roles = principal.getAuthorities()
                .stream()
                .map(authority -> authority.getAuthority()
                        .replaceFirst("^ROLE_", ""))
                .collect(Collectors.toUnmodifiableSet());

        return new LoginResponse(
                tokenResult.accessToken(),
                "Bearer",
                tokenResult.expiresAt(),
                principal.userId(),
                principal.tenantId(),
                principal.membershipId(),
                principal.email(),
                user.getFirstName(),
                user.getLastName(),
                tenant.getName(),
                roles
        );
    }
}
