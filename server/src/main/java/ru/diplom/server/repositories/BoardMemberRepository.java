package ru.diplom.server.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.diplom.server.models.BoardMemberEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BoardMemberRepository extends JpaRepository<BoardMemberEntity, UUID> {

    List<BoardMemberEntity> findAllByBoardId(UUID boardId);

    Optional<BoardMemberEntity> findByBoardIdAndUserId(UUID boardId, UUID userId);

    boolean existsByBoardIdAndUserId(UUID boardId, UUID userId);

    void deleteByBoardIdAndUserId(UUID boardId, UUID userId);
}
