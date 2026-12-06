
package com.talenthub.candidate.service;

import com.talenthub.candidate.dto.CandidateCreateRequest;
import com.talenthub.candidate.entity.Candidate;
import com.talenthub.candidate.repository.CandidateRepository;
import com.talenthub.common.security.AuthorizationService;
import com.talenthub.common.exception.BusinessRuleViolationException;
import com.talenthub.common.exception.DuplicateResourceException;
import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.entity.User;
import com.talenthub.identity.repository.TenantMembershipRepository;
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

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CandidateServiceTest {

    private static final UUID TENANT_ID = UUID.randomUUID();
    private static final UUID MEMBERSHIP_ID = UUID.randomUUID();
    private static final UUID USER_ID = UUID.randomUUID();

    @Mock
    private CandidateRepository candidateRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private TenantMembershipRepository membershipRepository;

    @Mock
    private RecruiterRepository recruiterRepository;

    @Mock
    private Tenant tenant;

    @Mock
    private TenantMembership membership;

    @Mock
    private User user;
    @Mock
    private AuthorizationService authorizationService;

    @InjectMocks
    private CandidateService candidateService;

    @BeforeEach
    void setUp() {
        TenantContext.set(TENANT_ID, MEMBERSHIP_ID, USER_ID);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    private void stubActiveTenant() {
        when(tenantRepository.findById(TENANT_ID))
                .thenReturn(Optional.of(tenant));

        when(tenant.getStatus())
                .thenReturn(TenantStatus.ACTIVE);
    }

    private void stubActiveMembership() {
        stubActiveMembership(USER_ID);
    }

    private void stubActiveMembership(UUID userId) {
        when(membershipRepository.findByIdAndTenant_Id(
                MEMBERSHIP_ID, TENANT_ID
        )).thenReturn(Optional.of(membership));

        when(membership.getUser()).thenReturn(user);

        when(membership.getStatus())
                .thenReturn(MembershipStatus.ACTIVE);

        when(user.getId()).thenReturn(userId);
    }

    @Test
    void shouldCreateCandidateSuccessfully() {

        stubActiveTenant();
        stubActiveMembership();

        when(membership.getTenant()).thenReturn(tenant);
        when(membership.getId()).thenReturn(MEMBERSHIP_ID);
        when(tenant.getId()).thenReturn(TENANT_ID);

        CandidateCreateRequest request =
                new CandidateCreateRequest(
                        "Rahul",
                        "Sharma",
                        "rahul@test.com",
                        "9876543210",
                        "Java Developer",
                        "TechCorp",
                        "Pune",
                        new BigDecimal("6.5"),
                        "Experienced Java developer",
                        "LINKEDIN",
                        null
                );

        when(candidateRepository.existsByTenant_IdAndEmailIgnoreCase(
                TENANT_ID, "rahul@test.com"
        )).thenReturn(false);

        when(candidateRepository.save(any(Candidate.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Candidate result = candidateService.createCandidate(request);

        assertNotNull(result);
        assertEquals("Rahul", result.getFirstName());
        assertEquals("Sharma", result.getLastName());
        assertEquals("rahul@test.com", result.getEmail());
        assertEquals("TechCorp", result.getCurrentCompany());
        assertEquals(
                new BigDecimal("6.5"),
                result.getYearsExperience()
        );

        verify(candidateRepository).save(any(Candidate.class));
    }

    @Test
    void shouldRejectDuplicateCandidateEmail() {

        stubActiveTenant();
        stubActiveMembership();

        CandidateCreateRequest request =
                new CandidateCreateRequest(
                        "Rahul", "Sharma", "rahul@test.com",
                        null, null, null, null,
                        null, null, null, null
                );

        when(candidateRepository.existsByTenant_IdAndEmailIgnoreCase(
                TENANT_ID, "rahul@test.com"
        )).thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> candidateService.createCandidate(request)
        );

        verify(candidateRepository, never()).save(any());
    }

    @Test
    void shouldRejectCandidateCreationForInactiveTenant() {

        when(tenantRepository.findById(TENANT_ID))
                .thenReturn(Optional.of(tenant));

        when(tenant.getStatus())
                .thenReturn(TenantStatus.DEACTIVATED);

        CandidateCreateRequest request =
                new CandidateCreateRequest(
                        "Rahul", "Sharma", null,
                        null, null, null, null,
                        null, null, null, null
                );

        assertThrows(
                BusinessRuleViolationException.class,
                () -> candidateService.createCandidate(request)
        );

        verify(membershipRepository, never())
                .findByIdAndTenant_Id(any(), any());

        verify(candidateRepository, never()).save(any());
    }

    @Test
    void shouldRejectCandidateCreationWhenMembershipIsInactive() {

        stubActiveTenant();

        when(membershipRepository.findByIdAndTenant_Id(
                MEMBERSHIP_ID, TENANT_ID
        )).thenReturn(Optional.of(membership));

        when(membership.getStatus())
                .thenReturn(MembershipStatus.REVOKED);

        CandidateCreateRequest request =
                new CandidateCreateRequest(
                        "Rahul", "Sharma", null,
                        null, null, null, null,
                        null, null, null, null
                );

        assertThrows(
                BusinessRuleViolationException.class,
                () -> candidateService.createCandidate(request)
        );

        verify(candidateRepository, never()).save(any());
    }

    @Test
    void shouldRejectCandidateCreationWhenUserDoesNotMatchMembership() {

        stubActiveTenant();
        stubActiveMembership(UUID.randomUUID());

        CandidateCreateRequest request =
                new CandidateCreateRequest(
                        "Rahul", "Sharma", null,
                        null, null, null, null,
                        null, null, null, null
                );

        assertThrows(
                BusinessRuleViolationException.class,
                () -> candidateService.createCandidate(request)
        );

        verify(candidateRepository, never()).save(any());
    }

    @Test
    void shouldRejectSearchWithBlankKeyword() {

        assertThrows(
                BusinessRuleViolationException.class,
                () -> candidateService.searchCandidates(
                        TENANT_ID, "   ", PageRequest.of(0, 10)
                )
        );

        verify(candidateRepository, never())
                .searchByKeyword(any(), any(), any());
    }

    @Test
    void shouldNormalizeKeywordBeforeSearching() {

        Pageable pageable = PageRequest.of(0, 10);
        Page<Candidate> expectedPage = new PageImpl<>(List.of());

        when(candidateRepository.searchByKeyword(
                TENANT_ID, "rahul", pageable
        )).thenReturn(expectedPage);

        Page<Candidate> result =
                candidateService.searchCandidates(
                        TENANT_ID, "  RAHUL  ", pageable
                );

        assertNotNull(result);

        verify(candidateRepository).searchByKeyword(
                TENANT_ID, "rahul", pageable
        );
    }

    @Test
    void shouldRejectFilterWhenMinimumExperienceExceedsMaximum() {

        assertThrows(
                BusinessRuleViolationException.class,
                () -> candidateService.filterCandidates(
                        TENANT_ID,
                        null,
                        null,
                        null,
                        new BigDecimal("8"),
                        new BigDecimal("3"),
                        null,
                        null,
                        PageRequest.of(0, 10)
                )
        );
    }

    @Test
    void shouldReturnCandidateCountForTenant() {

        when(candidateRepository.countByTenant_Id(TENANT_ID))
                .thenReturn(5L);

        long result = candidateService.countCandidates(TENANT_ID);

        assertEquals(5L, result);

        verify(candidateRepository)
                .countByTenant_Id(TENANT_ID);
    }

    @Test
    void shouldRejectNullCandidateIdWhenRetrievingCandidate() {

        assertThrows(
                NullPointerException.class,
                () -> candidateService.getCandidate(null, TENANT_ID)
        );

        verify(candidateRepository, never())
                .findByIdAndTenant_Id(any(), any());
    }
}
