package ru.diplom.server.websocket.events;

import org.springframework.context.ApplicationEvent;

import java.util.Set;
import java.util.UUID;

public class PresenceUpdateEvent extends ApplicationEvent {
    private final UUID boardId;
    private final Set<UUID> onlineUsers;

    public PresenceUpdateEvent(Object source, UUID boardId, Set<UUID> onlineUsers) {
        super(source);
        this.boardId = boardId;
        this.onlineUsers = onlineUsers;
    }

    public UUID getBoardId() { return boardId; }
    public Set<UUID> getOnlineUsers() { return onlineUsers; }
}
