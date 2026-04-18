package ru.diplom.server.services;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.diplom.server.dto.activity.ActivityResponse;
import ru.diplom.server.mappers.ActivityMapper;
import ru.diplom.server.models.ActivityEntity;
import ru.diplom.server.models.enums.ActivityAction;
import ru.diplom.server.repositories.ActivityRepository;
import ru.diplom.server.repositories.BoardRepository;
import ru.diplom.server.repositories.UserRepository;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ActivityService {

    private final ActivityRepository activityRepository;
    private final BoardRepository boardRepository;
    private final UserRepository userRepository;
    private final ActivityMapper activityMapper;

    @Transactional
    public void logActivity(UUID boardId, UUID userId, ActivityAction action,
                            String targetType, UUID targetId, String details) {
        ActivityEntity activity = new ActivityEntity();
        activity.setBoard(boardRepository.getReferenceById(boardId));
        activity.setUser(userRepository.getReferenceById(userId));
        activity.setAction(action);
        activity.setTargetType(targetType);
        activity.setTargetId(targetId);
        activity.setDetails(details);
        activityRepository.save(activity);
    }

    public List<ActivityResponse> getBoardActivity(UUID boardId, UUID userId, int limit) {
        return activityRepository.findTop50ByBoardIdOrderByCreatedAtDesc(boardId)
                .stream()
                .limit(limit)
                .map(activityMapper::toResponse)
                .collect(Collectors.toList());
    }
}
