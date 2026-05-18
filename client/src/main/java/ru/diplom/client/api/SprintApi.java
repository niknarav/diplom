package ru.diplom.client.api;

import com.fasterxml.jackson.core.type.TypeReference;
import ru.diplom.client.model.card.CardResponse;
import ru.diplom.client.model.sprint.*;

import java.util.List;
import java.util.UUID;


public class SprintApi {

    private static final TypeReference<List<SprintResponse>> SPRINT_LIST = new TypeReference<>() {};
    private static final TypeReference<List<CardResponse>> CARD_LIST = new TypeReference<>() {};

    private final ApiClient api;

    public SprintApi(ApiClient api) {
        this.api = api;
    }

    public List<SprintResponse> getSprints(UUID boardId) {
        return api.get("/api/boards/" + boardId + "/sprints", SPRINT_LIST);
    }

    public SprintResponse createSprint(UUID boardId, CreateSprintRequest request) {
        return api.post("/api/boards/" + boardId + "/sprints", request, SprintResponse.class);
    }

    public SprintResponse updateSprint(UUID sprintId, UpdateSprintRequest request) {
        return api.patch("/api/sprints/" + sprintId, request, SprintResponse.class);
    }

    public SprintResponse startSprint(UUID sprintId) {
        return api.post("/api/sprints/" + sprintId + "/start", null, SprintResponse.class);
    }

    public CompleteSprintResponse completeSprint(UUID sprintId) {
        return api.post("/api/sprints/" + sprintId + "/complete", null, CompleteSprintResponse.class);
    }

    public List<SprintResponse> getActiveSprints() {
        return api.get("/api/sprints/active", SPRINT_LIST);
    }

    public SprintBoardResponse getSprintBoard(UUID sprintId) {
        return api.get("/api/sprints/" + sprintId + "/board", SprintBoardResponse.class);
    }

    public void deleteSprint(UUID sprintId) {
        api.delete("/api/sprints/" + sprintId);
    }

    public SprintStatisticsResponse getStatistics(UUID sprintId) {
        return api.get("/api/sprints/" + sprintId + "/statistics", SprintStatisticsResponse.class);
    }

    public List<CardResponse> getBacklog(UUID boardId) {
        return api.get("/api/boards/" + boardId + "/backlog", CARD_LIST);
    }
}
