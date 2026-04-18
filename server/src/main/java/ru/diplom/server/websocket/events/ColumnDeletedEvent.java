package ru.diplom.server.websocket.events;

import org.springframework.context.ApplicationEvent;

import java.util.UUID;

public class ColumnDeletedEvent extends ApplicationEvent {
    private final UUID boardId;
    private final UUID userId;
    private final UUID columnId;

    public ColumnDeletedEvent(Object source, UUID boardId, UUID userId, UUID columnId) {
        super(source);
        this.boardId = boardId;
        this.userId = userId;
        this.columnId = columnId;
    }

    public UUID getBoardId() { return boardId; }
    public UUID getUserId() { return userId; }
    public UUID getColumnId() { return columnId; }
}
