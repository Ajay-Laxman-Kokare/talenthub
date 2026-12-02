
package com.talenthub.tenant.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "tenants")
public class Tenant {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();
    @Column(name = "name", nullable = false, length = 150)
    private String name;

    @Column(name = "slug", nullable = false, length = 100)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private TenantStatus status;

    @Column(name = "deleted_at")
    private Instant deletedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Tenant() {
        // Required by JPA
    }

    public Tenant(String name, String slug) {
        this.name = validateName(name);
        this.slug = normalizeSlug(slug);
        this.status = TenantStatus.ACTIVE;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (id == null) {
            id = UUID.randomUUID();
        }

        if (status == null) {
            status = TenantStatus.ACTIVE;
        }

        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    private static String validateName(String name) {
        Objects.requireNonNull(name, "Tenant name cannot be null");

        String normalized = name.trim();

        if (normalized.isBlank() || normalized.length() > 150) {
            throw new IllegalArgumentException(
                    "Tenant name must contain 1 to 150 characters"
            );
        }

        return normalized;
    }

    private static String normalizeSlug(String slug) {
        Objects.requireNonNull(slug, "Tenant slug cannot be null");

        String normalized = slug.trim().toLowerCase(Locale.ROOT);

        if (!normalized.matches("[a-z0-9]+(?:-[a-z0-9]+)*")
                || normalized.length() > 100) {
            throw new IllegalArgumentException(
                    "Tenant slug must contain lowercase letters, numbers and single hyphens"
            );
        }

        return normalized;
    }

    public void updateProfile(String name, String slug) {
        ensureNotDeactivated();

        this.name = validateName(name);
        this.slug = normalizeSlug(slug);
    }

    public void deactivate() {
        if (this.status == TenantStatus.DEACTIVATED) {
            return;
        }

        this.status = TenantStatus.DEACTIVATED;
        this.deletedAt = Instant.now();
    }

    public void suspend() {
        ensureNotDeactivated();
        this.status = TenantStatus.SUSPENDED;
    }

    public void activate() {
        ensureNotDeactivated();
        this.status = TenantStatus.ACTIVE;
    }

    private void ensureNotDeactivated() {
        if (this.status == TenantStatus.DEACTIVATED) {
            throw new IllegalStateException(
                    "A deactivated tenant cannot be modified or reactivated"
            );
        }
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getSlug() {
        return slug;
    }

    public TenantStatus getStatus() {
        return status;
    }

    public Instant getDeletedAt() {
        return deletedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
