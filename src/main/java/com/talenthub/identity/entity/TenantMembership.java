
package com.talenthub.identity.entity;

import com.talenthub.tenant.entity.Tenant;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "tenant_memberships")
public class TenantMembership {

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

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            updatable = false
    )
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MembershipStatus status;

    @Column(name = "invited_at")
    private Instant invitedAt;

    @Column(name = "joined_at")
    private Instant joinedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(
            mappedBy = "membership",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<MembershipRole> membershipRoles = new ArrayList<>();

    protected TenantMembership() {
    }

    public TenantMembership(Tenant tenant, User user) {
        this.tenant = Objects.requireNonNull(tenant, "Tenant is required");
        this.user = Objects.requireNonNull(user, "User is required");
        this.status = MembershipStatus.INVITED;
        this.invitedAt = Instant.now();
    }
    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (id == null) {
            id = UUID.randomUUID();
        }

        if (status == null) {
            status = MembershipStatus.INVITED;
        }

        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public void activate() {
        if (status == MembershipStatus.REVOKED) {
            throw new IllegalStateException(
                    "A revoked membership cannot be activated"
            );
        }

        this.status = MembershipStatus.ACTIVE;

        if (this.joinedAt == null) {
            this.joinedAt = Instant.now();
        }
    }

    public void suspend() {
        if (status == MembershipStatus.REVOKED) {
            throw new IllegalStateException(
                    "A revoked membership cannot be suspended"
            );
        }

        this.status = MembershipStatus.SUSPENDED;
    }

    public void revoke() {
        this.status = MembershipStatus.REVOKED;
    }

    public void assignRole(Role role) {
        Objects.requireNonNull(role, "Role is required");

        boolean alreadyAssigned = membershipRoles.stream()
                .anyMatch(mr -> mr.getRole().getId().equals(role.getId()));

        if (alreadyAssigned) {
            return;
        }

        membershipRoles.add(new MembershipRole(this, role));
    }

    public void removeRole(UUID roleId) {
        membershipRoles.removeIf(
                mr -> mr.getRole().getId().equals(roleId)
        );
    }

    public UUID getId() {
        return id;
    }

    public Tenant getTenant() {
        return tenant;
    }

    public User getUser() {
        return user;
    }

    public MembershipStatus getStatus() {
        return status;
    }

    public Instant getInvitedAt() {
        return invitedAt;
    }

    public Instant getJoinedAt() {
        return joinedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public List<MembershipRole> getMembershipRoles() {
        return Collections.unmodifiableList(membershipRoles);
    }
}
