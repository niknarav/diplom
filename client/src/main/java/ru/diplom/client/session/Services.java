package ru.diplom.client.session;

import ru.diplom.client.api.AdminApi;
import ru.diplom.client.api.ApiClient;
import ru.diplom.client.api.AuthApi;
import ru.diplom.client.api.BoardApi;
import ru.diplom.client.api.CardApi;
import ru.diplom.client.api.ColumnApi;
import ru.diplom.client.api.CommentApi;
import ru.diplom.client.api.LabelApi;
import ru.diplom.client.api.SprintApi;
import ru.diplom.client.api.TicketApi;
import ru.diplom.client.config.AppConfig;

/**
 * Корневой контейнер зависимостей клиента (без DI-фреймворка).
 * Живёт всё время работы приложения.
 */
public class Services {

    private final AppConfig config;
    private final Session session;
    private final ApiClient api;
    private final AuthApi authApi;
    private final BoardApi boardApi;
    private final LabelApi labelApi;
    private final ColumnApi columnApi;
    private final CardApi cardApi;
    private final CommentApi commentApi;
    private final AdminApi adminApi;
    private final TicketApi ticketApi;
    private final SprintApi sprintApi;

    public Services(AppConfig config) {
        this.config = config;
        this.session = new Session();
        this.api = new ApiClient(config.serverBaseUrl());
        this.authApi = new AuthApi(api);
        this.boardApi = new BoardApi(api);
        this.labelApi = new LabelApi(api);
        this.columnApi = new ColumnApi(api);
        this.cardApi = new CardApi(api);
        this.commentApi = new CommentApi(api);
        this.adminApi = new AdminApi(api);
        this.ticketApi = new TicketApi(api);
        this.sprintApi = new SprintApi(api);

        api.setAccessTokenSupplier(session::accessToken);
        api.setRefresher(this::tryRefresh);
    }

    public AppConfig config() {
        return config;
    }

    public Session session() {
        return session;
    }

    public ApiClient api() {
        return api;
    }

    public AuthApi authApi() {
        return authApi;
    }

    public BoardApi boardApi() {
        return boardApi;
    }

    public LabelApi labelApi() {
        return labelApi;
    }

    public ColumnApi columnApi() {
        return columnApi;
    }

    public CardApi cardApi() {
        return cardApi;
    }

    public CommentApi commentApi() {
        return commentApi;
    }

    public AdminApi adminApi() {
        return adminApi;
    }

    public TicketApi ticketApi() {
        return ticketApi;
    }

    public SprintApi sprintApi() {
        return sprintApi;
    }

    /** Вызывается ApiClient'ом при 401. Возвращает true, если токены обновлены. */
    private synchronized boolean tryRefresh() {
        var rt = session.refreshToken();
        if (rt == null || rt.isBlank()) return false;
        try {
            var auth = authApi.refresh(rt);
            session.set(auth);
            return true;
        } catch (RuntimeException e) {
            session.clear();
            return false;
        }
    }
}
