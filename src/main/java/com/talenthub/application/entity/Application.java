
package com.talenthub.application.entity;

import com.talenthub.candidate.entity.Candidate;
import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.job.entity.Job;
import com.talenthub.job.entity.JobStatus;
import com.talenthub.tenant.entity.Tenant;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "applications")
public class Application {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false, updatable = false)
    private Tenant tenant;

    @Column(name = "candidate_id", nullable = false, updatable = false)
    private UUID candidateId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "candidate_id",
            insertable = false,
            updatable = false
    )
    private Candidate candidate;

    @Column(name = "job_id", nullable = false, updatable = false)
    private UUID jobId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "job_id",
            insertable = false,
            updatable = false
    )
    private Job job;

    @Column(name = "created_by_membership_id")
    private UUID createdByMembershipId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "created_by_membership_id",
            insertable = false,
            updatable = false
    )
    private TenantMembership createdByMembership;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ApplicationStatus status;

    @Column(name = "applied_at", nullable = false, updatable = false)
    private Instant appliedAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Application() {
    }

    public Application(
            Candidate candidate,
            Job job,
            TenantMembership createdByMembership
    ) {
        Objects.requireNonNull(candidate, "Candidate is required");
        Objects.requireNonNull(job, "Job is required");

        if (candidate.getId() == null || job.getId() == null) {
            throw new IllegalArgumentException(
                    "Candidate and job must have IDs before creating an application"
            );
        }

        Tenant candidateTenant = Objects.requireNonNull(
                candidate.getTenant(),
                "Candidate tenant is required"
        );

        Tenant jobTenant = Objects.requireNonNull(
                job.getTenant(),
                "Job tenant is required"
        );

        if (!candidateTenant.getId().equals(jobTenant.getId())) {
            throw new IllegalArgumentException(
                    "Candidate and job must belong to the same tenant"
            );
        }

        if (job.getStatus() != JobStatus.OPEN) {
            throw new IllegalStateException(
                    "Applications can only be submitted to open jobs"
            );
        }

        this.tenant = candidateTenant;
        this.candidate = candidate;
        this.candidateId = candidate.getId();
        this.job = job;
        this.jobId = job.getId();

        if (createdByMembership != null) {
            TenantMembership membership = Objects.requireNonNull(
                    createdByMembership,
                    "Creator membership is required"
            );

            Tenant membershipTenant = Objects.requireNonNull(
                    membership.getTenant(),
                    "Creator membership tenant is required"
            );

            if (!this.tenant.getId().equals(membershipTenant.getId())) {
                throw new IllegalArgumentException(
                        "Creator membership must belong to the same tenant"
                );
            }

            if (membership.getId() == null) {
                throw new IllegalArgumentException(
                        "Creator membership must have an ID"
                );
            }

            this.createdByMembership = membership;
            this.createdByMembershipId = membership.getId();
        }

        this.id = UUID.randomUUID();
        this.status = ApplicationStatus.APPLIED;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (id == null) {
            id = UUID.randomUUID();
        }

        if (status == null) {
            status = ApplicationStatus.APPLIED;
        }

        if (appliedAt == null) {
            appliedAt = now;
        }

        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public void moveToStatus(ApplicationStatus newStatus) {
        Objects.requireNonNull(newStatus, "Application status is required");

        if (this.status == newStatus) {
            return;
        }

        if (isTerminalStatus(this.status)) {
            throw new IllegalStateException(
                    "A completed application cannot change its status"
            );
        }

        if (newStatus == ApplicationStatus.REJECTED
                || newStatus == ApplicationStatus.WITHDRAWN) {
            this.status = newStatus;
            return;
        }

        boolean validTransition = switch (this.status) {
            case APPLIED ->
                    newStatus == ApplicationStatus.SCREENING;
            case SCREENING ->
                    newStatus == ApplicationStatus.SHORTLISTED;
            case SHORTLISTED ->
                    newStatus == ApplicationStatus.INTERVIEW;
            case INTERVIEW ->
                    newStatus == ApplicationStatus.OFFERED;
            case OFFERED ->
                    newStatus == ApplicationStatus.HIRED;
            default -> false;
        };

        if (!validTransition) {
            throw new IllegalStateException(
                    "Invalid application status transition from "
                            + this.status + " to " + newStatus
            );
        }

        this.status = newStatus;
    }

    private boolean isTerminalStatus(ApplicationStatus value) {
        return value == ApplicationStatus.HIRED
                || value == ApplicationStatus.REJECTED
                || value == ApplicationStatus.WITHDRAWN;
    }

    public UUID getId() {
        return id;
    }

    public Tenant getTenant() {
        return tenant;
    }

    public UUID getCandidateId() {
        return candidateId;
    }

    public Candidate getCandidate() {
        return candidate;
    }

    public UUID getJobId() {
        return jobId;
    }

    public Job getJob() {
        return job;
    }

    public UUID getCreatedByMembershipId() {
        return createdByMembershipId;
    }

    public TenantMembership getCreatedByMembership() {
        return createdByMembership;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public Instant getAppliedAt() {
        return appliedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
