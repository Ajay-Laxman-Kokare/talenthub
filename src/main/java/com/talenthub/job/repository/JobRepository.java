
package com.talenthub.job.repository;

import com.talenthub.job.entity.Job;
import com.talenthub.job.entity.JobStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface JobRepository extends JpaRepository<Job, UUID> {

    // Find a job within a specific tenant.
    Optional<Job> findByIdAndTenant_Id(
            UUID id,
            UUID tenantId
    );

    // Retrieve jobs belonging to a tenant.
    Page<Job> findAllByTenant_Id(
            UUID tenantId,
            Pageable pageable
    );

    // Retrieve jobs by tenant and status.
    Page<Job> findAllByTenant_IdAndStatus(
            UUID tenantId,
            JobStatus status,
            Pageable pageable
    );

    // Search jobs by title, description, or location.
    @Query("""
            SELECT j
            FROM Job j
            WHERE j.tenant.id = :tenantId
              AND (
                    LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                 OR LOWER(j.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
                 OR LOWER(j.location) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            """)
    Page<Job> searchByKeyword(
            @Param("tenantId") UUID tenantId,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    // Count jobs belonging to a tenant.
    long countByTenant_Id(UUID tenantId);

    // Count jobs by tenant and status.
    long countByTenant_IdAndStatus(
            UUID tenantId,
            JobStatus status
    );

    // Check whether a job exists within a tenant.
    boolean existsByIdAndTenant_Id(
            UUID id,
            UUID tenantId
    );
}
