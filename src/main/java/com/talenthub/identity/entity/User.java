
package com.talenthub.identity.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id = UUID.randomUUID();

    @Column(name = "email", nullable = false, length = 320)
    private String email;

    @Column(name = "password_hash", length = 255)
    private String passwordHash;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private UserStatus status;

    @Column(name = "email_verified_at")
    private Instant emailVerifiedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected User() {
        // Required by JPA
    }

    public User(String email, String firstName, String lastName) {
        this.email = normalizeEmail(email);
        this.firstName = validateName(firstName, "First name");
        this.lastName = validateName(lastName, "Last name");
        this.status = UserStatus.ACTIVE;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();

        if (id == null) {
            id = UUID.randomUUID();
        }

        if (status == null) {
            status = UserStatus.ACTIVE;
        }

        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    private static String normalizeEmail(String email) {
        Objects.requireNonNull(email, "Email cannot be null");

        String normalized = email.trim().toLowerCase(Locale.ROOT);

        if (normalized.isBlank() || normalized.length() > 320) {
            throw new IllegalArgumentException("Email must contain 1 to 320 characters");
        }

        return normalized;
    }

    private static String validateName(String value, String fieldName) {
        Objects.requireNonNull(value, fieldName + " cannot be null");

        String normalized = value.trim();

        if (normalized.isBlank() || normalized.length() > 100) {
            throw new IllegalArgumentException(
                    fieldName + " must contain 1 to 100 characters"
            );
        }

        return normalized;
    }

    public void changeName(String firstName, String lastName) {
        this.firstName = validateName(firstName, "First name");
        this.lastName = validateName(lastName, "Last name");
    }

    public void setPasswordHash(String passwordHash) {
        Objects.requireNonNull(passwordHash, "Password hash cannot be null");

        if (passwordHash.isBlank() || passwordHash.length() > 255) {
            throw new IllegalArgumentException("Invalid password hash");
        }

        this.passwordHash = passwordHash;
    }

    public void disable() {
        this.status = UserStatus.DISABLED;
    }

    public void lock() {
        this.status = UserStatus.LOCKED;
    }

    public void activate() {
        this.status = UserStatus.ACTIVE;
    }

    public void markEmailVerified() {
        this.emailVerifiedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public UserStatus getStatus() {
        return status;
    }

    public Instant getEmailVerifiedAt() {
        return emailVerifiedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
