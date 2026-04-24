package ru.diplom.client.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.module.paramnames.ParameterNamesModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Тонкая обёртка над {@link HttpClient}: baseUrl, JSON (Jackson),
 * JWT из {@link ru.diplom.client.session.Session}, авто-рефреш при 401.
 *
 * Все методы блокирующие — вызывать со фонового потока
 * (JavaFX {@code Task} или {@code CompletableFuture.supplyAsync}).
 */
public class ApiClient {

    private static final Logger log = LoggerFactory.getLogger(ApiClient.class);

    private final String baseUrl;
    private final HttpClient http;
    private final ObjectMapper mapper;

    /** Источник access-токена (null, если ещё не логинились). */
    private volatile java.util.function.Supplier<String> accessTokenSupplier = () -> null;
    /** Попытка рефреша: возвращает true, если удалось, false — если нет. */
    private volatile java.util.function.BooleanSupplier refresher = () -> false;

    public ApiClient(String baseUrl) {
        this.baseUrl = stripTrailingSlash(baseUrl);
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        this.mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .registerModule(new ParameterNamesModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    public String baseUrl() {
        return baseUrl;
    }

    public ObjectMapper mapper() {
        return mapper;
    }

    public void setAccessTokenSupplier(java.util.function.Supplier<String> supplier) {
        this.accessTokenSupplier = supplier != null ? supplier : () -> null;
    }

    public void setRefresher(java.util.function.BooleanSupplier refresher) {
        this.refresher = refresher != null ? refresher : () -> false;
    }

    // ---------- Public HTTP methods ----------

    public <R> R get(String path, Class<R> responseType) {
        return send(builder("GET", path, null), responseType, null, true);
    }

    public <R> R get(String path, TypeReference<R> responseType) {
        return send(builder("GET", path, null), null, responseType, true);
    }

    public <R> R post(String path, Object body, Class<R> responseType) {
        return send(builder("POST", path, body), responseType, null, true);
    }

    public <R> R postNoAuth(String path, Object body, Class<R> responseType) {
        return send(builder("POST", path, body), responseType, null, false);
    }

    public <R> R patch(String path, Object body, Class<R> responseType) {
        return send(builder("PATCH", path, body), responseType, null, true);
    }

    public void delete(String path) {
        send(builder("DELETE", path, null), Void.class, null, true);
    }

    public <R> R delete(String path, Class<R> responseType) {
        return send(builder("DELETE", path, null), responseType, null, true);
    }

    public void postNoAuthVoid(String path, Object body) {
        send(builder("POST", path, body), Void.class, null, false);
    }

    // ---------- Internals ----------

    private HttpRequest.Builder builder(String method, String path, Object body) {
        var b = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(30))
                .header("Accept", "application/json");
        if (body != null) {
            try {
                byte[] json = mapper.writeValueAsBytes(body);
                b.header("Content-Type", "application/json");
                b.method(method, HttpRequest.BodyPublishers.ofByteArray(json));
            } catch (Exception e) {
                throw new RuntimeException("Не удалось сериализовать тело запроса", e);
            }
        } else {
            b.method(method, HttpRequest.BodyPublishers.noBody());
        }
        return b;
    }

    private void applyAuth(HttpRequest.Builder b) {
        var token = accessTokenSupplier.get();
        if (token != null && !token.isBlank()) {
            b.header("Authorization", "Bearer " + token);
        }
    }

    @SuppressWarnings("unchecked")
    private <R> R send(HttpRequest.Builder builder,
                       Class<R> clazz,
                       TypeReference<R> typeRef,
                       boolean withAuth) {
        if (withAuth) applyAuth(builder);
        HttpResponse<byte[]> resp;
        try {
            resp = http.send(builder.build(), HttpResponse.BodyHandlers.ofByteArray());
        } catch (Exception e) {
            throw new RuntimeException("Сбой сети: " + e.getMessage(), e);
        }

        if (withAuth && resp.statusCode() == 401) {
            log.debug("401 — пробую обновить токен и повторить запрос");
            boolean refreshed;
            try {
                refreshed = refresher.getAsBoolean();
            } catch (RuntimeException e) {
                refreshed = false;
            }
            if (!refreshed) {
                throw new AuthExpiredException("Сессия истекла, войдите заново");
            }
            // Повтор — нельзя использовать тот же builder (уже использован), создаём заново из предыдущего
            // — но HttpRequest.Builder неизменно-одноразовый. Поэтому вызываем рекурсивно через обёртку.
            // Простой путь: клонируем HttpRequest через нового builder'а не получится,
            // поэтому в ApiClient используется "один retry" на уровне builder'а:
            // повторим отправку того же исходного запроса, но с новым токеном.
            // Чтобы это сделать, при send мы уже построили HttpRequest — достаём из него поля и строим копию.
            var original = builder.build();
            var retry = HttpRequest.newBuilder(original.uri())
                    .timeout(original.timeout().orElse(Duration.ofSeconds(30)));
            original.headers().map().forEach((k, vs) -> {
                if (!k.equalsIgnoreCase("Authorization")) {
                    vs.forEach(v -> retry.header(k, v));
                }
            });
            retry.method(original.method(),
                    original.bodyPublisher().orElse(HttpRequest.BodyPublishers.noBody()));
            applyAuth(retry);
            try {
                resp = http.send(retry.build(), HttpResponse.BodyHandlers.ofByteArray());
            } catch (Exception e) {
                throw new RuntimeException("Сбой сети (retry): " + e.getMessage(), e);
            }
            if (resp.statusCode() == 401) {
                throw new AuthExpiredException("Сессия истекла, войдите заново");
            }
        }

        int status = resp.statusCode();
        byte[] body = resp.body();

        if (status >= 200 && status < 300) {
            if (clazz == Void.class || status == 204 || body == null || body.length == 0) {
                return null;
            }
            try {
                if (typeRef != null) {
                    return mapper.readValue(body, typeRef);
                }
                return mapper.readValue(body, clazz);
            } catch (Exception e) {
                throw new RuntimeException("Не удалось разобрать ответ сервера: " + e.getMessage(), e);
            }
        }

        ProblemDetail pd = null;
        if (body != null && body.length > 0) {
            try {
                pd = mapper.readValue(body, ProblemDetail.class);
            } catch (Exception ignore) {
                // не ProblemDetail — оставим null
            }
        }
        throw new ApiException(status, pd);
    }

    private static String stripTrailingSlash(String s) {
        return s != null && s.endsWith("/") ? s.substring(0, s.length() - 1) : s;
    }
}
