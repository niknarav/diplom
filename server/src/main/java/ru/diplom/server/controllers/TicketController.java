package ru.diplom.server.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.diplom.server.dto.ticket.CreateTicketRequest;
import ru.diplom.server.dto.ticket.ResolveTicketRequest;
import ru.diplom.server.dto.ticket.UserTicketResponse;
import ru.diplom.server.services.UserTicketService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@Tag(name = "Tickets", description = "User requests for account creation or password reset")
public class TicketController {

    private final UserTicketService ticketService;

    /** Публичный endpoint — доступен без аутентификации. */
    @PostMapping("/api/tickets")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Submit a request (no auth required)")
    public UserTicketResponse create(@RequestBody CreateTicketRequest req) {
        return ticketService.createTicket(req);
    }

    @GetMapping("/api/admin/tickets")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List pending tickets (admin only)")
    public List<UserTicketResponse> listPending() {
        return ticketService.listPending();
    }

    @GetMapping("/api/admin/tickets/completed")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "List completed (resolved/rejected) tickets (admin only)")
    public List<UserTicketResponse> listCompleted() {
        return ticketService.listCompleted();
    }

    @PostMapping("/api/admin/tickets/{id}/resolve")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Resolve a ticket (admin only)")
    public UserTicketResponse resolve(@PathVariable UUID id,
                                      @RequestBody ResolveTicketRequest req) {
        return ticketService.resolve(id, req);
    }

    @DeleteMapping("/api/admin/tickets/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Reject a ticket (admin only)")
    public void reject(@PathVariable UUID id) {
        ticketService.reject(id);
    }
}
