package ru.diplom.server.services;

import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PresenceService {

    private final Map<UUID, Set<UUID>> boardPresence = new ConcurrentHashMap<>();

    public void userJoined(UUID boardId, UUID userId) {
        boardPresence.computeIfAbsent(boardId, k -> ConcurrentHashMap.newKeySet()).add(userId);
    }

    public void userLeft(UUID boardId, UUID userId) {
        Set<UUID> users = boardPresence.get(boardId);
        if (users != null) {
            users.remove(userId);
            if (users.isEmpty()) {
                boardPresence.remove(boardId);
            }
        }
    }

    public Set<UUID> getOnlineUsers(UUID boardId) {
        return Collections.unmodifiableSet(
                boardPresence.getOrDefault(boardId, Collections.emptySet()));
    }
}
