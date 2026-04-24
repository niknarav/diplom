package ru.diplom.client.api;

import ru.diplom.client.model.column.ColumnResponse;
import ru.diplom.client.model.column.CreateColumnRequest;
import ru.diplom.client.model.column.MoveColumnRequest;
import ru.diplom.client.model.column.UpdateColumnRequest;

import java.util.UUID;

public class ColumnApi {

    private final ApiClient api;

    public ColumnApi(ApiClient api) {
        this.api = api;
    }

    public ColumnResponse create(UUID boardId, String name, Integer wipLimit) {
        return api.post("/api/boards/" + boardId + "/columns",
                new CreateColumnRequest(name, wipLimit),
                ColumnResponse.class);
    }

    public ColumnResponse update(UUID boardId, UUID columnId, String name, Integer wipLimit) {
        return api.patch("/api/boards/" + boardId + "/columns/" + columnId,
                new UpdateColumnRequest(name, wipLimit),
                ColumnResponse.class);
    }

    public ColumnResponse move(UUID boardId, UUID columnId, double targetPosition) {
        return api.patch("/api/boards/" + boardId + "/columns/" + columnId + "/position",
                new MoveColumnRequest(targetPosition),
                ColumnResponse.class);
    }

    public void delete(UUID boardId, UUID columnId) {
        api.delete("/api/boards/" + boardId + "/columns/" + columnId);
    }
}
