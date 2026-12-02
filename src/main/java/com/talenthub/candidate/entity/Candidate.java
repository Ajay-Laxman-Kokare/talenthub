
package com.talenthub.candidate.entity;

import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.recruiter.entity.Recruiter;
import com.talenthub.tenant.entity.Tenant;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "candidates")
public class Candidate {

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

    @Column(name = "assigned_recruiter_id")
    private UUID assignedRecruiterId;

    @Column(name = "created_by_membership_id", nullable = false)
    private UUID createdByMembershipId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
            name = "assigned_recruiter_id",
            referencedColumnName = "id",
            insertable = false,
            updatable = false
    )
    private Recruiter assignedRecruiter;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "created_by_membership_id",
            referencedColumnName = "id",
            insertable = false,
            updatable = false
    )
    private TenantMembership createdByMembership;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(length = 320)
    private String email;

    @Column(length = 30)
    private String phone;

    @Column(name = "current_title", length = 150)
    private String currentTitle;

    @Column(name = "current_company", length = 150)
    private String currentCompany;

    @Column(length = 150)
    private String location;

    @Column(name = "years_experience", precision = 4, scale = 1)
    private BigDecimal yearsExperience;

    @Column(columnDefinition = "TEXT")
    private String summary;

    @Column(length = 50)
    private String source;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CandidateStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Candidate() {
        // Required by JPA
    }

    public Candidate(
            Tenant tenant,
            TenantMembership createdByMembership,
            String firstName,
            String lastName
    ) {
        Objects.requireNonNull(tenant, "Tenant cannot be null");
        Objects.requireNonNull(
                createdByMembership,
                "Creator membership cannot be null"
        );

        validateSameTenant(tenant, createdByMembership.getTenant());


        this.tenant = tenant;
        this.createdByMembership = createdByMembership;
        if (createdByMembership.getId() == null) {
            throw new IllegalArgumentException(
                    "Creator membership must have an ID"
            );
        }
        this.createdByMembershipId = createdByMembership.getId();

        this.firstName = validateRequired(firstName, "First name", 100);
        this.lastName = validateRequired(lastName, "Last name", 100);

        this.status = CandidateStatus.ACTIVE;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (id == null) {
            id = UUID.randomUUID();
        }

        if (status == null) {
            status = CandidateStatus.ACTIVE;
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
        Objects.requireNonNull(value, fieldName + " cannot be null");

        String normalized = value.trim();

        if (normalized.isBlank() || normalized.length() > maxLength) {
            throw new IllegalArgumentException(
                    fieldName + " must contain 1 to " + maxLength + " characters"
            );
        }

        return normalized;
    }

    private static String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }

        String normalized = email.trim().toLowerCase(Locale.ROOT);

        if (normalized.length() > 320) {
            throw new IllegalArgumentException(
                    "Email cannot exceed 320 characters"
            );
        }

        return normalized;
    }

    private static void validateSameTenant(
            Tenant candidateTenant,
            Tenant relatedTenant
    ) {
        if (relatedTenant == null
                || !candidateTenant.getId().equals(relatedTenant.getId())) {
            throw new IllegalArgumentException(
                    "Related record must belong to the candidate's tenant"
            );
        }
    }

    public void updateProfile(
            String firstName,
            String lastName,
            String email,
            String phone,
            String currentTitle,
            String currentCompany,
            String location,
            String summary,
            String source
    ) {
        this.firstName = validateRequired(firstName, "First name", 100);
        this.lastName = validateRequired(lastName, "Last name", 100);
        this.email = normalizeEmail(email);
        this.phone = validateOptional(phone, 30);
        this.currentTitle = validateOptional(currentTitle, 150);
        this.currentCompany = validateOptional(currentCompany, 150);
        this.location = validateOptional(location, 150);
        this.summary = summary == null ? null : summary.trim();
        this.source = validateOptional(source, 50);
    }

    private static String validateOptional(String value, int maxLength) {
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

        this.assignedRecruiter = recruiter;
        this.assignedRecruiterId =
                recruiter != null ? recruiter.getId() : null;
    }

    public void archive() {
        this.status = CandidateStatus.ARCHIVED;
    }

    public void reactivate() {
        this.status = CandidateStatus.ACTIVE;
    }

    public void updateExperience(BigDecimal yearsExperience) {
        if (yearsExperience != null) {
            if (yearsExperience.compareTo(BigDecimal.ZERO) < 0
                    || yearsExperience.compareTo(new BigDecimal("60.0")) > 0
                    || yearsExperience.scale() > 1) {
                throw new IllegalArgumentException(
                        "Experience must be between 0 and 60 years "
                                + "with at most one decimal place"
                );
            }
        }

        this.yearsExperience = yearsExperience;
    }

    public UUID getId() {
        return id;
    }

    public Tenant getTenant() {
        return tenant;
    }

    public UUID getAssignedRecruiterId() {
        return assignedRecruiterId;
    }

    public Recruiter getAssignedRecruiter() {
        return assignedRecruiter;
    }

    public UUID getCreatedByMembershipId() {
        return createdByMembershipId;
    }

    public TenantMembership getCreatedByMembership() {
        return createdByMembership;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getCurrentTitle() {
        return currentTitle;
    }

    public String getCurrentCompany() {
        return currentCompany;
    }

    public String getLocation() {
        return location;
    }

    public BigDecimal getYearsExperience() {
        return yearsExperience;
    }

    public String getSummary() {
        return summary;
    }

    public String getSource() {
        return source;
    }

    public CandidateStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
