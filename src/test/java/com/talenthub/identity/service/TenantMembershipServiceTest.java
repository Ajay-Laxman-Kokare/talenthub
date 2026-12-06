
package com.talenthub.identity.service;

import com.talenthub.common.exception.BusinessRuleViolationException;
import com.talenthub.common.security.AuthorizationService;
import org.springframework.security.access.AccessDeniedException;
import com.talenthub.common.exception.DuplicateResourceException;
import com.talenthub.common.exception.ResourceNotFoundException;
import com.talenthub.identity.entity.*;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.identity.repository.UserRepository;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TenantMembershipServiceTest {

    @Mock TenantMembershipRepository membershipRepository;
    @Mock TenantRepository tenantRepository;
    @Mock UserRepository userRepository;

    @Mock Tenant tenant;
    @Mock TenantMembership actor;
    @Mock TenantMembership target;
    @Mock User actorUser;
    @Mock User targetUser;
    @Mock MembershipRole membershipRole;
    @Mock Role adminRole;
    @Mock TenantAdminLockService tenantAdminLockService;
    @Mock AuthorizationService authorizationService;

    @InjectMocks TenantMembershipService membershipService;

    private final UUID tenantId = UUID.randomUUID();
    private final UUID actorMembershipId = UUID.randomUUID();
    private final UUID targetMembershipId = UUID.randomUUID();
    private final UUID actorUserId = UUID.randomUUID();
    private final UUID targetUserId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        TenantContext.set(tenantId, actorMembershipId, actorUserId);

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
        lenient().when(actorUser.getId()).thenReturn(actorUserId);

        lenient().when(actor.getMembershipRoles())
                .thenReturn(List.of(membershipRole));
        lenient().when(membershipRole.getRole()).thenReturn(adminRole);
        lenient().when(adminRole.getName()).thenReturn("TENANT_ADMIN");
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldInviteActiveUserToCurrentTenant() {
        when(userRepository.findById(targetUserId))
                .thenReturn(Optional.of(targetUser));
        when(targetUser.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(membershipRepository.existsByTenant_IdAndUser_Id(
                tenantId, targetUserId
        )).thenReturn(false);
        when(membershipRepository.save(any(TenantMembership.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TenantMembership result =
                membershipService.inviteUser(targetUserId);

        assertNotNull(result);
        assertEquals(MembershipStatus.INVITED, result.getStatus());
        assertSame(tenant, result.getTenant());
        assertSame(targetUser, result.getUser());

        verify(membershipRepository).save(any(TenantMembership.class));
    }

    @Test
    void shouldRejectDuplicateMembership() {
        when(userRepository.findById(targetUserId))
                .thenReturn(Optional.of(targetUser));
        when(targetUser.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(membershipRepository.existsByTenant_IdAndUser_Id(
                tenantId, targetUserId
        )).thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> membershipService.inviteUser(targetUserId)
        );

        verify(membershipRepository, never()).save(any());
    }

    @Test
    void shouldRejectInvitationForInactiveUser() {
        when(userRepository.findById(targetUserId))
                .thenReturn(Optional.of(targetUser));
        when(targetUser.getStatus()).thenReturn(UserStatus.DISABLED);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> membershipService.inviteUser(targetUserId)
        );

        verify(membershipRepository, never()).save(any());
    }

    @Test
    void shouldActivateInvitedMembership() {
        when(membershipRepository.findByIdAndTenant_Id(
                targetMembershipId, tenantId
        )).thenReturn(Optional.of(target));
        when(target.getStatus()).thenReturn(MembershipStatus.INVITED);
        when(target.getUser()).thenReturn(targetUser);
        when(targetUser.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(membershipRepository.save(target)).thenReturn(target);

        TenantMembership result = membershipService.updateMembershipStatus(
                targetMembershipId, MembershipStatus.ACTIVE
        );

        assertSame(target, result);
        verify(target).activate();
        verify(membershipRepository).save(target);
    }

    @Test
    void shouldRejectSuspendingLastActiveTenantAdmin() {
        when(membershipRepository.findByIdAndTenant_Id(
                targetMembershipId, tenantId
        )).thenReturn(Optional.of(target));
        when(target.getStatus()).thenReturn(MembershipStatus.ACTIVE);
        when(target.getMembershipRoles()).thenReturn(List.of(membershipRole));
        when(membershipRepository.countActiveTenantAdmins(tenantId))
                .thenReturn(1L);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> membershipService.updateMembershipStatus(
                        targetMembershipId, MembershipStatus.SUSPENDED
                )
        );

        verify(target, never()).suspend();
        verify(membershipRepository, never()).save(target);
    }

    @Test
    void shouldRejectCrossTenantMembershipLookup() {
        when(membershipRepository.findByIdAndTenant_Id(
                targetMembershipId, tenantId
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> membershipService.getMembership(targetMembershipId)
        );
    }

    @Test
    void shouldRejectRoleManagementForNonAdmin() {
        doThrow(new AccessDeniedException("Forbidden"))
                .when(authorizationService).requireTenantAdmin();

        assertThrows(
                AccessDeniedException.class,
                () -> membershipService.getTenantMemberships(
                        org.springframework.data.domain.PageRequest.of(0, 10)
                )
        );

        verify(membershipRepository, never())
                .findAllByTenant_Id(any(), any());
    }
}
