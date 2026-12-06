
package com.talenthub.identity.service;

import com.talenthub.common.exception.DuplicateResourceException;
import com.talenthub.identity.dto.TenantProvisioningRequest;
import com.talenthub.identity.dto.TenantProvisioningResponse;
import com.talenthub.identity.entity.Role;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.entity.User;
import com.talenthub.identity.repository.RoleRepository;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.identity.repository.UserRepository;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.repository.TenantRepository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class TenantProvisioningService {

    private static final String TENANT_ADMIN_ROLE = "TENANT_ADMIN";

    // Dedicated PostgreSQL advisory-lock key for initial platform bootstrap.
    private static final long BOOTSTRAP_LOCK_KEY = 728194631L;

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final TenantMembershipRepository membershipRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    public TenantProvisioningService(
            TenantRepository tenantRepository,
            UserRepository userRepository,
            TenantMembershipRepository membershipRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            JdbcTemplate jdbcTemplate
    ) {
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public TenantProvisioningResponse provisionTenant(
            TenantProvisioningRequest request
    ) {
        // Serialize bootstrap attempts within PostgreSQL.
        jdbcTemplate.execute(
                "SELECT pg_advisory_xact_lock(" + BOOTSTRAP_LOCK_KEY + ")"
        );

        // This check runs after acquiring the lock and inside the transaction.
        if (tenantRepository.count() > 0) {
            throw new DuplicateResourceException(
                    "Platform bootstrap has already been completed"
            );
        }

        String normalizedEmail = normalizeEmail(request.adminEmail());

        String normalizedSlug = request.tenantSlug()
                .trim()
                .toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException(
                    "An account with this email already exists"
            );
        }

        if (tenantRepository.existsBySlugIgnoreCase(normalizedSlug)) {
            throw new DuplicateResourceException(
                    "A tenant with this slug already exists"
            );
        }

        Role adminRole = roleRepository.findByName(TENANT_ADMIN_ROLE)
                .orElseThrow(() -> new IllegalStateException(
                        "TENANT_ADMIN role is not configured"
                ));

        Tenant tenant = new Tenant(
                request.tenantName().trim(),
                normalizedSlug
        );

        tenantRepository.save(tenant);

        User admin = new User(
                normalizedEmail,
                request.adminFirstName().trim(),
                request.adminLastName().trim()
        );

        admin.setPasswordHash(
                passwordEncoder.encode(request.adminPassword())
        );

        admin.markEmailVerified();
        userRepository.save(admin);

        TenantMembership membership =
                new TenantMembership(tenant, admin);

        membership.activate();
        membership.assignRole(adminRole);

        membershipRepository.save(membership);

        return new TenantProvisioningResponse(
                tenant.getId(),
                admin.getId(),
                membership.getId(),
                tenant.getName(),
                admin.getEmail(),
                "Tenant and administrator provisioned successfully"
        );
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Admin email is required");
        }

        return email.trim().toLowerCase(Locale.ROOT);
    }
}
