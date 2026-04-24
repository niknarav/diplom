package ru.diplom.client.ws;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import ru.diplom.client.api.ApiClient;
import ru.diplom.client.model.ws.BoardEvent;
import ru.diplom.client.session.Session;

import java.lang.reflect.Type;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * STOMP-клиент для доски: подключается к {@code /ws}, подписывается
 * на {@code /topic/boards/{boardId}} и отдаёт {@link BoardEvent}
 * через колбэк. В MVP колбэк тригерит полную перезагрузку доски —
 * диффов не применяем.
 *
 * Один экземпляр рассчитан на одну сессию подключения. Повторное
 * использование — через {@link #disconnect()} и новый экземпляр.
 */
public class BoardSocket {

    private static final Logger log = LoggerFactory.getLogger(BoardSocket.class);

    /** Состояние STOMP-соединения для индикатора в UI. */
    public enum State { CONNECTING, CONNECTED, DISCONNECTED }

    private final ApiClient api;
    private final Session session;

    private WebSocketStompClient stompClient;
    private StompSession stompSession;
    private ThreadPoolTaskScheduler scheduler;
    private volatile boolean closed = false;

    public BoardSocket(ApiClient api, Session session) {
        this.api = api;
        this.session = session;
    }

    /**
     * Асинхронно подключается и подписывается на события доски.
     * Колбэк {@code listener} вызывается из потока STOMP — перенос
     * на JavaFX-поток оставлен вызывающей стороне. {@code onState}
     * получает переходы {@link State} (CONNECTING → CONNECTED или
     * DISCONNECTED).
     */
    public void connect(UUID boardId,
                        Consumer<BoardEvent> listener,
                        Consumer<Throwable> onError,
                        Consumer<State> onState) {
        var accessToken = session.accessToken();
        if (accessToken == null || accessToken.isBlank()) {
            if (onState != null) onState.accept(State.DISCONNECTED);
            if (onError != null) onError.accept(new IllegalStateException("Нет access-токена"));
            return;
        }
        if (onState != null) onState.accept(State.CONNECTING);

        var wsClient = new StandardWebSocketClient();
        stompClient = new WebSocketStompClient(wsClient);

        var converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(api.mapper());
        stompClient.setMessageConverter(converter);

        scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.setDaemon(true);
        scheduler.setThreadNamePrefix("stomp-heartbeat-");
        scheduler.initialize();
        stompClient.setTaskScheduler(scheduler);
        // Heartbeats отключены (по умолчанию 0/0) — нам хватает серверных
        // бродкастов; для прод-а можно включить, если надо ловить разрывы.

        var url = toWsUrl(api.baseUrl()) + "/ws";

        var connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + accessToken);

        var httpHeaders = new WebSocketHttpHeaders();

        log.debug("STOMP connect: {}", url);

        stompClient.connectAsync(url, httpHeaders, connectHeaders, new StompSessionHandlerAdapter() {
            @Override
            public void afterConnected(StompSession stompSession, StompHeaders connectedHeaders) {
                log.debug("STOMP connected, subscribing /topic/boards/{}", boardId);
                BoardSocket.this.stompSession = stompSession;
                if (closed) {
                    stompSession.disconnect();
                    return;
                }
                if (onState != null) onState.accept(State.CONNECTED);
                stompSession.subscribe("/topic/boards/" + boardId, new StompFrameHandler() {
                    @Override
                    public Type getPayloadType(StompHeaders headers) {
                        return BoardEvent.class;
                    }

                    @Override
                    public void handleFrame(StompHeaders headers, Object payload) {
                        if (payload instanceof BoardEvent event && listener != null) {
                            listener.accept(event);
                        }
                    }
                });
            }

            @Override
            public void handleException(StompSession stompSession, StompCommand command,
                                        StompHeaders headers, byte[] payload, Throwable exception) {
                log.warn("STOMP exception: {}", exception.toString());
                if (onState != null) onState.accept(State.DISCONNECTED);
                if (onError != null) onError.accept(exception);
            }

            @Override
            public void handleTransportError(StompSession stompSession, Throwable exception) {
                if (closed) return;
                log.warn("STOMP transport error: {}", exception.toString());
                if (onState != null) onState.accept(State.DISCONNECTED);
                if (onError != null) onError.accept(exception);
            }
        });
    }

    public void disconnect() {
        closed = true;
        try {
            if (stompSession != null && stompSession.isConnected()) {
                stompSession.disconnect();
            }
        } catch (RuntimeException e) {
            log.debug("STOMP disconnect warning: {}", e.getMessage());
        }
        try {
            if (stompClient != null) stompClient.stop();
        } catch (RuntimeException e) {
            log.debug("STOMP client stop warning: {}", e.getMessage());
        }
        try {
            if (scheduler != null) scheduler.shutdown();
        } catch (RuntimeException e) {
            log.debug("Scheduler shutdown warning: {}", e.getMessage());
        }
    }

    private static String toWsUrl(String httpUrl) {
        if (httpUrl == null) return "ws://localhost:8080";
        var s = httpUrl.trim();
        if (s.startsWith("https://")) return "wss://" + s.substring("https://".length());
        if (s.startsWith("http://")) return "ws://" + s.substring("http://".length());
        return s;
    }
}
