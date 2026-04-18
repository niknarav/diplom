package ru.diplom.server.dto.card;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record MoveCardRequest(
        @NotNull UUID targetColumnId,
        double targetPosition
) {}
