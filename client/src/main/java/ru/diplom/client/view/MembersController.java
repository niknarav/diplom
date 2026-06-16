package ru.diplom.client.view;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceBox;
import javafx.util.StringConverter;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.model.BoardRole;
import ru.diplom.client.model.board.BoardMemberResponse;
import ru.diplom.client.model.auth.UserResponse;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * Модалка «Участники доски»: выбор пользователя из полного списка + роль,
 * удаление участников, отображение текущего состава.
 */
public final class MembersController {

    private final Stage stage;
    private final Services services;
    private final UUID boardId;
    private final Consumer<Boolean> onClose;

    // Данные
    private List<UserResponse> allUsers = List.of();
    private final ObservableList<UserResponse> availableUsers = FXCollections.observableArrayList();
    private final ObservableList<BoardMemberResponse> currentMembers = FXCollections.observableArrayList();
    private boolean changed = false;

    // UI — список выбора пользователей
    private final TextField filterField = new TextField();
    private final ListView<UserResponse> userPickList = new ListView<>(availableUsers);
    private final ChoiceBox<BoardRole> roleBox = new ChoiceBox<>();
    private final Button addButton = new Button(I18n.t("members.add"));

    // UI — текущие участники
    private final ListView<BoardMemberResponse> memberList = new ListView<>(currentMembers);
    private final Button removeButton = new Button(I18n.t("members.remove"));

    private final Button closeButton = new Button(I18n.t("common.close"));
    private final Label statusLabel = new Label();
    private boolean canEdit = false;

    public static void open(SceneRouter router, Services services, UUID boardId,
                            List<BoardMemberResponse> initial, Consumer<Boolean> onClose) {
        new MembersController(router, services, boardId, initial, onClose).show();
    }

    private MembersController(SceneRouter router, Services services, UUID boardId,
                              List<BoardMemberResponse> initial, Consumer<Boolean> onClose) {
        this.services = services;
        this.boardId = boardId;
        if (services.session().isAdmin()) {
            canEdit = true;
        } else if (initial != null && services.session().user() != null) {
            UUID myId = services.session().user().id();
            canEdit = initial.stream()
                    .filter(m -> m.user() != null && myId.equals(m.user().id()))
                    .map(BoardMemberResponse::role)
                    .anyMatch(r -> r == BoardRole.OWNER || r == BoardRole.EDITOR);
        }
        this.onClose = onClose == null ? c -> {} : onClose;

        // stage создаётся первым — на него ссылаются lambdas кнопок
        this.stage = new Stage();
        stage.initOwner(router.stage());
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(I18n.t("members.title"));
        stage.setOnHidden(e -> this.onClose.accept(changed));

        if (initial != null) currentMembers.setAll(initial);

        roleBox.getItems().setAll(BoardRole.EDITOR, BoardRole.VIEWER, BoardRole.DEVELOPER, BoardRole.TESTER);
        roleBox.setValue(BoardRole.EDITOR);
        roleBox.setConverter(new StringConverter<>() {
            @Override public String toString(BoardRole r) {
                return r == null ? "" : I18n.t("members.role." + r.name());
            }
            @Override public BoardRole fromString(String s) { return null; }
        });

        filterField.setPromptText(I18n.t("members.filterHint"));
        filterField.textProperty().addListener((obs, old, text) -> applyFilter(text));

        userPickList.setCellFactory(lv -> new UserCell());
        userPickList.setPrefHeight(160);

        memberList.setCellFactory(lv -> new MemberCell());
        memberList.setPrefHeight(160);

        addButton.setOnAction(e -> onAdd());
        removeButton.setOnAction(e -> onRemove());
        closeButton.setOnAction(e -> stage.close());
        addButton.getStyleClass().add("primary-button");

        stage.setScene(new Scene(buildRoot(), 520, 560));
        var css = getClass().getResource("/ru/diplom/client/css/app.css");
        if (css != null) stage.getScene().getStylesheets().add(css.toExternalForm());
    }

    private void show() {
        stage.show();
        loadUsers();
    }

    private javafx.scene.Parent buildRoot() {
        // Секция текущих участников
        var membersHint = new Label(I18n.t("members.title"));
        membersHint.getStyleClass().add("section-title");

        var removeRow = new HBox(canEdit ? removeButton : new Region());

        var membersSection = new VBox(6, membersHint, memberList, removeRow);
        VBox.setVgrow(memberList, Priority.ALWAYS);

        // Нижняя панель
        var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        var bottom = new HBox(6, statusLabel, spacer, closeButton);
        bottom.setAlignment(Pos.CENTER_LEFT);
        statusLabel.getStyleClass().add("hint");

        var root = new VBox(10);
        root.setPadding(new Insets(14));

        if (canEdit) {
            var addHint = new Label(I18n.t("members.addHint"));
            addHint.getStyleClass().add("section-title");
            var addRow = new HBox(8, roleBox, addButton);
            addRow.setAlignment(Pos.CENTER_LEFT);
            var addSection = new VBox(6, addHint, filterField, userPickList, addRow);
            VBox.setVgrow(userPickList, Priority.ALWAYS);
            VBox.setVgrow(addSection, Priority.ALWAYS);
            root.getChildren().addAll(addSection, new Separator());
        }

        root.getChildren().addAll(membersSection, new Separator(), bottom);
        VBox.setVgrow(membersSection, Priority.ALWAYS);
        return root;
    }

    // ── Загрузка данных ─────────────────────────────────────────────────────

    private void loadUsers() {
        setBusy(true);
        FxAsync.run(
                () -> services.adminApi().getUsers(),
                users -> {
                    allUsers = users == null ? List.of() : users;
                    rebuildAvailable();
                    setBusy(false);
                },
                err -> {
                    setBusy(false);
                    showError("members.loadError", err);
                });
    }

    /** Пересчитывает список доступных пользователей: все минус уже участники. */
    private void rebuildAvailable() {
        Set<UUID> memberIds = currentMembers.stream()
                .filter(m -> m.user() != null)
                .map(m -> m.user().id())
                .collect(Collectors.toSet());

        var filtered = allUsers.stream()
                .filter(u -> !memberIds.contains(u.id()))
                .toList();

        allUsers = new ArrayList<>(filtered); // теперь allUsers — только не-участники
        applyFilter(filterField.getText());
    }

    /** Фильтрует userPickList по введённому тексту (имя или email). */
    private void applyFilter(String text) {
        if (text == null || text.isBlank()) {
            availableUsers.setAll(allUsers);
        } else {
            var lower = text.toLowerCase();
            availableUsers.setAll(allUsers.stream()
                    .filter(u -> matches(u, lower))
                    .toList());
        }
    }

    private boolean matches(UserResponse u, String lower) {
        if (u.displayName() != null && u.displayName().toLowerCase().contains(lower)) return true;
        if (u.username() != null && u.username().toLowerCase().contains(lower)) return true;
        return u.email() != null && u.email().toLowerCase().contains(lower);
    }

    // ── Действия ────────────────────────────────────────────────────────────

    private void onAdd() {
        var sel = userPickList.getSelectionModel().getSelectedItem();
        if (sel == null) {
            Dialogs.error(I18n.t("common.error"), I18n.t("members.userRequired"));
            return;
        }
        var role = roleBox.getValue();
        setBusy(true);
        FxAsync.run(
                () -> services.boardApi().addMember(boardId, sel.email(), role),
                added -> {
                    changed = true;
                    reload();
                    Dialogs.info(I18n.t("common.info"), I18n.t("members.added"));
                },
                err -> showError("members.addError", err));
    }

    private void onRemove() {
        var sel = memberList.getSelectionModel().getSelectedItem();
        if (sel == null) {
            Dialogs.info(I18n.t("common.info"), I18n.t("members.selectFirst"));
            return;
        }
        if (sel.role() == BoardRole.OWNER) {
            Dialogs.warning(I18n.t("common.warning"), I18n.t("members.cannotRemoveOwner"));
            return;
        }
        var displayName = sel.user() != null
                ? (sel.user().displayName() != null ? sel.user().displayName() : sel.user().username())
                : "?";
        var confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(I18n.t("members.remove"));
        confirm.setHeaderText(I18n.t("members.removeConfirm", displayName));
        confirm.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        Dialogs.applyStyle(confirm);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        setBusy(true);
        FxAsync.run(
                () -> { services.boardApi().removeMember(boardId, sel.user().id()); return null; },
                v -> { changed = true; reload(); },
                err -> showError("members.removeError", err));
    }

    private void reload() {
        FxAsync.run(
                () -> services.boardApi().getDetail(boardId),
                detail -> {
                    currentMembers.setAll(detail.members() == null ? List.of() : detail.members());
                    // Перезагружаем весь список пользователей, чтобы обновить доступных
                    FxAsync.run(
                            () -> services.adminApi().getUsers(),
                            users -> {
                                allUsers = users == null ? List.of() : new ArrayList<>(users);
                                rebuildAvailable();
                                setBusy(false);
                            },
                            err -> setBusy(false));
                },
                err -> showError("board.loadError", err));
    }

    // ── Helpers ─────────────────────────────────────────────────────────────

    private void setBusy(boolean busy) {
        addButton.setDisable(busy);
        removeButton.setDisable(busy);
        filterField.setDisable(busy);
        statusLabel.setText(busy ? I18n.t("common.loading") : "");
    }

    private void showError(String key, Throwable err) {
        setBusy(false);
        String msg;
        if (err instanceof ApiException api && api.problem() != null) {
            var p = api.problem();
            if (p.errors() != null && !p.errors().isEmpty()) {
                msg = p.errors().entrySet().stream()
                        .map(e -> e.getKey() + ": " + e.getValue())
                        .collect(java.util.stream.Collectors.joining("; "));
            } else {
                msg = p.detail() != null ? p.detail() : String.valueOf(api.statusCode());
            }
        } else {
            msg = err.getMessage() == null ? err.getClass().getSimpleName() : err.getMessage();
        }
        Dialogs.error(I18n.t("common.error"), I18n.t(key, msg));
    }

    // ── Ячейки списков ──────────────────────────────────────────────────────

    private static final class UserCell extends ListCell<UserResponse> {
        @Override
        protected void updateItem(UserResponse u, boolean empty) {
            super.updateItem(u, empty);
            if (empty || u == null) { setText(null); setGraphic(null); return; }
            var name = u.displayName() != null ? u.displayName() : u.username();
            var nameLabel = new Label(name);
            nameLabel.getStyleClass().add("card-title");
            var emailLabel = new Label(u.email() != null ? u.email() : "");
            emailLabel.getStyleClass().add("hint");
            setText(null);
            setGraphic(new VBox(2, nameLabel, emailLabel));
        }
    }

    private static final class MemberCell extends ListCell<BoardMemberResponse> {
        @Override
        protected void updateItem(BoardMemberResponse m, boolean empty) {
            super.updateItem(m, empty);
            if (empty || m == null) { setText(null); setGraphic(null); return; }
            var u = m.user();
            var name = u == null ? "?" : (u.displayName() != null ? u.displayName() : u.username());
            var email = u == null ? "" : (u.email() != null ? u.email() : "");
            var role = m.role() == null ? "" : I18n.t("members.role." + m.role().name());
            var nameLabel = new Label(name + "  ·  " + role);
            nameLabel.getStyleClass().add("card-title");
            var emailLabel = new Label(email);
            emailLabel.getStyleClass().add("hint");
            setText(null);
            setGraphic(new VBox(2, nameLabel, emailLabel));
        }
    }
}
