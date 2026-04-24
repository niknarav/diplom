package ru.diplom.client.model.card;

import java.util.UUID;

public record MoveCardRequest(UUID targetColumnId, double targetPosition) {}
