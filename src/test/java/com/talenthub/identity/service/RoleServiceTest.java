
package com.talenthub.identity.service;

import com.talenthub.common.exception.ResourceNotFoundException;
import com.talenthub.identity.entity.Role;
import com.talenthub.identity.repository.RoleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoleServiceTest {

    @Mock
    RoleRepository roleRepository;

    @Mock
    Role role;

    @InjectMocks
    RoleService roleService;

    @Test
    void shouldFindRoleById() {
        UUID roleId = UUID.randomUUID();

        when(roleRepository.findById(roleId))
                .thenReturn(Optional.of(role));

        assertSame(role, roleService.getRole(roleId));
    }

    @Test
    void shouldNormalizeRoleName() {
        when(roleRepository.findByName("TENANT_ADMIN"))
                .thenReturn(Optional.of(role));

        assertSame(role, roleService.getRoleByName(" tenant_admin "));
        verify(roleRepository).findByName("TENANT_ADMIN");
    }

    @Test
    void shouldReturnAllRolesInRepositoryOrder() {
        when(roleRepository.findAllByOrderByNameAsc())
                .thenReturn(List.of(role));

        assertEquals(1, roleService.getAllRoles().size());
    }

    @Test
    void shouldCheckRoleExistenceUsingNormalizedName() {
        when(roleRepository.existsByName("RECRUITER"))
                .thenReturn(true);

        assertTrue(roleService.roleExists(" recruiter "));
        verify(roleRepository).existsByName("RECRUITER");
    }

    @Test
    void shouldRejectBlankRoleName() {
        assertThrows(
                IllegalArgumentException.class,
                () -> roleService.getRoleByName(" ")
        );

        verify(roleRepository, never()).findByName(any());
    }

    @Test
    void shouldThrowWhenRoleDoesNotExist() {
        UUID roleId = UUID.randomUUID();

        when(roleRepository.findById(roleId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> roleService.getRole(roleId)
        );
    }
}
