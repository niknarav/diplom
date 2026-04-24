package ru.diplom.client.api;

import com.fasterxml.jackson.core.type.TypeReference;
import ru.diplom.client.model.label.LabelResponse;

import java.util.List;
import java.util.UUID;

public class LabelApi {

    private static final TypeReference<List<LabelResponse>> LIST = new TypeReference<>() {};

    private final ApiClient api;

    public LabelApi(ApiClient api) {
        this.api = api;
    }

    public List<LabelResponse> getLabels(UUID boardId) {
        return api.get("/api/boards/" + boardId + "/labels", LIST);
    }
}
