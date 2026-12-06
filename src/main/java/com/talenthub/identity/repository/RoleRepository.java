
package com.talenthub.identity.repository;

import com.talenthub.identity.entity.Role;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    // Find a role by its unique name.
    Optional<Role> findByName(String name);

    // Retrieve all available roles.
    List<Role> findAllByOrderByNameAsc();

    // Check whether a role name already exists.
    boolean existsByName(String name);
}
