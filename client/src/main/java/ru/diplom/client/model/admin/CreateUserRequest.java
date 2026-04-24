package ru.diplom.client.model.admin;

import ru.diplom.client.model.UserRole;

public record CreateUserRequest(
        String username,
        String email,
        String password,
        String displayName,
        UserRole role
) {}
