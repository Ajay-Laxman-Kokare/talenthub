package com.talenthub.job.service;

import com.talenthub.common.security.AuthorizationService;
import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.entity.User;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.job.entity.Job;
import com.talenthub.job.entity.JobStatus;
import com.talenthub.job.repository.JobRepository;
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
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock private JobRepository jobRepository;
    @Mock private TenantRepository tenantRepository;
    @Mock private TenantMembershipRepository membershipRepository;
    @Mock private RecruiterRepository recruiterRepository;
    @Mock private AuthorizationService authorizationService;

    @Mock private Tenant tenant;
    @Mock private TenantMembership membership;
    @Mock private User user;
    @Mock private Job job;

    @InjectMocks
    private JobService jobService;

    private final UUID tenantId = UUID.randomUUID();
    private final UUID membershipId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final UUID jobId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        TenantContext.set(tenantId, membershipId, userId);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    private void stubActiveActor() {
        when(tenantRepository.findById(tenantId))
                .thenReturn(Optional.of(tenant));
        when(tenant.getStatus()).thenReturn(TenantStatus.ACTIVE);

        when(membershipRepository.findByIdAndTenant_Id(
                membershipId, tenantId
        )).thenReturn(Optional.of(membership));
        when(membership.getStatus()).thenReturn(MembershipStatus.ACTIVE);
        when(membership.getUser()).thenReturn(user);
        when(user.getId()).thenReturn(userId);
    }

    @Test
    void shouldReturnJobsForAuthenticatedTenant() {
        PageRequest pageable = PageRequest.of(0, 10);
        Page<Job> expected = new PageImpl<>(List.of(job));

        when(jobRepository.findAllByTenant_Id(tenantId, pageable))
                .thenReturn(expected);

        Page<Job> result = jobService.getAllJobs(tenantId, pageable);

        assertEquals(1, result.getTotalElements());
        verify(jobRepository).findAllByTenant_Id(tenantId, pageable);
    }

    @Test
    void shouldRejectReadForAnotherTenant() {
        UUID anotherTenant = UUID.randomUUID();

        assertThrows(
                RuntimeException.class,
                () -> jobService.getAllJobs(
                        anotherTenant, PageRequest.of(0, 10)
                )
        );

        verifyNoInteractions(jobRepository);
    }

    @Test
    void shouldUpdateJobForAuthorizedActor() {
        stubActiveActor();

        when(jobRepository.findByIdAndTenant_Id(jobId, tenantId))
                .thenReturn(Optional.of(job));
        when(job.getStatus()).thenReturn(JobStatus.OPEN);
        when(jobRepository.save(job)).thenReturn(job);

        var request = new com.talenthub.job.dto.JobUpdateRequest(
                null, null, null, null, null,
                null, null, null, null, null, null
        );

        Job result = jobService.updateJob(jobId, request);

        assertSame(job, result);
        verify(authorizationService).requireRecruitmentWritePermission();
        verify(jobRepository).save(job);
    }

    @Test
    void shouldDenyJobUpdateWhenActorLacksWritePermission() {
        doThrow(new AccessDeniedException("Forbidden"))
                .when(authorizationService)
                .requireRecruitmentWritePermission();

        var request = new com.talenthub.job.dto.JobUpdateRequest(
                null, null, null, null, null,
                null, null, null, null, null, null
        );

        assertThrows(
                AccessDeniedException.class,
                () -> jobService.updateJob(jobId, request)
        );

        verifyNoInteractions(tenantRepository, membershipRepository, jobRepository);
    }

    @Test
    void shouldPublishJobForAuthorizedActor() {
        stubActiveActor();

        when(jobRepository.findByIdAndTenant_Id(jobId, tenantId))
                .thenReturn(Optional.of(job));
        when(jobRepository.save(job)).thenReturn(job);

        Job result = jobService.publishJob(jobId);

        assertSame(job, result);
        verify(job).publish();
        verify(authorizationService).requireRecruitmentWritePermission();
    }
}
