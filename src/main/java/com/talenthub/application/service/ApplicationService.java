
package com.talenthub.application.service;

import com.talenthub.application.dto.ApplicationCreateRequest;
import com.talenthub.application.dto.ApplicationStatusUpdateRequest;
import com.talenthub.application.entity.Application;
import com.talenthub.application.entity.ApplicationStatus;
import com.talenthub.application.repository.ApplicationRepository;
import com.talenthub.candidate.entity.Candidate;
import com.talenthub.candidate.entity.CandidateStatus;
import com.talenthub.candidate.repository.CandidateRepository;
import com.talenthub.common.exception.BusinessRuleViolationException;
import com.talenthub.common.security.AuthorizationService;
import com.talenthub.common.exception.DuplicateResourceException;
import com.talenthub.common.exception.ResourceNotFoundException;
import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.job.entity.Job;
import com.talenthub.job.entity.JobStatus;
import com.talenthub.job.repository.JobRepository;
import com.talenthub.tenant.context.TenantContext;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.entity.TenantStatus;
import com.talenthub.tenant.repository.TenantRepository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final CandidateRepository candidateRepository;
    private final JobRepository jobRepository;
    private final TenantRepository tenantRepository;
    private final TenantMembershipRepository membershipRepository;
    private final AuthorizationService authorizationService;

    public ApplicationService(
            ApplicationRepository applicationRepository,
            CandidateRepository candidateRepository,
            JobRepository jobRepository,
            TenantRepository tenantRepository,
            TenantMembershipRepository membershipRepository,
            AuthorizationService authorizationService
    ) {
        this.applicationRepository = Objects.requireNonNull(
                applicationRepository
        );
        this.candidateRepository = Objects.requireNonNull(
                candidateRepository
        );
        this.jobRepository = Objects.requireNonNull(jobRepository);
        this.tenantRepository = Objects.requireNonNull(tenantRepository);
        this.membershipRepository = Objects.requireNonNull(
                membershipRepository
        );
        this.authorizationService = Objects.requireNonNull(
                authorizationService
        );
    }

    // CREATE APPLICATION

    @Transactional
    public Application createApplication(
            ApplicationCreateRequest request
    ) {
        Objects.requireNonNull(
                request, "Application request is required"
        );
        authorizationService.requireRecruitmentWritePermission();

        Actor actor = requireActiveActor();

        Candidate candidate = candidateRepository
                .findByIdAndTenant_Id(
                        request.candidateId(),
                        actor.tenantId()
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Candidate not found in this tenant"
                        )
                );

        if (candidate.getStatus() != CandidateStatus.ACTIVE) {
            throw new BusinessRuleViolationException(
                    "Archived candidates cannot be submitted for jobs"
            );
        }

        Job job = jobRepository.findByIdAndTenant_Id(
                        request.jobId(),
                        actor.tenantId()
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Job not found in this tenant"
                        )
                );

        if (job.getStatus() != JobStatus.OPEN) {
            throw new BusinessRuleViolationException(
                    "Applications can only be submitted to open jobs"
            );
        }

        if (applicationRepository
                .existsByTenant_IdAndCandidateIdAndJobId(
                        actor.tenantId(),
                        candidate.getId(),
                        job.getId()
                )) {
            throw new DuplicateResourceException(
                    "This candidate has already applied for this job"
            );
        }

        Application application = new Application(
                candidate,
                job,
                actor.membership()
        );

        return applicationRepository.saveAndFlush(application);
    }

    // UPDATE APPLICATION STATUS

    @Transactional
    public Application updateApplicationStatus(
            UUID applicationId,
            ApplicationStatusUpdateRequest request
    ) {
        Objects.requireNonNull(
                applicationId, "Application ID is required"
        );
        Objects.requireNonNull(
                request, "Status update request is required"
        );
        authorizationService.requireRecruitmentWritePermission();

        Actor actor = requireActiveActor();

        Application application = findApplication(
                applicationId,
                actor.tenantId()
        );

        try {
            application.moveToStatus(request.status());
            return applicationRepository.save(application);
        } catch (IllegalStateException exception) {
            throw new BusinessRuleViolationException(
                    exception.getMessage()
            );
        }
    }

    // GET APPLICATION BY ID

    public Application getApplication(
            UUID applicationId,
            UUID tenantId
    ) {
        validateTenantScope(tenantId);
        Objects.requireNonNull(
                applicationId, "Application ID is required"
        );

        return findApplication(applicationId, tenantId);
    }

    // GET ALL APPLICATIONS

    public Page<Application> getAllApplications(
            UUID tenantId,
            Pageable pageable
    ) {
        validateTenantScope(tenantId);
        Objects.requireNonNull(pageable, "Pageable is required");

        return applicationRepository.findAllByTenant_Id(
                tenantId, pageable
        );
    }

    // GET APPLICATIONS BY STATUS

    public Page<Application> getApplicationsByStatus(
            UUID tenantId,
            ApplicationStatus status,
            Pageable pageable
    ) {
        validateTenantScope(tenantId);
        Objects.requireNonNull(status, "Application status is required");
        Objects.requireNonNull(pageable, "Pageable is required");

        return applicationRepository.findAllByTenant_IdAndStatus(
                tenantId, status, pageable
        );
    }

    // GET APPLICATIONS FOR A JOB

    public Page<Application> getApplicationsForJob(
            UUID tenantId,
            UUID jobId,
            Pageable pageable
    ) {
        validateTenantScope(tenantId);
        Objects.requireNonNull(jobId, "Job ID is required");
        Objects.requireNonNull(pageable, "Pageable is required");

        jobRepository.findByIdAndTenant_Id(jobId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Job not found in this tenant"
                        )
                );

        return applicationRepository.findAllByTenant_IdAndJobId(
                tenantId, jobId, pageable
        );
    }

    // GET APPLICATIONS FOR A CANDIDATE

    public Page<Application> getApplicationsForCandidate(
            UUID tenantId,
            UUID candidateId,
            Pageable pageable
    ) {
        validateTenantScope(tenantId);
        Objects.requireNonNull(candidateId, "Candidate ID is required");
        Objects.requireNonNull(pageable, "Pageable is required");

        candidateRepository.findByIdAndTenant_Id(
                        candidateId, tenantId
                )
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Candidate not found in this tenant"
                        )
                );

        return applicationRepository.findAllByTenant_IdAndCandidateId(
                tenantId, candidateId, pageable
        );
    }

    // CHECK DUPLICATE APPLICATION

    public boolean hasCandidateApplied(
            UUID tenantId,
            UUID candidateId,
            UUID jobId
    ) {
        validateTenantScope(tenantId);
        Objects.requireNonNull(candidateId, "Candidate ID is required");
        Objects.requireNonNull(jobId, "Job ID is required");

        return applicationRepository
                .existsByTenant_IdAndCandidateIdAndJobId(
                        tenantId, candidateId, jobId
                );
    }

    // COUNTS

    public long countApplicationsByStatus(
            UUID tenantId,
            ApplicationStatus status
    ) {
        validateTenantScope(tenantId);
        Objects.requireNonNull(status, "Application status is required");

        return applicationRepository.countByTenant_IdAndStatus(
                tenantId, status
        );
    }

    public long countApplicationsForJob(
            UUID tenantId,
            UUID jobId
    ) {
        validateTenantScope(tenantId);
        Objects.requireNonNull(jobId, "Job ID is required");

        jobRepository.findByIdAndTenant_Id(jobId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Job not found in this tenant"
                        )
                );

        return applicationRepository.countByTenant_IdAndJobId(
                tenantId, jobId
        );
    }

    // INTERNAL HELPERS

    private Actor requireActiveActor() {
        UUID tenantId = TenantContext.requireTenantId();
        UUID membershipId = TenantContext.requireMembershipId();
        UUID userId = TenantContext.requireUserId();

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Tenant not found")
                );

        if (tenant.getStatus() != TenantStatus.ACTIVE) {
            throw new BusinessRuleViolationException(
                    "Applications cannot be modified for an inactive tenant"
            );
        }

        TenantMembership membership = membershipRepository
                .findByIdAndTenant_Id(membershipId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Membership not found")
                );

        if (membership.getStatus() != MembershipStatus.ACTIVE
                || membership.getUser() == null
                || !membership.getUser().getId().equals(userId)) {
            throw new BusinessRuleViolationException(
                    "An active tenant membership is required"
            );
        }

        return new Actor(tenantId, membership);
    }

    private void validateTenantScope(UUID tenantId) {
        Objects.requireNonNull(tenantId, "Tenant ID is required");

        if (!TenantContext.requireTenantId().equals(tenantId)) {
            throw new BusinessRuleViolationException(
                    "Requested tenant does not match authenticated tenant"
            );
        }
    }

    private Application findApplication(
            UUID applicationId,
            UUID tenantId
    ) {
        return applicationRepository
                .findByIdAndTenant_Id(applicationId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Application not found"
                        )
                );
    }

    private record Actor(
            UUID tenantId,
            TenantMembership membership
    ) {
    }
}
