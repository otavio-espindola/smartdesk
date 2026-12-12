package com.smartdesk.users;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class UserDtos {

    private UserDtos() {
    }

    public record UserResponse(
            UUID id,
            String name,
            String email,
            Role role,
            boolean active,
            Instant createdAt
    ) {
        public static UserResponse from(User user) {
            return new UserResponse(user.getId(), user.getName(), user.getEmail(),
                    user.getRole(), user.isActive(), user.getCreatedAt());
        }
    }

    public record CreateUserRequest(
            @NotBlank(message = "Informe o nome") @Size(max = 120) String name,
            @NotBlank(message = "Informe o e-mail") @Email(message = "E-mail inválido") String email,
            @NotBlank(message = "Informe a senha") @Size(min = 8, message = "A senha deve ter ao menos 8 caracteres") String password,
            @NotNull(message = "Informe o perfil") Role role
    ) {
    }

    public record UserUpdateResponse(UserResponse user, int releasedTickets) {
    }

    public record UpdateUserRequest(
            @Size(max = 120) String name,
            Role role,
            Boolean active
    ) {
    }
}
