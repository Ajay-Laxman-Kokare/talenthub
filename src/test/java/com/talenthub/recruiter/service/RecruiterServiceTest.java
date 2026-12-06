package com.talenthub.recruiter.service;

import com.talenthub.common.exception.BusinessRuleViolationException;
import com.talenthub.common.exception.DuplicateResourceException;
import com.talenthub.common.exception.ResourceNotFoundException;
import com.talenthub.common.security.AuthorizationService;
import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.entity.User;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.recruiter.dto.RecruiterCreateRequest;
import com.talenthub.recruiter.dto.RecruiterUpdateRequest;
import com.talenthub.recruiter.entity.Recruiter;
import com.talenthub.recruiter.repository.RecruiterRepository;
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
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecruiterServiceTest {

    @Mock
    private RecruiterRepository recruiterRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private TenantMembershipRepository membershipRepository;

    @Mock
    private AuthorizationService authorizationService;

    @Mock
    private Tenant tenant;

    @Mock
    private TenantMembership membership;

    @Mock
    private User user;

    @InjectMocks
    private RecruiterService recruiterService;

    private final UUID tenantId = UUID.randomUUID();
    private final UUID membershipId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final UUID recruiterId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        TenantContext.set(tenantId, membershipId, userId);

        lenient().when(tenantRepository.findById(tenantId))
                .thenReturn(Optional.of(tenant));
        lenient().when(tenant.getId()).thenReturn(tenantId);
        lenient().when(tenant.getStatus()).thenReturn(TenantStatus.ACTIVE);

        lenient().when(membershipRepository.findByIdAndTenant_Id(
                membershipId, tenantId
        )).thenReturn(Optional.of(membership));

        lenient().when(membership.getId()).thenReturn(membershipId);
        lenient().when(membership.getTenant()).thenReturn(tenant);
        lenient().when(membership.getUser()).thenReturn(user);
        lenient().when(membership.getStatus()).thenReturn(MembershipStatus.ACTIVE);
        lenient().when(user.getId()).thenReturn(userId);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void shouldCreateRecruiterSuccessfully() {
        when(recruiterRepository.findByTenant_IdAndMembership_Id(
                tenantId, membershipId
        )).thenReturn(Optional.empty());

        when(recruiterRepository.save(any(Recruiter.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Recruiter result = recruiterService.createRecruiter(
                new RecruiterCreateRequest("Talent Acquisition", "+919876543210")
        );

        assertNotNull(result);
        assertEquals(tenantId, result.getTenant().getId());
        assertEquals(membershipId, result.getMembership().getId());
        assertEquals("Talent Acquisition", result.getJobTitle());

        verify(authorizationService).requireRecruiterOrTenantAdmin();
        verify(recruiterRepository).save(any(Recruiter.class));
    }

    @Test
    void shouldRejectDuplicateRecruiterProfile() {
        when(recruiterRepository.findByTenant_IdAndMembership_Id(
                tenantId, membershipId
        )).thenReturn(Optional.of(mock(Recruiter.class)));

        assertThrows(
                DuplicateResourceException.class,
                () -> recruiterService.createRecruiter(
                        new RecruiterCreateRequest("Recruiter", null)
                )
        );

        verify(recruiterRepository, never()).save(any());
    }

    @Test
    void shouldRejectRecruiterCreationForInactiveTenant() {
        when(tenant.getStatus()).thenReturn(TenantStatus.SUSPENDED);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> recruiterService.createRecruiter(
                        new RecruiterCreateRequest("Recruiter", null)
                )
        );

        verify(recruiterRepository, never()).save(any());
    }

    @Test
    void shouldRejectRecruiterCreationWithoutRecruiterOrAdminRole() {
        doThrow(new AccessDeniedException("Insufficient permissions"))
                .when(authorizationService)
                .requireRecruiterOrTenantAdmin();

        assertThrows(
                AccessDeniedException.class,
                () -> recruiterService.createRecruiter(
                        new RecruiterCreateRequest("Recruiter", null)
                )
        );

        verify(recruiterRepository, never()).save(any());
    }

    @Test
    void shouldUpdateRecruiterAndPreserveUnspecifiedFields() {
        Recruiter recruiter = mock(Recruiter.class);

        when(recruiterRepository.findByIdAndTenant_Id(
                recruiterId, tenantId
        )).thenReturn(Optional.of(recruiter));

        when(recruiter.getMembership()).thenReturn(membership);
        when(recruiter.getPhone()).thenReturn("+919876543210");
        when(recruiterRepository.save(recruiter)).thenReturn(recruiter);

        Recruiter result = recruiterService.updateRecruiter(
                recruiterId,
                new RecruiterUpdateRequest("Senior Recruiter", null)
        );

        assertNotNull(result);

        verify(authorizationService).requireRecruiterProfileAccess(membershipId);
        verify(recruiter).updateProfile(
                "Senior Recruiter",
                "+919876543210"
        );
        verify(recruiterRepository).save(recruiter);
    }

    @Test
    void shouldRejectUnauthorizedRecruiterProfileUpdate() {
        Recruiter recruiter = mock(Recruiter.class);

        when(recruiterRepository.findByIdAndTenant_Id(
                recruiterId, tenantId
        )).thenReturn(Optional.of(recruiter));

        when(recruiter.getMembership()).thenReturn(membership);

        doThrow(new AccessDeniedException("Not profile owner"))
                .when(authorizationService)
                .requireRecruiterProfileAccess(membershipId);

        assertThrows(
                AccessDeniedException.class,
                () -> recruiterService.updateRecruiter(
                        recruiterId,
                        new RecruiterUpdateRequest("Senior Recruiter", null)
                )
        );

        verify(recruiterRepository, never()).save(any());
    }

    @Test
    void shouldNotReturnRecruiterFromAnotherTenant() {
        when(recruiterRepository.findByIdAndTenant_Id(
                recruiterId, tenantId
        )).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> recruiterService.getRecruiter(recruiterId)
        );
    }

    @Test
    void shouldReturnTenantScopedRecruitersAndCount() {
        Recruiter recruiter = mock(Recruiter.class);

        when(recruiterRepository.findAllByTenant_Id(tenantId))
                .thenReturn(List.of(recruiter));
        when(recruiterRepository.countByTenant_Id(tenantId))
                .thenReturn(1L);

        List<Recruiter> result = recruiterService.getAllRecruiters();

        assertEquals(1, result.size());
        assertEquals(1L, recruiterService.countRecruiters());

        verify(recruiterRepository).findAllByTenant_Id(tenantId);
        verify(recruiterRepository).countByTenant_Id(tenantId);
    }
}
