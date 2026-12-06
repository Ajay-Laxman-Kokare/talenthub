
package com.talenthub.job.service;

import com.talenthub.identity.entity.MembershipStatus;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.identity.repository.TenantMembershipRepository;
import com.talenthub.job.dto.JobCreateRequest;
import com.talenthub.job.dto.JobUpdateRequest;
import com.talenthub.job.entity.EmploymentType;
import com.talenthub.job.entity.Job;
import com.talenthub.job.entity.JobStatus;
import com.talenthub.job.entity.WorkplaceType;
import com.talenthub.job.repository.JobRepository;
import com.talenthub.recruiter.entity.Recruiter;
import com.talenthub.recruiter.repository.RecruiterRepository;
import com.talenthub.tenant.context.TenantContext;
import com.talenthub.tenant.entity.Tenant;
import com.talenthub.tenant.entity.TenantStatus;
import com.talenthub.tenant.repository.TenantRepository;
import com.talenthub.common.exception.BusinessRuleViolationException;
import com.talenthub.common.security.AuthorizationService;
import com.talenthub.common.exception.ResourceNotFoundException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class JobService {

    private final JobRepository jobRepository;
    private final TenantRepository tenantRepository;
    private final TenantMembershipRepository membershipRepository;
    private final RecruiterRepository recruiterRepository;
    private final AuthorizationService authorizationService;

    public JobService(
            JobRepository jobRepository,
            TenantRepository tenantRepository,
            TenantMembershipRepository membershipRepository,
            RecruiterRepository recruiterRepository,
            AuthorizationService authorizationService
    ) {
        this.jobRepository = Objects.requireNonNull(jobRepository);
        this.tenantRepository = Objects.requireNonNull(tenantRepository);
        this.membershipRepository =
                Objects.requireNonNull(membershipRepository);
        this.recruiterRepository =
                Objects.requireNonNull(recruiterRepository);
        this.authorizationService =
                Objects.requireNonNull(authorizationService);
    }

    // CREATE JOB

    @Transactional
    public Job createJob(JobCreateRequest request) {
        Objects.requireNonNull(request, "Job request is required");
        authorizationService.requireRecruitmentWritePermission();

        Actor actor = requireActiveActor();

        Job job = new Job(
                actor.tenant(),
                actor.membership(),
                request.title(),
                EmploymentType.valueOf(
                        request.employmentType().name()
                ),
                WorkplaceType.valueOf(
                        request.workplaceType().name()
                ),
                request.openings()
        );

        job.updateDescription(request.description());
        job.updateLocation(request.location());
        job.updateClosingDate(request.closingDate());

        if (request.salaryMin() != null
                || request.salaryMax() != null
                || request.salaryCurrency() != null) {
            job.updateSalary(
                    request.salaryMin(),
                    request.salaryMax(),
                    request.salaryCurrency()
            );
        }

        assignRecruiterIfProvided(
                job, request.recruiterId(), actor.tenantId()
        );

        return jobRepository.save(job);
    }

    // UPDATE JOB

    @Transactional
    public Job updateJob(UUID jobId, JobUpdateRequest request) {
        Objects.requireNonNull(jobId, "Job ID is required");
        Objects.requireNonNull(request, "Job update request is required");
        authorizationService.requireRecruitmentWritePermission();

        Actor actor = requireActiveActor();
        Job job = findJob(jobId, actor.tenantId());

        ensureEditable(job);

        try {
            if (request.title() != null) {
                job.updateTitle(request.title());
            }

            if (request.description() != null) {
                job.updateDescription(request.description());
            }

            if (request.employmentType() != null) {
                job.updateEmploymentType(
                        EmploymentType.valueOf(
                                request.employmentType().name()
                        )
                );
            }

            if (request.workplaceType() != null) {
                job.updateWorkplaceType(
                        WorkplaceType.valueOf(
                                request.workplaceType().name()
                        )
                );
            }

            if (request.location() != null) {
                job.updateLocation(request.location());
            }

            if (request.openings() != null) {
                job.updateOpenings(request.openings());
            }

            if (request.closingDate() != null) {
                job.updateClosingDate(request.closingDate());
            }

            if (request.salaryMin() != null
                    || request.salaryMax() != null
                    || request.salaryCurrency() != null) {

                job.updateSalary(
                        request.salaryMin() != null
                                ? request.salaryMin()
                                : job.getSalaryMin(),
                        request.salaryMax() != null
                                ? request.salaryMax()
                                : job.getSalaryMax(),
                        request.salaryCurrency() != null
                                ? request.salaryCurrency()
                                : job.getSalaryCurrency()
                );
            }

            if (request.recruiterId() != null) {
                assignRecruiterIfProvided(
                        job, request.recruiterId(), actor.tenantId()
                );
            }

            return jobRepository.save(job);

        } catch (IllegalArgumentException exception) {
            throw new BusinessRuleViolationException(
                    exception.getMessage()
            );
        }
    }

    // READ JOB

    public Job getJob(UUID jobId, UUID tenantId) {
        validateTenantScope(tenantId);
        Objects.requireNonNull(jobId, "Job ID is required");
        return findJob(jobId, tenantId);
    }

    public Page<Job> getAllJobs(UUID tenantId, Pageable pageable) {
        validateTenantScope(tenantId);
        Objects.requireNonNull(pageable, "Pageable is required");
        return jobRepository.findAllByTenant_Id(tenantId, pageable);
    }

    public Page<Job> getJobsByStatus(
            UUID tenantId,
            JobStatus status,
            Pageable pageable
    ) {
        validateTenantScope(tenantId);
        Objects.requireNonNull(status, "Job status is required");
        Objects.requireNonNull(pageable, "Pageable is required");

        return jobRepository.findAllByTenant_IdAndStatus(
                tenantId, status, pageable
        );
    }

    public Page<Job> searchJobs(
            UUID tenantId,
            String keyword,
            Pageable pageable
    ) {
        validateTenantScope(tenantId);
        Objects.requireNonNull(pageable, "Pageable is required");

        if (keyword == null || keyword.isBlank()) {
            throw new BusinessRuleViolationException(
                    "Search keyword cannot be blank"
            );
        }

        return jobRepository.searchByKeyword(
                tenantId, keyword.trim(), pageable
        );
    }

    public boolean jobExists(UUID jobId, UUID tenantId) {
        validateTenantScope(tenantId);
        Objects.requireNonNull(jobId, "Job ID is required");

        return jobRepository.existsByIdAndTenant_Id(jobId, tenantId);
    }

    public long countJobs(UUID tenantId) {
        validateTenantScope(tenantId);
        return jobRepository.countByTenant_Id(tenantId);
    }

    public long countJobsByStatus(
            UUID tenantId,
            JobStatus status
    ) {
        validateTenantScope(tenantId);
        Objects.requireNonNull(status, "Job status is required");

        return jobRepository.countByTenant_IdAndStatus(
                tenantId, status
        );
    }

    // JOB LIFECYCLE

    @Transactional
    public Job publishJob(UUID jobId) {
        return changeStatus(jobId, JobAction.PUBLISH);
    }

    @Transactional
    public Job putJobOnHold(UUID jobId) {
        return changeStatus(jobId, JobAction.HOLD);
    }

    @Transactional
    public Job closeJob(UUID jobId) {
        return changeStatus(jobId, JobAction.CLOSE);
    }

    @Transactional
    public Job cancelJob(UUID jobId) {
        return changeStatus(jobId, JobAction.CANCEL);
    }

    private Job changeStatus(UUID jobId, JobAction action) {
        Objects.requireNonNull(jobId, "Job ID is required");
        authorizationService.requireRecruitmentWritePermission();

        Actor actor = requireActiveActor();
        Job job = findJob(jobId, actor.tenantId());

        try {
            switch (action) {
                case PUBLISH -> job.publish();
                case HOLD -> job.putOnHold();
                case CLOSE -> job.close();
                case CANCEL -> job.cancel();
            }

            return jobRepository.save(job);

        } catch (IllegalStateException exception) {
            throw new BusinessRuleViolationException(
                    exception.getMessage()
            );
        }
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
                    "Jobs cannot be modified for an inactive tenant"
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

        return new Actor(tenantId, tenant, membership);
    }

    private void validateTenantScope(UUID tenantId) {
        Objects.requireNonNull(tenantId, "Tenant ID is required");

        if (!TenantContext.requireTenantId().equals(tenantId)) {
            throw new BusinessRuleViolationException(
                    "Requested tenant does not match authenticated tenant"
            );
        }
    }

    private Job findJob(UUID jobId, UUID tenantId) {
        return jobRepository.findByIdAndTenant_Id(jobId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Job not found")
                );
    }

    private void assignRecruiterIfProvided(
            Job job,
            UUID recruiterId,
            UUID tenantId
    ) {
        if (recruiterId == null) {
            return;
        }

        Recruiter recruiter = recruiterRepository
                .findByIdAndTenant_Id(recruiterId, tenantId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Recruiter not found in this tenant"
                        )
                );

        job.assignRecruiter(recruiter);
    }

    private void ensureEditable(Job job) {
        if (job.getStatus() == JobStatus.CLOSED
                || job.getStatus() == JobStatus.CANCELLED) {
            throw new BusinessRuleViolationException(
                    "Closed or cancelled jobs cannot be updated"
            );
        }
    }

    private record Actor(
            UUID tenantId,
            Tenant tenant,
            TenantMembership membership
    ) {
    }

    private enum JobAction {
        PUBLISH,
        HOLD,
        CLOSE,
        CANCEL
    }
}
