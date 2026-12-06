
package com.talenthub.identity.security;

import com.talenthub.identity.dto.LoginRequest;
import com.talenthub.identity.entity.Role;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.entity.User;
import com.talenthub.identity.repository.RoleRepository;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.identity.repository.UserRepository;
import com.talenthub.identity.security.JwtService;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.repository.TenantRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SecurityIntegrationTest {

    private static final String PASSWORD = "IntegrationTest@123";

    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TenantMembershipRepository membershipRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    private MockMvc mockMvc;

    private Tenant tenant;
    private Tenant otherTenant;
    private User user;
    private TenantMembership membership;

    private Role adminRole;
    private Role recruiterRole;

    private String accessToken;

    @BeforeEach
    void setUp() throws Exception {

        mockMvc = MockMvcBuilders
                .webAppContextSetup(applicationContext)
                .apply(springSecurity())
                .build();

        adminRole = roleRepository.findByName("TENANT_ADMIN")
                .orElseThrow();

        recruiterRole = roleRepository.findByName("RECRUITER")
                .orElseThrow();

        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12);

        tenant = tenantRepository.saveAndFlush(
                new Tenant("Security Test Tenant " + suffix,
                        "security-test-" + suffix)
        );

        otherTenant = tenantRepository.saveAndFlush(
                new Tenant("Other Test Tenant " + suffix,
                        "other-test-" + suffix)
        );

        user = new User(
                "security-" + suffix + "@example.com",
                "Security",
                "Tester"
        );

        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.markEmailVerified();

        user = userRepository.saveAndFlush(user);

        membership = new TenantMembership(tenant, user);
        membership.activate();
        membership.assignRole(adminRole);
        membership.assignRole(recruiterRole);

        membership = membershipRepository.saveAndFlush(membership);

        accessToken = loginAndGetToken(
                user.getEmail(),
                tenant.getSlug()
        );
    }

    @Test
    void shouldLoginAndAccessCurrentUserEndpoint() throws Exception {

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId")
                        .value(user.getId().toString()))
                .andExpect(jsonPath("$.tenantId")
                        .value(tenant.getId().toString()))
                .andExpect(jsonPath("$.membershipId")
                        .value(membership.getId().toString()))
                .andExpect(jsonPath("$.roles")
                        .isArray());
    }

    @Test
    void shouldRejectRequestsWithoutJwt() throws Exception {

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectMalformedJwt() throws Exception {

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer invalid.token.value"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectExpiredJwt() throws Exception {

        String expiredToken = createExpiredToken();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectAdminOperationWhenUserOnlyHasRecruiterRole()
            throws Exception {

        membership.removeRole(adminRole.getId());
        membershipRepository.saveAndFlush(membership);

        mockMvc.perform(get("/api/v1/tenant-memberships")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldRejectJwtWithInvalidAudience() {

        String invalidAudienceToken = createToken(
                user.getId(),
                tenant.getId(),
                membership.getId(),
                "talenthub",
                List.of("wrong-api")
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(invalidAudienceToken)
        );
    }

    @Test
    void shouldRejectJwtWithInvalidIssuer() {

        String invalidIssuerToken = createToken(
                user.getId(),
                tenant.getId(),
                membership.getId(),
                "another-issuer",
                List.of("talenthub-api")
        );

        assertThrows(
                JwtException.class,
                () -> jwtDecoder.decode(invalidIssuerToken)
        );
    }

    @Test
    void shouldRejectAccessImmediatelyAfterMembershipSuspension()
            throws Exception {

        membership.suspend();
        membershipRepository.saveAndFlush(membership);

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRefreshRolesFromDatabaseInsteadOfUsingStaleJwt()
            throws Exception {

        membership.removeRole(recruiterRole.getId());
        membershipRepository.saveAndFlush(membership);

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles")
                        .isArray())
                .andExpect(jsonPath("$.roles.length()")
                        .value(1))
                .andExpect(jsonPath("$.roles[0]")
                        .value("TENANT_ADMIN"));
    }

    @Test
    void shouldRejectTokenWhenMembershipAndTenantClaimsDoNotMatch()
            throws Exception {

        String mismatchedToken = createToken(
                user.getId(),
                otherTenant.getId(),
                membership.getId(),
                "talenthub",
                List.of("talenthub-api")
        );

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization",
                                "Bearer " + mismatchedToken))
                .andExpect(status().isUnauthorized());
    }

    private String loginAndGetToken(
            String email,
            String tenantSlug
    ) throws Exception {

        String requestBody = """
                {
                    "email": "%s",
                    "password": "%s",
                    "tenantSlug": "%s"
                }
                """.formatted(email, PASSWORD, tenantSlug);

        String response = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return extractJsonString(response, "accessToken");
    }

    private String createExpiredToken() {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("talenthub")
                .audience(List.of("talenthub-api"))
                .issuedAt(now.minusSeconds(600))
                .expiresAt(now.minusSeconds(300))
                .subject(user.getId().toString())
                .claim("tenant_id", tenant.getId().toString())
                .claim("membership_id", membership.getId().toString())
                .claim("email", user.getEmail())
                .claim("roles", List.of("ROLE_TENANT_ADMIN"))
                .build();

        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256)
                .type("JWT")
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    private String bearerToken() {
        return "Bearer " + accessToken;
    }

    private String createToken(
            UUID userId,
            UUID tenantId,
            UUID membershipId,
            String issuer,
            List<String> audience
    ) {

        Instant now = Instant.now();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .audience(audience)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .subject(userId.toString())
                .claim("tenant_id", tenantId.toString())
                .claim("membership_id", membershipId.toString())
                .claim("email", user.getEmail())
                .claim("roles", List.of("ROLE_TENANT_ADMIN"))
                .build();

        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256)
                .type("JWT")
                .build();

        return jwtEncoder.encode(
                JwtEncoderParameters.from(header, claims)
        ).getTokenValue();
    }

    private String extractJsonString(String json, String key) {

        String marker = "\"" + key + "\":\"";
        int start = json.indexOf(marker);

        if (start < 0) {
            throw new IllegalStateException(
                    "JSON response does not contain " + key
            );
        }

        start += marker.length();

        int end = json.indexOf("\"", start);

        if (end < 0) {
            throw new IllegalStateException(
                    "Invalid JSON string value for " + key
            );
        }

        return json.substring(start, end);
    }
}
