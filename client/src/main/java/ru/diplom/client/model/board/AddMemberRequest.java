package ru.diplom.client.model.board;

import ru.diplom.client.model.BoardRole;

public record AddMemberRequest(String email, BoardRole role) {}
