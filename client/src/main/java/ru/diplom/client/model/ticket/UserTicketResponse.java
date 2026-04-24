package ru.diplom.client.model.ticket;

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
