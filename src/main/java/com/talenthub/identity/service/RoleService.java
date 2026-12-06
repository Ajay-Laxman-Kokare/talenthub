
package com.talenthub.identity.service;

import com.talenthub.common.exception.ResourceNotFoundException;
import com.talenthub.identity.entity.Role;
import com.talenthub.identity.repository.RoleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class RoleService {

    private final RoleRepository roleRepository;

    public RoleService(RoleRepository roleRepository) {
        this.roleRepository = Objects.requireNonNull(roleRepository);
    }

    public Role getRole(UUID roleId) {
        Objects.requireNonNull(roleId, "Role ID is required");

        return roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Role not found"
                ));
    }

    public Role getRoleByName(String name) {
        String normalized = normalize(name);

        return roleRepository.findByName(normalized)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Role not found"
                ));
    }

    public List<Role> getAllRoles() {
        return roleRepository.findAllByOrderByNameAsc();
    }

    public boolean roleExists(String name) {
        return roleRepository.existsByName(normalize(name));
    }

    private String normalize(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Role name is required");
        }
        return name.trim().toUpperCase(Locale.ROOT);
    }
}
