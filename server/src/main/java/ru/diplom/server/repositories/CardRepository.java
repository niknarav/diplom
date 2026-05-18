package ru.diplom.server.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import ru.diplom.server.models.CardEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CardRepository extends JpaRepository<CardEntity, UUID> {

    List<CardEntity> findAllByColumnIdOrderByPositionAsc(UUID columnId);

    @Query("SELECT MAX(c.position) FROM CardEntity c WHERE c.column.id = :columnId")
    Optional<Double> findMaxPositionByColumnId(UUID columnId);

    @Query("SELECT c FROM CardEntity c " +
            "JOIN FETCH c.column col " +
            "JOIN FETCH col.board b " +
            "LEFT JOIN FETCH c.assignee " +
            "LEFT JOIN FETCH c.createdBy " +
            "WHERE c.assignee.id = :userId " +
            "ORDER BY b.name ASC, col.position ASC, c.position ASC")
    List<CardEntity> findByAssigneeIdWithDetails(UUID userId);

    @Query("SELECT c FROM CardEntity c " +
            "JOIN FETCH c.column col " +
            "JOIN FETCH col.board b " +
            "LEFT JOIN FETCH c.assignee " +
            "LEFT JOIN FETCH c.createdBy " +
            "WHERE c.tester.id = :userId " +
            "ORDER BY b.name ASC, col.position ASC, c.position ASC")
    List<CardEntity> findByTesterIdWithDetails(UUID userId);

    @Query("SELECT c FROM CardEntity c JOIN FETCH c.column col WHERE c.sprint.id = :sprintId ORDER BY col.position ASC, c.position ASC")
    List<CardEntity> findBySprintId(UUID sprintId);

    @Query("SELECT c FROM CardEntity c JOIN FETCH c.column col WHERE col.board.id = :boardId AND c.sprint IS NULL ORDER BY col.position ASC, c.position ASC")
    List<CardEntity> findBacklogByBoardId(UUID boardId);

    @Query("SELECT c FROM CardEntity c JOIN FETCH c.column col WHERE col.board.id = :boardId AND (c.sprint IS NULL OR c.sprint.status = ru.diplom.server.models.enums.SprintStatus.ACTIVE) ORDER BY col.position ASC, c.position ASC")
    List<CardEntity> findBoardViewByBoardId(UUID boardId);
}
