
package com.talenthub.identity.repository;

import com.talenthub.identity.entity.MembershipRole;
import com.talenthub.identity.entity.MembershipRoleId;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface MembershipRoleRepository
        extends JpaRepository<MembershipRole, MembershipRoleId> {

    // Retrieve all roles assigned to a membership.
    List<MembershipRole> findAllByIdMembershipId(UUID membershipId);

    // Check whether a membership has a specific role.
    boolean existsByIdMembershipIdAndIdRoleId(
            UUID membershipId,
            UUID roleId
    );

    // Remove a specific role from a membership.
    void deleteByIdMembershipIdAndIdRoleId(
            UUID membershipId,
            UUID roleId
    );

    // Remove all role assignments for a membership.
    void deleteAllByIdMembershipId(UUID membershipId);
}
