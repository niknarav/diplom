package ru.diplom.server.services;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.diplom.server.dto.ticket.CreateTicketRequest;
import ru.diplom.server.dto.ticket.ResolveTicketRequest;
import ru.diplom.server.dto.ticket.UserTicketResponse;
import ru.diplom.server.exceptions.ConflictException;
import ru.diplom.server.exceptions.ResourceNotFoundException;
import ru.diplom.server.models.UserEntity;
import ru.diplom.server.models.UserTicketEntity;
import ru.diplom.server.models.enums.TicketStatus;
import ru.diplom.server.models.enums.TicketType;
import ru.diplom.server.repositories.UserRepository;
import ru.diplom.server.repositories.UserTicketRepository;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserTicketService {

    private final UserTicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserTicketResponse createTicket(CreateTicketRequest req) {
        var ticket = new UserTicketEntity();
        ticket.setType(req.type());
        ticket.setUsername(req.username() == null ? "" : req.username().trim());
        ticket.setContactInfo(req.contactInfo());
        ticket.setComment(req.comment());
        ticket = ticketRepository.save(ticket);
        return toResponse(ticket);
    }

    public List<UserTicketResponse> listPending() {
        return ticketRepository.findByStatusOrderByCreatedAtDesc(TicketStatus.PENDING)
                .stream().map(this::toResponse).toList();
    }

    public List<UserTicketResponse> listCompleted() {
        return ticketRepository
                .findByStatusInOrderByCreatedAtDesc(List.of(TicketStatus.RESOLVED, TicketStatus.REJECTED))
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public UserTicketResponse resolve(UUID ticketId, ResolveTicketRequest req) {
        var ticket = load(ticketId);
        if (ticket.getStatus() != TicketStatus.PENDING) {
            throw new ConflictException("Заявка уже обработана");
        }

        if (ticket.getType() == TicketType.INQUIRY) {
            // Обращение — просто отмечаем как обработанное, никаких изменений пользователей
        } else if (ticket.getType() == TicketType.NEW_ACCOUNT) {
            if (userRepository.existsByUsername(ticket.getUsername())) {
                throw new ConflictException("Пользователь с таким логином уже существует: " + ticket.getUsername());
            }
            if (req.email() != null && userRepository.existsByEmail(req.email())) {
                throw new ConflictException("Email уже зарегистрирован: " + req.email());
            }
            var user = new UserEntity();
            user.setUsername(ticket.getUsername());
            user.setEmail(req.email() != null ? req.email() : ticket.getContactInfo());
            user.setPassword(passwordEncoder.encode(req.password()));
            user.setDisplayName(req.displayName() != null ? req.displayName() : ticket.getUsername());
            user.setRole(req.role() != null ? req.role() : ru.diplom.server.models.enums.UserRole.USER);
            userRepository.save(user);

        } else if (ticket.getType() == TicketType.RESET_PASSWORD) {
            var user = userRepository.findByUsername(ticket.getUsername())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Пользователь не найден: " + ticket.getUsername()));
            user.setPassword(passwordEncoder.encode(req.password()));
            userRepository.save(user);
        }

        ticket.setStatus(TicketStatus.RESOLVED);
        return toResponse(ticketRepository.save(ticket));
    }

    @Transactional
    public void reject(UUID ticketId) {
        var ticket = load(ticketId);
        ticket.setStatus(TicketStatus.REJECTED);
        ticketRepository.save(ticket);
    }

    private UserTicketEntity load(UUID id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Заявка не найдена: " + id));
    }

    private UserTicketResponse toResponse(UserTicketEntity t) {
        return new UserTicketResponse(
                t.getId(), t.getType(), t.getUsername(),
                t.getContactInfo(), t.getComment(),
                t.getStatus(), t.getCreatedAt());
    }
}
