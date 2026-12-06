
package com.talenthub.identity.service;

import com.talenthub.common.exception.BusinessRuleViolationException;
import com.talenthub.common.security.AuthorizationService;
import org.springframework.security.access.AccessDeniedException;
import com.talenthub.identity.entity.*;
import com.talenthub.identity.repository.MembershipRoleRepository;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.tenant.context.TenantContext;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.entity.TenantStatus;
import com.talenthub.tenant.repository.TenantRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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
class MembershipRoleServiceTest {

    @Mock TenantMembershipRepository membershipRepository;
    @Mock MembershipRoleRepository membershipRoleRepository;
    @Mock TenantRepository tenantRepository;
    @Mock RoleService roleService;
    @Mock TenantAdminLockService tenantAdminLockService;
    @Mock AuthorizationService authorizationService;

    @Mock Tenant tenant;
    @Mock TenantMembership actor;
    @Mock TenantMembership target;
    @Mock User actorUser;
    @Mock MembershipRole actorMembershipRole;
    @Mock Role adminRole;
    @Mock Role recruiterRole;

    @InjectMocks MembershipRoleService membershipRoleService;

    private final UUID tenantId = UUID.randomUUID();
    private final UUID actorMembershipId = UUID.randomUUID();
    private final UUID targetMembershipId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final UUID recruiterRoleId = UUID.randomUUID();
    private final UUID adminRoleId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        TenantContext.set(tenantId, actorMembershipId, userId);

        lenient().when(tenantRepository.findById(tenantId))
                .thenReturn(Optional.of(tenant));
        lenient().when(tenant.getStatus())
                .thenReturn(TenantStatus.ACTIVE);

        lenient().when(membershipRepository.findByIdAndTenant_Id(
                actorMembershipId, tenantId
        )).thenReturn(Optional.of(actor));

        lenient().when(actor.getStatus())
                .thenReturn(MembershipStatus.ACTIVE);
        lenient().when(actor.getUser()).thenReturn(actorUser);
        lenient().when(actorUser.getId()).thenReturn(userId);
        lenient().when(actor.getMembershipRoles())
                .thenReturn(List.of(actorMembershipRole));
        lenient().when(actorMembershipRole.getRole()).thenReturn(adminRole);
        lenient().when(adminRole.getName()).thenReturn("TENANT_ADMIN");
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldAssignNonAdminRoleToTenantMembership() {
        when(membershipRepository.findByIdAndTenant_Id(
                targetMembershipId, tenantId
        )).thenReturn(Optional.of(target));
        when(target.getStatus()).thenReturn(MembershipStatus.ACTIVE);
        when(roleService.getRole(recruiterRoleId)).thenReturn(recruiterRole);
        when(recruiterRole.getName()).thenReturn("RECRUITER");

        membershipRoleService.assignRole(
                targetMembershipId, recruiterRoleId
        );

        verify(target).assignRole(recruiterRole);
        verify(membershipRepository).save(target);
        verify(tenantAdminLockService, never()).lockTenant(any());
    }

    @Test
    void shouldRejectAssigningTenantAdminRole() {
        when(membershipRepository.findByIdAndTenant_Id(
                targetMembershipId, tenantId
        )).thenReturn(Optional.of(target));
        when(target.getStatus()).thenReturn(MembershipStatus.ACTIVE);
        when(roleService.getRole(adminRoleId)).thenReturn(adminRole);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> membershipRoleService.assignRole(
                        targetMembershipId, adminRoleId
                )
        );

        verify(target, never()).assignRole(any());
        verify(membershipRepository, never()).save(any());
    }

    @Test
    void shouldRejectRoleAssignmentToRevokedMembership() {
        when(membershipRepository.findByIdAndTenant_Id(
                targetMembershipId, tenantId
        )).thenReturn(Optional.of(target));
        when(target.getStatus()).thenReturn(MembershipStatus.REVOKED);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> membershipRoleService.assignRole(
                        targetMembershipId, recruiterRoleId
                )
        );

        verify(roleService, never()).getRole(any());
        verify(membershipRepository, never()).save(any());
    }

    @Test
    void shouldRejectRemovingLastActiveTenantAdminRole() {
        when(membershipRepository.findByIdAndTenant_Id(
                targetMembershipId, tenantId
        )).thenReturn(Optional.of(target));
        when(roleService.getRole(adminRoleId)).thenReturn(adminRole);
        when(adminRole.getName()).thenReturn("TENANT_ADMIN");
        when(target.getStatus()).thenReturn(MembershipStatus.ACTIVE);
        when(membershipRoleRepository.existsByIdMembershipIdAndIdRoleId(
                targetMembershipId, adminRoleId
        )).thenReturn(true);
        when(membershipRepository.countActiveTenantAdmins(tenantId))
                .thenReturn(1L);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> membershipRoleService.removeRole(
                        targetMembershipId, adminRoleId
                )
        );

        verify(target, never()).removeRole(any());
        verify(membershipRepository, never()).save(any());
        verify(tenantAdminLockService).lockTenant(tenantId);
    }

    @Test
    void shouldRemoveNonAdminRole() {
        when(membershipRepository.findByIdAndTenant_Id(
                targetMembershipId, tenantId
        )).thenReturn(Optional.of(target));
        when(roleService.getRole(recruiterRoleId)).thenReturn(recruiterRole);
        when(recruiterRole.getName()).thenReturn("RECRUITER");

        membershipRoleService.removeRole(
                targetMembershipId, recruiterRoleId
        );

        verify(target).removeRole(recruiterRoleId);
        verify(membershipRepository).save(target);
        verify(tenantAdminLockService).lockTenant(tenantId);
    }

    @Test
    void shouldRejectRoleManagementForNonAdmin() {
        doThrow(new AccessDeniedException("Forbidden"))
                .when(authorizationService).requireTenantAdmin();

        assertThrows(
                AccessDeniedException.class,
                () -> membershipRoleService.assignRole(
                        targetMembershipId, recruiterRoleId
                )
        );

        verify(membershipRepository, never()).save(any());
        verify(tenantAdminLockService, never()).lockTenant(any());
    }
}
