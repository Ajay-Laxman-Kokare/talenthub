
package com.talenthub.job.entity;

import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.recruiter.entity.Recruiter;
import com.talenthub.tenant.entity.Tenant;

import jakarta.persistence.*;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "jobs")
public class Job {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "tenant_id",
            nullable = false,
            updatable = false
    )
    private Tenant tenant;

    @Column(name = "recruiter_id")
    private UUID recruiterId;

    @Column(name = "created_by_membership_id", nullable = false)
    private UUID createdByMembershipId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "recruiter_id",
            referencedColumnName = "id",
            insertable = false,
            updatable = false
    )
    private Recruiter recruiter;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "created_by_membership_id",
            referencedColumnName = "id",
            insertable = false,
            updatable = false
    )
    private TenantMembership createdByMembership;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "employment_type", nullable = false, length = 30)
    private String employmentType;

    @Column(name = "workplace_type", nullable = false, length = 20)
    private String workplaceType;

    @Column(name = "location", length = 150)
    private String location;

    @Column(name = "salary_min", precision = 14, scale = 2)
    private BigDecimal salaryMin;

    @Column(name = "salary_max", precision = 14, scale = 2)
    private BigDecimal salaryMax;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "salary_currency", length = 3)
    private String salaryCurrency;

    @Column(name = "openings", nullable = false)
    private Integer openings;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private JobStatus status;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "closing_date")
    private LocalDate closingDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Job() {
        // Required by JPA
    }

    public Job(
            Tenant tenant,
            TenantMembership createdByMembership,
            String title,
            EmploymentType employmentType,
            WorkplaceType workplaceType,
            Integer openings
    ) {
        this.tenant = Objects.requireNonNull(
                tenant, "Tenant cannot be null"
        );

        this.createdByMembership = Objects.requireNonNull(
                createdByMembership,
                "Creator membership cannot be null"
        );

        validateSameTenant(tenant, createdByMembership.getTenant());

        if (createdByMembership.getId() == null) {
            throw new IllegalArgumentException(
                    "Creator membership must have an ID"
            );
        }

        this.createdByMembershipId = createdByMembership.getId();
        this.title = validateRequired(title, "Job title", 200);

        this.employmentType = Objects.requireNonNull(
                employmentType, "Employment type cannot be null"
        ).name();

        this.workplaceType = Objects.requireNonNull(
                workplaceType, "Workplace type cannot be null"
        ).name();

        this.openings = validateOpenings(openings);
        this.status = JobStatus.DRAFT;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (id == null) {
            id = UUID.randomUUID();
        }

        if (status == null) {
            status = JobStatus.DRAFT;
        }

        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    private static String validateRequired(
            String value,
            String fieldName,
            int maxLength
    ) {
        Objects.requireNonNull(
                value, fieldName + " cannot be null"
        );

        String normalized = value.trim();

        if (normalized.isBlank() || normalized.length() > maxLength) {
            throw new IllegalArgumentException(
                    fieldName + " must contain 1 to "
                            + maxLength + " characters"
            );
        }

        return normalized;
    }

    private static void validateSameTenant(
            Tenant tenant,
            Tenant relatedTenant
    ) {
        if (relatedTenant == null
                || !tenant.getId().equals(relatedTenant.getId())) {
            throw new IllegalArgumentException(
                    "Related record must belong to the job's tenant"
            );
        }
    }

    private static Integer validateOpenings(Integer openings) {
        if (openings == null || openings <= 0) {
            throw new IllegalArgumentException(
                    "Job openings must be greater than zero"
            );
        }

        return openings;
    }

    public void updateTitle(String title) {
        this.title = validateRequired(title, "Job title", 200);
    }

    public void updateDescription(String description) {
        this.description = description == null
                ? null : description.trim();
    }

    public void updateLocation(String location) {
        this.location = validateOptional(location, 150);
    }

    public void updateSalary(
            BigDecimal salaryMin,
            BigDecimal salaryMax,
            String salaryCurrency
    ) {
        if (salaryMin != null && salaryMin.signum() < 0) {
            throw new IllegalArgumentException(
                    "Minimum salary cannot be negative"
            );
        }

        if (salaryMax != null && salaryMax.signum() < 0) {
            throw new IllegalArgumentException(
                    "Maximum salary cannot be negative"
            );
        }

        if (salaryMin != null && salaryMax != null
                && salaryMin.compareTo(salaryMax) > 0) {
            throw new IllegalArgumentException(
                    "Minimum salary cannot exceed maximum salary"
            );
        }

        if ((salaryMin != null || salaryMax != null)
                && (salaryCurrency == null
                || !salaryCurrency.trim().matches("[A-Za-z]{3}"))) {
            throw new IllegalArgumentException(
                    "A valid three-letter salary currency is required"
            );
        }

        this.salaryMin = salaryMin;
        this.salaryMax = salaryMax;
        this.salaryCurrency = salaryCurrency == null
                ? null
                : salaryCurrency.trim().toUpperCase(Locale.ROOT);
    }

    private static String validateOptional(
            String value,
            int maxLength
    ) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String normalized = value.trim();

        if (normalized.length() > maxLength) {
            throw new IllegalArgumentException(
                    "Value cannot exceed " + maxLength + " characters"
            );
        }

        return normalized;
    }

    public void assignRecruiter(Recruiter recruiter) {
        if (recruiter != null) {
            validateSameTenant(tenant, recruiter.getTenant());

            if (recruiter.getId() == null) {
                throw new IllegalArgumentException(
                        "Recruiter must have an ID"
                );
            }
        }

        this.recruiter = recruiter;
        this.recruiterId = recruiter == null ? null : recruiter.getId();
    }

    public void publish() {
        if (status != JobStatus.DRAFT
                && status != JobStatus.ON_HOLD) {
            throw new IllegalStateException(
                    "Only draft or on-hold jobs can be published"
            );
        }

        if (closingDate != null
                && closingDate.isBefore(LocalDate.now())) {
            throw new IllegalStateException(
                    "Cannot publish a job with a past closing date"
            );
        }

        this.status = JobStatus.OPEN;

        if (publishedAt == null) {
            publishedAt = Instant.now();
        }
    }

    public void putOnHold() {
        ensureNotClosed();
        this.status = JobStatus.ON_HOLD;
    }

    public void close() {
        ensureNotClosed();
        this.status = JobStatus.CLOSED;
    }

    public void cancel() {
        ensureNotClosed();
        this.status = JobStatus.CANCELLED;
    }

    private void ensureNotClosed() {
        if (status == JobStatus.CLOSED
                || status == JobStatus.CANCELLED) {
            throw new IllegalStateException(
                    "Closed or cancelled jobs cannot be modified "
                            + "through this operation"
            );
        }
    }

    public UUID getId() {
        return id;
    }

    public Tenant getTenant() {
        return tenant;
    }

    public UUID getRecruiterId() {
        return recruiterId;
    }

    public Recruiter getRecruiter() {
        return recruiter;
    }

    public UUID getCreatedByMembershipId() {
        return createdByMembershipId;
    }

    public TenantMembership getCreatedByMembership() {
        return createdByMembership;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getEmploymentType() {
        return employmentType;
    }

    public String getWorkplaceType() {
        return workplaceType;
    }

    public String getLocation() {
        return location;
    }

    public BigDecimal getSalaryMin() {
        return salaryMin;
    }

    public BigDecimal getSalaryMax() {
        return salaryMax;
    }

    public String getSalaryCurrency() {
        return salaryCurrency;
    }

    public Integer getOpenings() {
        return openings;
    }

    public JobStatus getStatus() {
        return status;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public LocalDate getClosingDate() {
        return closingDate;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateEmploymentType(EmploymentType employmentType) {
        this.employmentType = Objects.requireNonNull(
                employmentType,
                "Employment type cannot be null"
        ).name();
    }

    public void updateWorkplaceType(WorkplaceType workplaceType) {
        this.workplaceType = Objects.requireNonNull(
                workplaceType,
                "Workplace type cannot be null"
        ).name();
    }

    public void updateOpenings(Integer openings) {
        this.openings = validateOpenings(openings);
    }

    public void updateClosingDate(LocalDate closingDate) {
        this.closingDate = closingDate;
    }
}
