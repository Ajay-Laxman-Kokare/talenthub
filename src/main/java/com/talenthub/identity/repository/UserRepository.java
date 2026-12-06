package com.talenthub.identity.repository;

import com.talenthub.identity.entity.User;
import com.talenthub.identity.entity.UserStatus;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {

    // Find a user by case-insensitive email.
    Optional<User> findByEmailIgnoreCase(String email);

    // Retrieve users by account status.
    Page<User> findAllByStatus(
            UserStatus status,
            Pageable pageable
    );

    // Check whether an email is already registered.
    boolean existsByEmailIgnoreCase(String email);

    // Check for duplicate email while excluding the current user.
    boolean existsByEmailIgnoreCaseAndIdNot(
            String email,
            UUID userId
    );
}
