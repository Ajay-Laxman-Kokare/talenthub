
package com.talenthub.candidate.repository;

import com.talenthub.candidate.entity.Candidate;
import com.talenthub.candidate.entity.CandidateStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CandidateRepository extends
        JpaRepository<Candidate, UUID>,
        org.springframework.data.jpa.repository.JpaSpecificationExecutor<Candidate> {
    // Find a candidate within a specific tenant.
    Optional<Candidate> findByIdAndTenant_Id(
            UUID id,
            UUID tenantId
    );

    // Retrieve candidates belonging to a tenant.
    Page<Candidate> findAllByTenant_Id(
            UUID tenantId,
            Pageable pageable
    );

    // Retrieve candidates by tenant and status.
    Page<Candidate> findAllByTenant_IdAndStatus(
            UUID tenantId,
            CandidateStatus status,
            Pageable pageable
    );

    // Search candidates by name, email, or current job title.
    @Query("""
            SELECT c
            FROM Candidate c
            WHERE c.tenant.id = :tenantId
              AND (
                    LOWER(c.firstName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                 OR LOWER(c.lastName) LIKE LOWER(CONCAT('%', :keyword, '%'))
                 OR LOWER(c.email) LIKE LOWER(CONCAT('%', :keyword, '%'))
                 OR LOWER(c.currentTitle) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            """)
    Page<Candidate> searchByKeyword(
            @Param("tenantId") UUID tenantId,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    // Check whether an email already exists inside a tenant.
    boolean existsByTenant_IdAndEmailIgnoreCase(
            UUID tenantId,
            String email
    );

    // Check duplicate email while excluding the current candidate.
    boolean existsByTenant_IdAndEmailIgnoreCaseAndIdNot(
            UUID tenantId,
            String email,
            UUID candidateId
    );

    // Count candidates belonging to a tenant.
    long countByTenant_Id(UUID tenantId);

    // Count candidates by tenant and status.
    long countByTenant_IdAndStatus(
            UUID tenantId,
            CandidateStatus status
    );
}
