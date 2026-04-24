package ru.diplom.client.api;

/**
 * Бросается {@link ApiClient}, когда после попытки рефреша токена
 * сервер всё ещё возвращает 401. UI должен вернуть пользователя на
 * экран логина.
 */
public class AuthExpiredException extends RuntimeException {
    public AuthExpiredException(String message) {
        super(message);
    }
}
