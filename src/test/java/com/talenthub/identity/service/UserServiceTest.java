
package com.talenthub.identity.service;

import com.talenthub.common.exception.BusinessRuleViolationException;
import com.talenthub.common.security.AuthorizationService;
import org.springframework.security.access.AccessDeniedException;
import com.talenthub.common.exception.DuplicateResourceException;
import com.talenthub.identity.dto.UserCreateRequest;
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
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock UserRepository userRepository;
    @Mock TenantRepository tenantRepository;
    @Mock TenantMembershipRepository membershipRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuthorizationService authorizationService;

    @Mock Tenant tenant;
    @Mock TenantMembership actorMembership;
    @Mock User actorUser;
    @Mock MembershipRole membershipRole;
    @Mock Role adminRole;
    @Mock User currentUser;

    @InjectMocks UserService userService;

    private final UUID tenantId = UUID.randomUUID();
    private final UUID membershipId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        TenantContext.set(tenantId, membershipId, userId);

        lenient().when(userRepository.findById(userId))
                .thenReturn(Optional.of(currentUser));

        lenient().when(tenantRepository.findById(tenantId))
                .thenReturn(Optional.of(tenant));
        lenient().when(tenant.getStatus())
                .thenReturn(TenantStatus.ACTIVE);

        lenient().when(membershipRepository.findByIdAndTenant_Id(
                membershipId, tenantId
        )).thenReturn(Optional.of(actorMembership));

        lenient().when(actorMembership.getStatus())
                .thenReturn(MembershipStatus.ACTIVE);
        lenient().when(actorMembership.getUser()).thenReturn(actorUser);
        lenient().when(actorUser.getId()).thenReturn(userId);

        lenient().when(actorMembership.getMembershipRoles())
                .thenReturn(List.of(membershipRole));
        lenient().when(membershipRole.getRole()).thenReturn(adminRole);
        lenient().when(adminRole.getName()).thenReturn("TENANT_ADMIN");
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldReturnCurrentUser() {
        assertSame(currentUser, userService.getCurrentUser());
        verify(userRepository).findById(userId);
    }

    @Test
    void shouldUpdateOnlyCurrentUserName() {
        when(userRepository.save(currentUser)).thenReturn(currentUser);

        User result = userService.updateCurrentUser("Ajay", "Kokare");

        assertSame(currentUser, result);
        verify(currentUser).changeName("Ajay", "Kokare");
        verify(userRepository).save(currentUser);
    }

    @Test
    void shouldCreateUserForTenantAdminAndEncodePassword() {
        when(userRepository.existsByEmailIgnoreCase("new@example.com"))
                .thenReturn(false);
        when(passwordEncoder.encode("StrongPassword123"))
                .thenReturn("encoded-password");
        when(userRepository.save(any(User.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User result = userService.createUser(
                new UserCreateRequest(
                        " New@Example.com ",
                        "New",
                        "User",
                        "StrongPassword123"
                )
        );

        assertEquals("new@example.com", result.getEmail());
        assertEquals("encoded-password", result.getPasswordHash());

        verify(passwordEncoder).encode("StrongPassword123");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void shouldRejectUserCreationForNonAdmin() {
        doThrow(new AccessDeniedException("Forbidden"))
                .when(authorizationService).requireTenantAdmin();

        assertThrows(
                AccessDeniedException.class,
                () -> userService.createUser(
                        new UserCreateRequest(
                                "new@example.com",
                                "New",
                                "User",
                                "StrongPassword123"
                        )
                )
        );

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("new@example.com"))
                .thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> userService.createUser(
                        new UserCreateRequest(
                                "new@example.com",
                                "New",
                                "User",
                                "StrongPassword123"
                        )
                )
        );

        verify(userRepository, never()).save(any());
    }

    @Test
    void shouldRejectCreationWhenAuthorizationFails() {
        doThrow(new AccessDeniedException("Forbidden"))
                .when(authorizationService).requireTenantAdmin();

        assertThrows(
                AccessDeniedException.class,
                () -> userService.createUser(
                        new UserCreateRequest(
                                "new@example.com",
                                "New",
                                "User",
                                "StrongPassword123"
                        )
                )
        );

        verify(userRepository, never()).save(any());
    }
}
