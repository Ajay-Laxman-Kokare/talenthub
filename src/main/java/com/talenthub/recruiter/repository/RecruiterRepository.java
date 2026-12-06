
package com.talenthub.recruiter.repository;

import com.talenthub.recruiter.entity.Recruiter;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecruiterRepository extends JpaRepository<Recruiter, UUID> {

    // Find a recruiter within a specific tenant.
    Optional<Recruiter> findByIdAndTenant_Id(
            UUID id,
            UUID tenantId
    );

    // Retrieve all recruiters belonging to a tenant.
    List<Recruiter> findAllByTenant_Id(UUID tenantId);

    // Find a recruiter using their tenant membership.
    Optional<Recruiter> findByTenant_IdAndMembership_Id(
            UUID tenantId,
            UUID membershipId
    );

    // Check whether a recruiter exists within a tenant.
    boolean existsByIdAndTenant_Id(
            UUID id,
            UUID tenantId
    );

    // Count recruiters belonging to a tenant.
    long countByTenant_Id(UUID tenantId);
}
