package ru.diplom.server.websocket.events;

import org.springframework.context.ApplicationEvent;
import ru.diplom.server.dto.column.ColumnResponse;

import java.util.UUID;

public class ColumnCreatedEvent extends ApplicationEvent {
    private final UUID boardId;
    private final UUID userId;
    private final ColumnResponse column;

    public ColumnCreatedEvent(Object source, UUID boardId, UUID userId, ColumnResponse column) {
        super(source);
        this.boardId = boardId;
        this.userId = userId;
        this.column = column;
    }

    public UUID getBoardId() { return boardId; }
    public UUID getUserId() { return userId; }
    public ColumnResponse getColumn() { return column; }
}
