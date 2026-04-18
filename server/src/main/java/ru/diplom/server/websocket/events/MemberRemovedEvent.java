package ru.diplom.server.websocket.events;

import org.springframework.context.ApplicationEvent;

import java.util.UUID;

public class MemberRemovedEvent extends ApplicationEvent {
    private final UUID boardId;
    private final UUID userId;
    private final UUID removedUserId;

    public MemberRemovedEvent(Object source, UUID boardId, UUID userId, UUID removedUserId) {
        super(source);
        this.boardId = boardId;
        this.userId = userId;
        this.removedUserId = removedUserId;
    }

    public UUID getBoardId() { return boardId; }
    public UUID getUserId() { return userId; }
    public UUID getRemovedUserId() { return removedUserId; }
}
