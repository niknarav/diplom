package ru.diplom.client.api;

import com.fasterxml.jackson.core.type.TypeReference;
import ru.diplom.client.model.BoardRole;
import ru.diplom.client.model.activity.ActivityResponse;
import ru.diplom.client.model.board.AddMemberRequest;
import ru.diplom.client.model.board.BoardDetailResponse;
import ru.diplom.client.model.board.BoardMemberResponse;
import ru.diplom.client.model.board.BoardResponse;
import ru.diplom.client.model.board.CreateBoardRequest;
import ru.diplom.client.model.board.UpdateBoardRequest;

import java.util.List;
import java.util.UUID;

public class BoardApi {

    private static final TypeReference<List<BoardResponse>> LIST = new TypeReference<>() {};
    private static final TypeReference<List<ActivityResponse>> ACTIVITY_LIST = new TypeReference<>() {};

    private final ApiClient api;

    public BoardApi(ApiClient api) {
        this.api = api;
    }

    public List<BoardResponse> getBoards() {
        return api.get("/api/boards", LIST);
    }

    public BoardDetailResponse getDetail(UUID boardId) {
        return api.get("/api/boards/" + boardId, BoardDetailResponse.class);
    }

    public BoardResponse create(String name, String description) {
        return api.post("/api/boards",
                new CreateBoardRequest(name, description),
                BoardResponse.class);
    }

    public BoardResponse update(UUID boardId, String name, String description) {
        return api.patch("/api/boards/" + boardId,
                new UpdateBoardRequest(name, description),
                BoardResponse.class);
    }

    public void delete(UUID boardId) {
        api.delete("/api/boards/" + boardId);
    }

    public BoardMemberResponse addMember(UUID boardId, String email, BoardRole role) {
        return api.post("/api/boards/" + boardId + "/members",
                new AddMemberRequest(email, role),
                BoardMemberResponse.class);
    }

    public void removeMember(UUID boardId, UUID userId) {
        api.delete("/api/boards/" + boardId + "/members/" + userId);
    }

    public List<ActivityResponse> getActivity(UUID boardId, int limit) {
        return api.get("/api/boards/" + boardId + "/activity?limit=" + limit, ACTIVITY_LIST);
    }
}
