
package com.talenthub.recruiter.entity;

import com.talenthub.identity.entity.TenantMembership;
import com.talenthub.tenant.entity.Tenant;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "recruiters")
public class Recruiter {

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

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "membership_id",
            nullable = false,
            updatable = false,
            unique = true
    )
    private TenantMembership membership;

    @Column(name = "job_title", length = 120)
    private String jobTitle;

    @Column(length = 30)
    private String phone;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Recruiter() {
    }


    public Recruiter(
            Tenant tenant,
            TenantMembership membership,
            String jobTitle,
            String phone
    ) {
        this.tenant = Objects.requireNonNull(tenant, "Tenant is required");

        this.membership = Objects.requireNonNull(
                membership, "Membership is required"
        );

        if (membership.getTenant() == null
                || !tenant.getId().equals(membership.getTenant().getId())) {
            throw new IllegalArgumentException(
                    "Recruiter and membership must belong to the same tenant"
            );
        }

        this.jobTitle = jobTitle;
        this.phone = phone;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (id == null) {
            id = UUID.randomUUID();
        }

        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public void updateProfile(String jobTitle, String phone) {
        this.jobTitle = jobTitle;
        this.phone = phone;
    }

    public UUID getId() {
        return id;
    }

    public Tenant getTenant() {
        return tenant;
    }

    public TenantMembership getMembership() {
        return membership;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public String getPhone() {
        return phone;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
