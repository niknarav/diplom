package ru.diplom.server.websocket;

import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import ru.diplom.server.dto.websocket.BoardEvent;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class BoardEventPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public void publishEvent(UUID boardId, BoardEvent event) {
        messagingTemplate.convertAndSend("/topic/boards/" + boardId, event);
    }
}
