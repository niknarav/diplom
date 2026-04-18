package ru.diplom.server.websocket;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;
import org.springframework.web.socket.messaging.SessionUnsubscribeEvent;
import ru.diplom.server.dto.websocket.BoardEvent;
import ru.diplom.server.security.UserPrincipal;
import ru.diplom.server.services.PresenceService;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketEventListener {

    private static final Pattern BOARD_TOPIC_PATTERN = Pattern.compile("/topic/boards/([\\w-]+)");

    private final PresenceService presenceService;
    private final BoardEventPublisher boardEventPublisher;

    private record SessionSubscription(UUID boardId, UUID userId) {}

    private final Map<String, SessionSubscription> subscriptionBySubId = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> subIdsBySession = new ConcurrentHashMap<>();

    @EventListener
    public void handleSubscribe(SessionSubscribeEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String destination = accessor.getDestination();
        if (destination == null) return;

        Matcher matcher = BOARD_TOPIC_PATTERN.matcher(destination);
        if (!matcher.matches()) return;

        UUID boardId;
        try {
            boardId = UUID.fromString(matcher.group(1));
        } catch (IllegalArgumentException e) {
            return;
        }
        UUID userId = extractUserId(accessor);
        if (userId == null) return;

        String sessionId = accessor.getSessionId();
        String subscriptionId = accessor.getSubscriptionId();
        if (sessionId != null && subscriptionId != null) {
            String key = sessionId + ":" + subscriptionId;
            subscriptionBySubId.put(key, new SessionSubscription(boardId, userId));
            subIdsBySession.computeIfAbsent(sessionId, k -> ConcurrentHashMap.newKeySet()).add(key);
        }

        presenceService.userJoined(boardId, userId);
        publishPresence(boardId, userId);
    }

    @EventListener
    public void handleUnsubscribe(SessionUnsubscribeEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        String subscriptionId = accessor.getSubscriptionId();
        if (sessionId == null || subscriptionId == null) return;

        String key = sessionId + ":" + subscriptionId;
        SessionSubscription sub = subscriptionBySubId.remove(key);
        Set<String> sessionSubs = subIdsBySession.get(sessionId);
        if (sessionSubs != null) sessionSubs.remove(key);
        if (sub != null) {
            presenceService.userLeft(sub.boardId(), sub.userId());
            publishPresence(sub.boardId(), sub.userId());
        }
    }

    @EventListener
    public void handleDisconnect(SessionDisconnectEvent event) {
        String sessionId = event.getSessionId();
        if (sessionId == null) return;

        Set<String> keys = subIdsBySession.remove(sessionId);
        if (keys == null) return;
        for (String key : keys) {
            SessionSubscription sub = subscriptionBySubId.remove(key);
            if (sub != null) {
                presenceService.userLeft(sub.boardId(), sub.userId());
                publishPresence(sub.boardId(), sub.userId());
            }
        }
    }

    private void publishPresence(UUID boardId, UUID userId) {
        boardEventPublisher.publishEvent(boardId,
                BoardEvent.of("PRESENCE_UPDATE", boardId, userId, presenceService.getOnlineUsers(boardId)));
    }

    private UUID extractUserId(StompHeaderAccessor accessor) {
        if (accessor.getUser() instanceof UsernamePasswordAuthenticationToken auth
                && auth.getPrincipal() instanceof UserPrincipal principal) {
            return principal.id();
        }
        return null;
    }
}
