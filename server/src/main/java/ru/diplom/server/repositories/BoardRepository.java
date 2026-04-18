package ru.diplom.server.repositories;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.diplom.server.models.BoardEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BoardRepository extends JpaRepository<BoardEntity, UUID> {

    List<BoardEntity> findAllByMembersUserIdOrderByCreatedAtDesc(UUID userId);

    @EntityGraph(attributePaths = {"members", "members.user", "columns", "columns.cards"})
    Optional<BoardEntity> findWithDetailsById(UUID id);
}
