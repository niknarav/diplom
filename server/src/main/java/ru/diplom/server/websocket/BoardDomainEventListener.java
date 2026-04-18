package ru.diplom.server.websocket;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.diplom.server.dto.websocket.BoardEvent;
import ru.diplom.server.websocket.events.*;

@Component
@RequiredArgsConstructor
public class BoardDomainEventListener {

    private final BoardEventPublisher publisher;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCardCreated(CardCreatedEvent event) {
        publisher.publishEvent(event.getBoardId(),
                BoardEvent.of("CARD_CREATED", event.getBoardId(), event.getUserId(), event.getCard()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCardMoved(CardMovedEvent event) {
        publisher.publishEvent(event.getBoardId(),
                BoardEvent.of("CARD_MOVED", event.getBoardId(), event.getUserId(), event.getCard()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCardUpdated(CardUpdatedEvent event) {
        publisher.publishEvent(event.getBoardId(),
                BoardEvent.of("CARD_UPDATED", event.getBoardId(), event.getUserId(), event.getCard()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCardDeleted(CardDeletedEvent event) {
        publisher.publishEvent(event.getBoardId(),
                BoardEvent.of("CARD_DELETED", event.getBoardId(), event.getUserId(), event.getCardId()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onColumnCreated(ColumnCreatedEvent event) {
        publisher.publishEvent(event.getBoardId(),
                BoardEvent.of("COLUMN_CREATED", event.getBoardId(), event.getUserId(), event.getColumn()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onColumnDeleted(ColumnDeletedEvent event) {
        publisher.publishEvent(event.getBoardId(),
                BoardEvent.of("COLUMN_DELETED", event.getBoardId(), event.getUserId(), event.getColumnId()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMemberAdded(MemberAddedEvent event) {
        publisher.publishEvent(event.getBoardId(),
                BoardEvent.of("MEMBER_ADDED", event.getBoardId(), event.getUserId(), event.getMember()));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMemberRemoved(MemberRemovedEvent event) {
        publisher.publishEvent(event.getBoardId(),
                BoardEvent.of("MEMBER_REMOVED", event.getBoardId(), event.getUserId(), event.getRemovedUserId()));
    }
}
