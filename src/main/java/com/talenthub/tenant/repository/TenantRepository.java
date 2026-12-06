
package com.talenthub.tenant.repository;

import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.entity.TenantStatus;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantRepository extends JpaRepository<Tenant, UUID> {

    // Find a tenant using its case-insensitive slug.
    Optional<Tenant> findBySlugIgnoreCase(String slug);

    // Retrieve tenants by status.
    List<Tenant> findAllByStatus(TenantStatus status);

    // Check whether a slug is already registered.
    boolean existsBySlugIgnoreCase(String slug);

    // Check for duplicate slug while excluding the current tenant.
    boolean existsBySlugIgnoreCaseAndIdNot(
            String slug,
            UUID tenantId
    );
}
