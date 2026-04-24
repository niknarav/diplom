package ru.diplom.client.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Map;

/** Минимальное зеркало Spring ProblemDetail (RFC 7807). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProblemDetail(
        String type,
        String title,
        Integer status,
        String detail,
        String instance,
        Map<String, String> errors
) {}
