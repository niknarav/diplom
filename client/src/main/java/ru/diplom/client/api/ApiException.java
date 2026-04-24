package ru.diplom.client.api;

public class ApiException extends RuntimeException {

    private final int statusCode;
    private final ProblemDetail problem;

    public ApiException(int statusCode, ProblemDetail problem, String message) {
        super(message);
        this.statusCode = statusCode;
        this.problem = problem;
    }

    public ApiException(int statusCode, ProblemDetail problem) {
        this(statusCode, problem, problem != null && problem.detail() != null
                ? problem.detail()
                : "HTTP " + statusCode);
    }

    public int statusCode() {
        return statusCode;
    }

    public ProblemDetail problem() {
        return problem;
    }

    public boolean isUnauthorized() {
        return statusCode == 401;
    }

    public boolean isForbidden() {
        return statusCode == 403;
    }

    public boolean isConflict() {
        return statusCode == 409;
    }

    public boolean isNotFound() {
        return statusCode == 404;
    }
}
