package ru.diplom.server.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.diplom.server.models.LabelEntity;

import java.util.List;
import java.util.UUID;

@Repository
public interface LabelRepository extends JpaRepository<LabelEntity, UUID> {

    List<LabelEntity> findAllByBoardId(UUID boardId);

    boolean existsByBoardIdAndName(UUID boardId, String name);
}
