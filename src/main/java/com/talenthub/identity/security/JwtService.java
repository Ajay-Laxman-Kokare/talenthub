package com.talenthub.identity.security;

import com.talenthub.identity.config.JwtConfig;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final long expirationMinutes;

    public JwtService(
            JwtEncoder jwtEncoder,
            @Value("${app.security.jwt.expiration-minutes:15}")
            long expirationMinutes
    ) {
        if (expirationMinutes < 1 || expirationMinutes > 1440) {
            throw new IllegalArgumentException(
                    "JWT expiration must be between 1 and 1440 minutes"
            );
        }

        this.jwtEncoder = jwtEncoder;
        this.expirationMinutes = expirationMinutes;
    }

    public TokenResult generateToken(TenantPrincipal principal) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plusSeconds(expirationMinutes * 60);

        List<String> roles = principal.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(JwtConfig.ISSUER)
                .audience(List.of(JwtConfig.AUDIENCE))
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(principal.userId().toString())
                .claim("tenant_id", principal.tenantId().toString())
                .claim("membership_id", principal.membershipId().toString())
                .claim("email", principal.email())
                .claim("roles", roles)
                .build();

        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256)
                .type("JWT")
                .build();

        String accessToken = jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();

        return new TokenResult(accessToken, issuedAt, expiresAt);
    }

    public record TokenResult(
            String accessToken,
            Instant issuedAt,
            Instant expiresAt
    ) {
    }
}
