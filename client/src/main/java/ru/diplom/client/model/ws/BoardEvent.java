package ru.diplom.client.model.ws;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.util.UUID;

/**
 * Событие с {@code /topic/boards/{boardId}}. Поле {@code payload}
 * в MVP не используется — любое событие триггерит перезагрузку доски.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BoardEvent(
        String type,
        UUID boardId,
        UUID userId,
        Instant timestamp
) {}
