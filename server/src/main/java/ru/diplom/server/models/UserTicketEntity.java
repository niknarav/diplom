package ru.diplom.server.models;

import jakarta.persistence.*;
import lombok.*;
import ru.diplom.server.models.enums.TicketStatus;
import ru.diplom.server.models.enums.TicketType;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "user_tickets")
@NoArgsConstructor
@AllArgsConstructor
public class UserTicketEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketType type;

    /** Логин пользователя (кто подаёт заявку). */
    @Column(nullable = false, length = 100)
    private String username;

    /** Email или иная контактная информация. */
    @Column(name = "contact_info", length = 200)
    private String contactInfo;

    /** Произвольный комментарий от пользователя. */
    @Column(length = 1000)
    private String comment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TicketStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        if (status == null) status = TicketStatus.PENDING;
    }
}
