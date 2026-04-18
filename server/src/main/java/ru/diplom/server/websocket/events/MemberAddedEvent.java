package ru.diplom.server.websocket.events;

import org.springframework.context.ApplicationEvent;
import ru.diplom.server.dto.board.BoardMemberResponse;

import java.util.UUID;

public class MemberAddedEvent extends ApplicationEvent {
    private final UUID boardId;
    private final UUID userId;
    private final BoardMemberResponse member;

    public MemberAddedEvent(Object source, UUID boardId, UUID userId, BoardMemberResponse member) {
        super(source);
        this.boardId = boardId;
        this.userId = userId;
        this.member = member;
    }

    public UUID getBoardId() { return boardId; }
    public UUID getUserId() { return userId; }
    public BoardMemberResponse getMember() { return member; }
}
