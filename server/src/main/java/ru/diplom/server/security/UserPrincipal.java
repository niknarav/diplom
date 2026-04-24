package ru.diplom.server.security;

import ru.diplom.server.models.enums.UserRole;

import java.util.UUID;

public record UserPrincipal(UUID id, String username, UserRole role) {}
