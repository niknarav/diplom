package ru.diplom.server.websocket.events;

import org.springframework.context.ApplicationEvent;
import ru.diplom.server.dto.card.CardResponse;

import java.util.UUID;

public class CardCreatedEvent extends ApplicationEvent {
    private final UUID boardId;
    private final UUID userId;
    private final CardResponse card;

    public CardCreatedEvent(Object source, UUID boardId, UUID userId, CardResponse card) {
        super(source);
        this.boardId = boardId;
        this.userId = userId;
        this.card = card;
    }

    public UUID getBoardId() { return boardId; }
    public UUID getUserId() { return userId; }
    public CardResponse getCard() { return card; }
}
