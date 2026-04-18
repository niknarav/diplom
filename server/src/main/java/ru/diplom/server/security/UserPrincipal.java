package ru.diplom.server.security;

import java.util.UUID;

public record UserPrincipal(UUID id, String username) {}
