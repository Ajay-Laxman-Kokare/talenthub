
package com.talenthub.identity.controller;

import com.talenthub.identity.dto.UserCreateRequest;
import com.talenthub.identity.dto.UserResponse;
import com.talenthub.identity.dto.UserUpdateRequest;
import com.talenthub.identity.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/me")
    public UserResponse getCurrentUser() {
        return UserResponse.from(userService.getCurrentUser());
    }

    @PatchMapping("/me")
    public UserResponse updateCurrentUser(
            @Valid @RequestBody UserUpdateRequest request
    ) {
        return UserResponse.from(
                userService.updateCurrentUser(
                        request.firstName(), request.lastName()
                )
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(
            @Valid @RequestBody UserCreateRequest request
    ) {
        return UserResponse.from(userService.createUser(request));
    }
}
