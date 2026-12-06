
package com.talenthub.application.repository;

import com.talenthub.application.entity.Application;
import com.talenthub.application.entity.ApplicationStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ApplicationRepository extends JpaRepository<Application, UUID> {

    // Find an application within a specific tenant.
    Optional<Application> findByIdAndTenant_Id(
            UUID id,
            UUID tenantId
    );

    // Retrieve all applications belonging to a tenant.
    Page<Application> findAllByTenant_Id(
            UUID tenantId,
            Pageable pageable
    );

    // Retrieve applications by tenant and status.
    Page<Application> findAllByTenant_IdAndStatus(
            UUID tenantId,
            ApplicationStatus status,
            Pageable pageable
    );

    // Retrieve applications for a particular job within a tenant.
    Page<Application> findAllByTenant_IdAndJobId(
            UUID tenantId,
            UUID jobId,
            Pageable pageable
    );

    // Retrieve applications for a particular candidate within a tenant.
    Page<Application> findAllByTenant_IdAndCandidateId(
            UUID tenantId,
            UUID candidateId,
            Pageable pageable
    );

    // Check whether a candidate has already applied for a job.
    boolean existsByTenant_IdAndCandidateIdAndJobId(
            UUID tenantId,
            UUID candidateId,
            UUID jobId
    );

    // Count applications by tenant and status.
    long countByTenant_IdAndStatus(
            UUID tenantId,
            ApplicationStatus status
    );

    // Count applications for a particular job.
    long countByTenant_IdAndJobId(
            UUID tenantId,
            UUID jobId
    );
}
