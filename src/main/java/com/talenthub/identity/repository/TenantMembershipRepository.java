package com.talenthub.identity.repository;

import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.TenantMembership;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TenantMembershipRepository
        extends JpaRepository<TenantMembership, UUID> {

    Optional<TenantMembership> findByIdAndTenant_Id(
            UUID membershipId, UUID tenantId
    );

    @EntityGraph(attributePaths = {
            "user",
            "tenant",
            "membershipRoles",
            "membershipRoles.role"
    })
    Optional<TenantMembership> findWithSecurityDetailsByIdAndTenant_Id(
            UUID membershipId,
            UUID tenantId
    );

    Optional<TenantMembership> findByTenant_IdAndUser_Id(
            UUID tenantId, UUID userId
    );

    Page<TenantMembership> findAllByTenant_Id(
            UUID tenantId, Pageable pageable
    );

    Page<TenantMembership> findAllByTenant_IdAndStatus(
            UUID tenantId, MembershipStatus status, Pageable pageable
    );

    List<TenantMembership> findAllByUser_Id(UUID userId);

    List<TenantMembership> findAllByUser_IdAndStatus(
            UUID userId, MembershipStatus status
    );

    boolean existsByTenant_IdAndUser_Id(UUID tenantId, UUID userId);

    long countByTenant_Id(UUID tenantId);

    long countByTenant_IdAndStatus(
            UUID tenantId, MembershipStatus status
    );

    @Query("""
            select count(distinct membership.id)
            from TenantMembership membership
            join membership.membershipRoles membershipRole
            join membershipRole.role role
            where membership.tenant.id = :tenantId
              and membership.status = com.talenthub.identity.entity.MembershipStatus.ACTIVE
              and role.name = 'TENANT_ADMIN'
            """)
    long countActiveTenantAdmins(@Param("tenantId") UUID tenantId);
}
