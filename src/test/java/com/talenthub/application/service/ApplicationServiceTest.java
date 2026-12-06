
package com.talenthub.application.service;

import com.talenthub.application.dto.ApplicationCreateRequest;
import com.talenthub.application.entity.Application;
import com.talenthub.application.entity.ApplicationStatus;
import com.talenthub.application.repository.ApplicationRepository;
import com.talenthub.candidate.entity.Candidate;
import com.talenthub.candidate.entity.CandidateStatus;
import com.talenthub.candidate.repository.CandidateRepository;
import com.talenthub.common.security.AuthorizationService;
import com.talenthub.common.exception.BusinessRuleViolationException;
import com.talenthub.common.exception.DuplicateResourceException;
import com.talenthub.common.exception.ResourceNotFoundException;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.job.entity.Job;
import com.talenthub.job.entity.JobStatus;
import com.talenthub.job.repository.JobRepository;
import com.talenthub.tenant.context.TenantContext;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.repository.TenantRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private ApplicationRepository applicationRepository;

    @Mock
    private CandidateRepository candidateRepository;

    @Mock
    private JobRepository jobRepository;

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private TenantMembershipRepository membershipRepository;
    @Mock
    private AuthorizationService authorizationService;

    @InjectMocks
    private ApplicationService applicationService;

    private UUID tenantId;
    private UUID userId;
    private UUID membershipId;
    private UUID candidateId;
    private UUID jobId;

    private Tenant tenant;
    private TenantMembership membership;
    private Candidate candidate;
    private Job job;

    @BeforeEach
    void setUp() {
        tenantId = UUID.randomUUID();
        userId = UUID.randomUUID();
        membershipId = UUID.randomUUID();
        candidateId = UUID.randomUUID();
        jobId = UUID.randomUUID();

        tenant = mock(Tenant.class);
        membership = mock(TenantMembership.class);
        candidate = mock(Candidate.class);
        job = mock(Job.class);

        TenantContext.set(tenantId, membershipId, userId);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    private void stubActiveActor() {
        when(tenantRepository.findById(tenantId))
                .thenReturn(Optional.of(tenant));

        when(tenant.getStatus())
                .thenReturn(com.talenthub.tenant.entity.TenantStatus.ACTIVE);

        when(membershipRepository.findByIdAndTenant_Id(
                membershipId, tenantId
        )).thenReturn(Optional.of(membership));

        when(membership.getStatus())
                .thenReturn(com.talenthub.identity.entity.MembershipStatus.ACTIVE);

        when(membership.getUser())
                .thenReturn(mock(com.talenthub.identity.entity.User.class));

        when(membership.getUser().getId())
                .thenReturn(userId);
    }

    private void stubCandidateAndJob() {
        when(candidateRepository.findByIdAndTenant_Id(candidateId, tenantId))
                .thenReturn(Optional.of(candidate));

        when(candidate.getId()).thenReturn(candidateId);
        when(candidate.getStatus()).thenReturn(CandidateStatus.ACTIVE);

        when(jobRepository.findByIdAndTenant_Id(jobId, tenantId))
                .thenReturn(Optional.of(job));

        when(job.getId()).thenReturn(jobId);
        when(job.getStatus()).thenReturn(JobStatus.OPEN);
    }

    @Test
    void shouldCreateApplicationSuccessfully() {
        stubActiveActor();
        stubCandidateAndJob();

        when(tenant.getId()).thenReturn(tenantId);
        when(candidate.getTenant()).thenReturn(tenant);
        when(job.getTenant()).thenReturn(tenant);
        when(membership.getTenant()).thenReturn(tenant);
        when(membership.getId()).thenReturn(membershipId);

        when(applicationRepository
                .existsByTenant_IdAndCandidateIdAndJobId(
                        tenantId, candidateId, jobId
                )).thenReturn(false);

        when(applicationRepository.saveAndFlush(any(Application.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Application result = applicationService.createApplication(
                new ApplicationCreateRequest(candidateId, jobId)
        );

        assertNotNull(result);
        assertEquals(ApplicationStatus.APPLIED, result.getStatus());

        verify(applicationRepository).saveAndFlush(any(Application.class));
    }

    @Test
    void shouldRejectDuplicateApplication() {
        stubActiveActor();
        stubCandidateAndJob();

        when(applicationRepository
                .existsByTenant_IdAndCandidateIdAndJobId(
                        tenantId, candidateId, jobId
                )).thenReturn(true);

        assertThrows(
                DuplicateResourceException.class,
                () -> applicationService.createApplication(
                        new ApplicationCreateRequest(candidateId, jobId)
                )
        );

        verify(applicationRepository, never())
                .saveAndFlush(any(Application.class));
    }

    @Test
    void shouldRejectApplicationForArchivedCandidate() {
        stubActiveActor();

        when(candidateRepository.findByIdAndTenant_Id(candidateId, tenantId))
                .thenReturn(Optional.of(candidate));

        when(candidate.getStatus()).thenReturn(CandidateStatus.ARCHIVED);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> applicationService.createApplication(
                        new ApplicationCreateRequest(candidateId, jobId)
                )
        );

        verifyNoInteractions(jobRepository);
    }

    @Test
    void shouldNotAllowAccessToAnotherTenantsCandidate() {
        stubActiveActor();

        when(candidateRepository.findByIdAndTenant_Id(candidateId, tenantId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> applicationService.createApplication(
                        new ApplicationCreateRequest(candidateId, jobId)
                )
        );

        verifyNoInteractions(jobRepository);
    }

    @Test
    void shouldRejectApplicationForNonOpenJob() {
        stubActiveActor();

        when(candidateRepository.findByIdAndTenant_Id(candidateId, tenantId))
                .thenReturn(Optional.of(candidate));

        when(candidate.getStatus()).thenReturn(CandidateStatus.ACTIVE);

        when(jobRepository.findByIdAndTenant_Id(jobId, tenantId))
                .thenReturn(Optional.of(job));

        when(job.getStatus()).thenReturn(JobStatus.CLOSED);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> applicationService.createApplication(
                        new ApplicationCreateRequest(candidateId, jobId)
                )
        );

        verify(applicationRepository, never())
                .saveAndFlush(any(Application.class));
    }

    @Test
    void shouldRejectApplicationWhenTenantIsInactive() {
        when(tenantRepository.findById(tenantId))
                .thenReturn(Optional.of(tenant));

        when(tenant.getStatus())
                .thenReturn(com.talenthub.tenant.entity.TenantStatus.SUSPENDED);

        assertThrows(
                BusinessRuleViolationException.class,
                () -> applicationService.createApplication(
                        new ApplicationCreateRequest(candidateId, jobId)
                )
        );

        verifyNoInteractions(candidateRepository);
    }

    @Test
    void shouldRejectNullCreateRequest() {
        assertThrows(
                NullPointerException.class,
                () -> applicationService.createApplication(null)
        );
    }
}
