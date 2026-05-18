package ru.diplom.server.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.diplom.server.models.BoardEntity;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface BoardRepository extends JpaRepository<BoardEntity, UUID> {

    List<BoardEntity> findAllByMembersUserIdOrderByCreatedAtDesc(UUID userId);

    @Query("""
            SELECT b FROM BoardEntity b
            LEFT JOIN FETCH b.members m
            LEFT JOIN FETCH m.user
            WHERE b.id = :id
            """)
    Optional<BoardEntity> findWithMembersById(@Param("id") UUID id);

    @Query("""
            SELECT DISTINCT b FROM BoardEntity b
            LEFT JOIN FETCH b.columns c
            LEFT JOIN FETCH c.cards
            WHERE b.id = :id
            """)
    Optional<BoardEntity> findWithColumnsById(@Param("id") UUID id);
}
