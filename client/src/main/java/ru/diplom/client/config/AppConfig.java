package ru.diplom.client.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Properties;

/**
 * Конфигурация клиента. Загружается из встроенного ресурса
 * {@code client-config.properties} (упакован внутрь JAR).
 * Параметры задаются администратором при сборке и недоступны для изменения
 * конечным пользователем.
 */
public record AppConfig(String serverBaseUrl) {

    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);

    private static final String RESOURCE_NAME = "/client-config.properties";
    private static final String KEY_BASE_URL = "server.baseUrl";
    private static final String DEFAULT_BASE_URL = "http://localhost:8080";

    public static String resourceName() {
        return RESOURCE_NAME;
    }

    public static AppConfig load() {
        var props = new Properties();
        try (var in = AppConfig.class.getResourceAsStream(RESOURCE_NAME)) {
            if (in == null) {
                log.warn("Ресурс {} не найден, используем дефолт {}", RESOURCE_NAME, DEFAULT_BASE_URL);
            } else {
                props.load(in);
            }
        } catch (IOException e) {
            log.warn("Не удалось прочитать {}, используем дефолт. Причина: {}", RESOURCE_NAME, e.toString());
        }
        var baseUrl = props.getProperty(KEY_BASE_URL, DEFAULT_BASE_URL).trim();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return new AppConfig(baseUrl);
    }
}
