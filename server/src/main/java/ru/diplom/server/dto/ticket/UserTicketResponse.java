package ru.diplom.server.dto.ticket;

import ru.diplom.server.models.enums.TicketStatus;
import ru.diplom.server.models.enums.TicketType;

import java.time.Instant;
import java.util.UUID;

public record UserTicketResponse(
        UUID id,
        TicketType type,
        String username,
        String contactInfo,
        String comment,
        TicketStatus status,
        Instant createdAt
) {}
