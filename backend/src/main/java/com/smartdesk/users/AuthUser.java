package com.smartdesk.users;

import java.util.UUID;

public record AuthUser(UUID id, String name, String email, Role role) {

    public boolean isStaff() {
        return role == Role.ADMIN || role == Role.ATENDENTE;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public boolean isCustomer() {
        return role == Role.CLIENTE;
    }

    public static AuthUser from(User user) {
        return new AuthUser(user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}
