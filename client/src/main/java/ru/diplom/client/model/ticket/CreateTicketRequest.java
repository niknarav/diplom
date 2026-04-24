package ru.diplom.client.model.ticket;

public record CreateTicketRequest(
        TicketType type,
        String username,
        String contactInfo,
        String comment
) {}
