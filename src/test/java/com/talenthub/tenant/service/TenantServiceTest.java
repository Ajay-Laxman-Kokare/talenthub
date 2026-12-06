
package com.talenthub.tenant.service;

import com.talenthub.common.exception.BusinessRuleViolationException;
import com.talenthub.common.security.AuthorizationService;
import org.springframework.security.access.AccessDeniedException;
import com.talenthub.common.exception.DuplicateResourceException;
import com.talenthub.identity.entity.MembershipRole;
import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.Role;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.entity.User;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.tenant.context.TenantContext;
import com.talenthub.tenant.dto.TenantUpdateRequest;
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
class TenantServiceTest {

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private AuthorizationService authorizationService;

    @Mock
    private TenantMembershipRepository membershipRepository;

    @Mock
    private Tenant tenant;

    @Mock
    private TenantMembership membership;

    @Mock
    private User user;

    @Mock
    private MembershipRole membershipRole;

    @Mock
    private Role role;

    @InjectMocks
    private TenantService tenantService;

    private final UUID tenantId = UUID.randomUUID();
    private final UUID membershipId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        TenantContext.set(tenantId, membershipId, userId);

        lenient().when(tenantRepository.findById(tenantId))
                .thenReturn(Optional.of(tenant));
        lenient().when(tenant.getStatus())
                .thenReturn(TenantStatus.ACTIVE);

        lenient().when(membershipRepository.findByIdAndTenant_Id(
                membershipId, tenantId
        )).thenReturn(Optional.of(membership));

        lenient().when(membership.getStatus())
                .thenReturn(MembershipStatus.ACTIVE);
        lenient().when(membership.getUser()).thenReturn(user);
        lenient().when(membership.getTenant()).thenReturn(tenant);
        lenient().when(user.getId()).thenReturn(userId);
        lenient().when(tenant.getId()).thenReturn(tenantId);

        lenient().when(membership.getMembershipRoles())
                .thenReturn(List.of(membershipRole));
        lenient().when(membershipRole.getRole()).thenReturn(role);
        lenient().when(role.getName()).thenReturn("TENANT_ADMIN");
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldReturnCurrentTenantForActiveMember() {
        Tenant result = tenantService.getCurrentTenant();

        assertSame(tenant, result);

        verify(tenantRepository).findById(tenantId);
        verify(membershipRepository).findByIdAndTenant_Id(
                membershipId, tenantId
        );
    }

    @Test
    void shouldUpdateTenantForTenantAdmin() {
        when(tenantRepository.existsBySlugIgnoreCaseAndIdNot(
                "talenthub-updated", tenantId
        )).thenReturn(false);

        when(tenantRepository.save(tenant)).thenReturn(tenant);

        Tenant result = tenantService.updateCurrentTenant(
                new TenantUpdateRequest(
                        "TalentHub Updated",
                        "talenthub-updated"
                )
        );

        assertSame(tenant, result);

        verify(tenant).updateProfile(
                "TalentHub Updated",
                "talenthub-updated"
        );
        verify(tenantRepository).save(tenant);
    }

    @Test
    void shouldRejectTenantUpdateForNonAdminMember() {
        doThrow(new AccessDeniedException("Forbidden"))
                .when(authorizationService).requireTenantAdmin();

        assertThrows(
                AccessDeniedException.class,
                () -> tenantService.updateCurrentTenant(
                        new TenantUpdateRequest(
                                "Updated Name",
                                "updated-name"
                        )
                )
        );

        verify(tenantRepository, never())
                .existsBySlugIgnoreCaseAndIdNot(any(), any());
        verify(tenantRepository, never()).save(any());
    }

    @Test
    void shouldRejectDuplicateTenantSlug() {
        when(tenantRepository.existsBySlugIgnoreCaseAndIdNot(
                "existing-tenant", tenantId
        )).thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> tenantService.updateCurrentTenant(
                        new TenantUpdateRequest(
                                "Updated Name",
                                "existing-tenant"
                        )
                )
        );

        verify(tenantRepository, never()).save(any());
    }

    @Test
    void shouldRejectAccessWhenTenantIsSuspended() {
        when(tenant.getStatus()).thenReturn(TenantStatus.SUSPENDED);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> tenantService.getCurrentTenant()
        );

        verify(membershipRepository, never())
                .findByIdAndTenant_Id(any(), any());
    }

    @Test
    void shouldRejectAccessWhenMembershipIsInactive() {
        when(membership.getStatus()).thenReturn(MembershipStatus.SUSPENDED);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> tenantService.getCurrentTenant()
        );
    }

    @Test
    void shouldRejectTenantUpdateWhenMembershipBelongsToAnotherUser() {
        when(user.getId()).thenReturn(UUID.randomUUID());

        assertThrows(
                BusinessRuleViolationException.class,
                () -> tenantService.updateCurrentTenant(
                        new TenantUpdateRequest(
                                "Updated Name",
                                "updated-name"
                        )
                )
        );

        verify(tenantRepository, never()).save(any());
    }
}
