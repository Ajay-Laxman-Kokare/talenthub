package com.talenthub.tenant.context;

import com.talenthub.identity.security.TenantAccessValidationService;
import com.talenthub.identity.security.TenantAccessValidationService.ValidatedTenantAccess;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

public class TenantContextFilter extends OncePerRequestFilter {

    private final TenantAccessValidationService accessValidationService;
    private final AuthenticationEntryPoint authenticationEntryPoint;

    public TenantContextFilter(
            TenantAccessValidationService accessValidationService,
            AuthenticationEntryPoint authenticationEntryPoint
    ) {
        this.accessValidationService = accessValidationService;
        this.authenticationEntryPoint = authenticationEntryPoint;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        TenantContext.clear();

        try {
            Authentication authentication =
                    SecurityContextHolder.getContext().getAuthentication();

            if (authentication instanceof JwtAuthenticationToken jwtAuth
                    && authentication.isAuthenticated()) {

                var jwt = jwtAuth.getToken();

                UUID userId;
                UUID tenantId;
                UUID membershipId;

                try {
                    userId = UUID.fromString(jwt.getSubject());
                    tenantId = UUID.fromString(
                            jwt.getClaimAsString("tenant_id")
                    );
                    membershipId = UUID.fromString(
                            jwt.getClaimAsString("membership_id")
                    );
                } catch (RuntimeException exception) {
                    reject(request, response);
                    return;
                }

                var validatedAccess = accessValidationService.validate(
                        userId,
                        tenantId,
                        membershipId
                );

                if (validatedAccess.isEmpty()) {
                    reject(request, response);
                    return;
                }

                ValidatedTenantAccess access = validatedAccess.get();

                TenantContext.set(
                        access.tenantId(),
                        access.membershipId(),
                        access.userId()
                );

                JwtAuthenticationToken refreshedAuthentication =
                        new JwtAuthenticationToken(
                                jwt,
                                access.authorities(),
                                jwt.getSubject()
                        );

                refreshedAuthentication.setDetails(jwtAuth.getDetails());

                SecurityContextHolder.getContext()
                        .setAuthentication(refreshedAuthentication);
            }

            filterChain.doFilter(request, response);

        } finally {
            TenantContext.clear();
        }
    }

    private void reject(
            HttpServletRequest request,
            HttpServletResponse response
    ) throws IOException, ServletException {

        TenantContext.clear();
        SecurityContextHolder.clearContext();

        authenticationEntryPoint.commence(
                request,
                response,
                new BadCredentialsException("Invalid or inactive account context")
        );
    }
}
