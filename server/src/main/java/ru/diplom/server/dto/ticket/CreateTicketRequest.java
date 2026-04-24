package ru.diplom.server.dto.ticket;

import ru.diplom.server.models.enums.TicketType;

public record CreateTicketRequest(
        TicketType type,
        String username,
        String contactInfo,
        String comment
) {}
