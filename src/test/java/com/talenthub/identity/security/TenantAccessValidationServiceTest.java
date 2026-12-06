package com.talenthub.identity.security;

import com.talenthub.identity.entity.MembershipRole;
import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.Role;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.entity.User;
import com.talenthub.identity.entity.UserStatus;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.entity.TenantStatus;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TenantAccessValidationServiceTest {

    @Mock
    private TenantMembershipRepository membershipRepository;

    @Mock
    private TenantMembership membership;

    @Mock
    private User user;

    @Mock
    private Tenant tenant;

    @Mock
    private MembershipRole membershipRole;

    @Mock
    private Role role;

    private TenantAccessValidationService service;

    private final UUID userId = UUID.randomUUID();
    private final UUID tenantId = UUID.randomUUID();
    private final UUID membershipId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new TenantAccessValidationService(membershipRepository);
    }

    @Test
    void shouldValidateActiveMembershipAndLoadCurrentRoles() {
        stubActiveMembership();

        when(membership.getMembershipRoles())
                .thenReturn(List.of(membershipRole));
        when(membershipRole.getRole()).thenReturn(role);
        when(role.getName()).thenReturn("TENANT_ADMIN");

        var result = service.validate(userId, tenantId, membershipId);

        assertTrue(result.isPresent());
        assertEquals(userId, result.get().userId());
        assertEquals(tenantId, result.get().tenantId());
        assertEquals(membershipId, result.get().membershipId());

        assertTrue(result.get().authorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_TENANT_ADMIN")));
    }

    @Test
    void shouldRejectInactiveMembership() {
        stubActiveMembership();
        when(membership.getStatus())
                .thenReturn(MembershipStatus.SUSPENDED);

        assertTrue(service.validate(userId, tenantId, membershipId).isEmpty());
    }

    @Test
    void shouldRejectDisabledUser() {
        stubActiveMembership();
        when(user.getStatus()).thenReturn(UserStatus.DISABLED);

        assertTrue(service.validate(userId, tenantId, membershipId).isEmpty());
    }

    @Test
    void shouldRejectSuspendedTenant() {
        stubActiveMembership();
        when(tenant.getStatus()).thenReturn(TenantStatus.SUSPENDED);

        assertTrue(service.validate(userId, tenantId, membershipId).isEmpty());
    }

    @Test
    void shouldRejectMembershipForDifferentUser() {
        stubActiveMembership();
        when(user.getId()).thenReturn(UUID.randomUUID());

        assertTrue(service.validate(userId, tenantId, membershipId).isEmpty());
    }

    @Test
    void shouldRejectMissingMembership() {
        when(membershipRepository
                .findWithSecurityDetailsByIdAndTenant_Id(
                        membershipId, tenantId
                )).thenReturn(Optional.empty());

        assertTrue(service.validate(userId, tenantId, membershipId).isEmpty());
    }

    private void stubActiveMembership() {
        lenient().when(membershipRepository
                .findWithSecurityDetailsByIdAndTenant_Id(
                        membershipId, tenantId
                )).thenReturn(Optional.of(membership));

        lenient().when(membership.getId()).thenReturn(membershipId);
        lenient().when(membership.getStatus())
                .thenReturn(MembershipStatus.ACTIVE);
        lenient().when(membership.getTenant()).thenReturn(tenant);
        lenient().when(membership.getUser()).thenReturn(user);

        lenient().when(tenant.getId()).thenReturn(tenantId);
        lenient().when(tenant.getStatus()).thenReturn(TenantStatus.ACTIVE);

        lenient().when(user.getId()).thenReturn(userId);
        lenient().when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
    }
}
