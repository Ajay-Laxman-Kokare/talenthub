
package com.talenthub.identity.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "membership_roles")
public class MembershipRole {

    @EmbeddedId
    private MembershipRoleId id;

    @MapsId("membershipId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "membership_id", nullable = false)
    private TenantMembership membership;

    @MapsId("roleId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt;

    protected MembershipRole() {
    }

    public MembershipRole(TenantMembership membership, Role role) {
        this.membership = Objects.requireNonNull(
                membership, "Membership cannot be null"
        );

        this.role = Objects.requireNonNull(
                role, "Role cannot be null"
        );

        this.id = new MembershipRoleId(null, role.getId());
    }

    @PrePersist
    protected void onCreate() {
        if (assignedAt == null) {
            assignedAt = Instant.now();
        }
    }

    public MembershipRoleId getId() {
        return id;
    }

    public TenantMembership getMembership() {
        return membership;
    }

    public Role getRole() {
        return role;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }
}
