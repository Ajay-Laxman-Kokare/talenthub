
package com.talenthub.identity.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;

@Service
public class TenantAdminLockService {

    private final JdbcTemplate jdbcTemplate;

    public TenantAdminLockService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate);
    }

    /**
     * Serializes administrator-sensitive changes within one tenant.
     *
     * The PostgreSQL transaction-level advisory lock is automatically
     * released when the surrounding transaction commits or rolls back.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockTenant(UUID tenantId) {
        Objects.requireNonNull(tenantId, "Tenant ID is required");

        long lockKey = tenantId.getMostSignificantBits()
                ^ Long.rotateLeft(tenantId.getLeastSignificantBits(), 17);

        // lockKey is a numeric value derived from a UUID, not user-supplied SQL.
        jdbcTemplate.execute(
                "SELECT pg_advisory_xact_lock(" + lockKey + ")"
        );
    }
}
