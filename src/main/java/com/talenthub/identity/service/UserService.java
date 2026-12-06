
package com.talenthub.identity.service;

import com.talenthub.common.exception.DuplicateResourceException;
import com.talenthub.common.security.AuthorizationService;
import com.talenthub.common.exception.ResourceNotFoundException;
import com.talenthub.identity.dto.UserCreateRequest;
import com.talenthub.identity.entity.User;
import com.talenthub.identity.repository.UserRepository;
import com.talenthub.tenant.context.TenantContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthorizationService authorizationService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthorizationService authorizationService
    ) {
        this.userRepository = Objects.requireNonNull(userRepository);
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder);
        this.authorizationService = Objects.requireNonNull(authorizationService);
    }

    public User getCurrentUser() {
        UUID userId = TenantContext.requireUserId();

        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found"
                ));
    }

    @Transactional
    public User updateCurrentUser(String firstName, String lastName) {
        User user = getCurrentUser();
        user.changeName(firstName, lastName);
        return userRepository.save(user);
    }

    @Transactional
    public User createUser(UserCreateRequest request) {
        Objects.requireNonNull(request, "User request is required");
        authorizationService.requireTenantAdmin();

        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException(
                    "A user with this email address already exists"
            );
        }

        User user = new User(
                email,
                request.firstName().trim(),
                request.lastName().trim()
        );

        user.setPasswordHash(passwordEncoder.encode(request.password()));

        return userRepository.save(user);
    }

}
