package ru.diplom.server.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.diplom.server.models.SprintEntity;
import ru.diplom.server.models.enums.SprintStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SprintRepository extends JpaRepository<SprintEntity, UUID> {

    List<SprintEntity> findByBoardIdOrderByCreatedAtDesc(UUID boardId);

    Optional<SprintEntity> findByBoardIdAndStatus(UUID boardId, SprintStatus status);

    boolean existsByBoardIdAndStatus(UUID boardId, SprintStatus status);

    long countByBoardId(UUID boardId);
}
