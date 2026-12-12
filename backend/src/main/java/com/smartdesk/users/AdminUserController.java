package com.smartdesk.users;

import com.smartdesk.common.api.PageResponse;
import com.smartdesk.users.UserDtos.CreateUserRequest;
import com.smartdesk.users.UserDtos.UpdateUserRequest;
import com.smartdesk.users.UserDtos.UserResponse;
import com.smartdesk.users.UserDtos.UserUpdateResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public PageResponse<UserResponse> list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Role role,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return userService.list(search, role, active, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse create(@AuthenticationPrincipal AuthUser me,
                               @Valid @RequestBody CreateUserRequest request) {
        return userService.create(me, request);
    }

    @PatchMapping("/{id}")
    public UserUpdateResponse update(@AuthenticationPrincipal AuthUser me, @PathVariable UUID id,
                                     @Valid @RequestBody UpdateUserRequest request) {
        return userService.update(me, id, request);
    }
}
