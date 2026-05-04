package ru.diplom.client.api;

import com.fasterxml.jackson.core.type.TypeReference;
import ru.diplom.client.model.ticket.CreateTicketRequest;
import ru.diplom.client.model.ticket.ResolveTicketRequest;
import ru.diplom.client.model.ticket.UserTicketResponse;

import java.util.List;
import java.util.UUID;

public class TicketApi {

    private static final TypeReference<List<UserTicketResponse>> LIST = new TypeReference<>() {};

    private final ApiClient api;

    public TicketApi(ApiClient api) {
        this.api = api;
    }

    /** Подать заявку — без аутентификации. */
    public UserTicketResponse createTicket(CreateTicketRequest req) {
        return api.postNoAuth("/api/tickets", req, UserTicketResponse.class);
    }

    /** Получить список ожидающих заявок (только для админа). */
    public List<UserTicketResponse> listPending() {
        return api.get("/api/admin/tickets", LIST);
    }

    /** Получить список выполненных/отклонённых заявок (только для админа). */
    public List<UserTicketResponse> listCompleted() {
        return api.get("/api/admin/tickets/completed", LIST);
    }

    /** Обработать заявку — создать аккаунт или сменить пароль. */
    public UserTicketResponse resolve(UUID ticketId, ResolveTicketRequest req) {
        return api.post("/api/admin/tickets/" + ticketId + "/resolve", req, UserTicketResponse.class);
    }

    /** Отклонить заявку. */
    public void reject(UUID ticketId) {
        api.delete("/api/admin/tickets/" + ticketId);
    }
}
