package ru.diplom.server.websocket.events;

import org.springframework.context.ApplicationEvent;

import java.util.UUID;

public class CardDeletedEvent extends ApplicationEvent {
    private final UUID boardId;
    private final UUID userId;
    private final UUID cardId;

    public CardDeletedEvent(Object source, UUID boardId, UUID userId, UUID cardId) {
        super(source);
        this.boardId = boardId;
        this.userId = userId;
        this.cardId = cardId;
    }

    public UUID getBoardId() { return boardId; }
    public UUID getUserId() { return userId; }
    public UUID getCardId() { return cardId; }
}
