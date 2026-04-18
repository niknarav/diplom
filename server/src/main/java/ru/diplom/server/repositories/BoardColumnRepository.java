package ru.diplom.server.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import ru.diplom.server.models.BoardColumnEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BoardColumnRepository extends JpaRepository<BoardColumnEntity, UUID> {

    List<BoardColumnEntity> findAllByBoardIdOrderByPositionAsc(UUID boardId);

    @Query("SELECT MAX(c.position) FROM BoardColumnEntity c WHERE c.board.id = :boardId")
    Optional<Double> findMaxPositionByBoardId(UUID boardId);
}
