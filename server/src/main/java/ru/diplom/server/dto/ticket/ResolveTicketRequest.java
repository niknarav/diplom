package ru.diplom.server.dto.ticket;

import ru.diplom.server.models.enums.UserRole;

public record ResolveTicketRequest(
        String password,
        String email,
        String displayName,
        UserRole role
) {}
