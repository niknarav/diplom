package ru.diplom.client.model.ticket;

import ru.diplom.client.model.UserRole;

public record ResolveTicketRequest(
        String password,
        String email,
        String displayName,
        UserRole role
) {}
