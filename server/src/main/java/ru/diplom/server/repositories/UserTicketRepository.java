package ru.diplom.server.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.diplom.server.models.UserTicketEntity;
import ru.diplom.server.models.enums.TicketStatus;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface UserTicketRepository extends JpaRepository<UserTicketEntity, UUID> {
    List<UserTicketEntity> findByStatusOrderByCreatedAtDesc(TicketStatus status);
    List<UserTicketEntity> findByStatusInOrderByCreatedAtDesc(Collection<TicketStatus> statuses);
}
