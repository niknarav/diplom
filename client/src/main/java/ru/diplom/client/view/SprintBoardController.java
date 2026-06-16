package ru.diplom.client.view;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import ru.diplom.client.api.AuthExpiredException;
import ru.diplom.client.model.board.BoardResponse;
import ru.diplom.client.model.sprint.*;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

public class SprintBoardController {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final SceneRouter router;
    private final Services services;

    @FXML private VBox sidebarPlaceholder;
    @FXML private HBox activeSprintsBox;
    @FXML private Label activeSprintsEmpty;
    @FXML private ComboBox<BoardResponse> boardCombo;
    @FXML private VBox sprintsBox;
    @FXML private Label statusLabel;
    @FXML private Label emptyLabel;
    @FXML private Button createSprintBtn;

    public SprintBoardController(SceneRouter router, Services services) {
        this.router = router;
        this.services = services;
    }

    @FXML
    public void initialize() {
        var sidebar = Sidebar.build(router, services, Sidebar.Page.SPRINTS);
        sidebarPlaceholder.getChildren().setAll(sidebar);
        VBox.setVgrow(sidebar, Priority.ALWAYS);

        boardCombo.setCellFactory(lv -> boardCell());
        boardCombo.setButtonCell(boardCell());
        boardCombo.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, nv) -> { if (nv != null) loadSprints(nv.id()); });

        createSprintBtn.setDisable(true);
        loadData();
    }

    private void loadData() {
        statusLabel.setText(I18n.t("common.loading"));
        FxAsync.run(
                () -> {
                    var boards = services.boardApi().getBoards();
                    var active = services.sprintApi().getActiveSprints();
                    return new Object[]{boards, active};
                },
                result -> {
                    @SuppressWarnings("unchecked") var boards = (List<BoardResponse>) result[0];
                    @SuppressWarnings("unchecked") var active = (List<SprintResponse>) result[1];
                    statusLabel.setText("");
                    boardCombo.getItems().setAll(boards);
                    renderActiveSprints(active);
                    if (!boards.isEmpty()) boardCombo.getSelectionModel().selectFirst();
                },
                err -> {
                    if (err instanceof AuthExpiredException) { services.session().clear(); router.showLogin(); return; }
                    statusLabel.setText(I18n.t("sprint.loadError", err.getMessage()));
                });
    }

    private void renderActiveSprints(List<SprintResponse> active) {
        activeSprintsBox.getChildren().clear();
        boolean empty = active.isEmpty();
        activeSprintsEmpty.setVisible(empty);
        activeSprintsEmpty.setManaged(empty);
        for (SprintResponse s : active) {
            activeSprintsBox.getChildren().add(buildActiveSprintCard(s));
        }
    }

    private VBox buildActiveSprintCard(SprintResponse s) {
        var card = new VBox(8);
        card.getStyleClass().add("active-sprint-card");
        card.setPadding(new Insets(14, 18, 14, 18));
        card.setPrefWidth(220);
        card.setMaxWidth(260);

        var nameLbl = new Label(s.name());
        nameLbl.getStyleClass().add("sprint-card-title");

        var dateLbl = new Label(formatDates(s));
        dateLbl.getStyleClass().add("hint");

        var statsBox = new HBox(8);
        statsBox.getStyleClass().add("sprint-stats-row");
        loadStats(s.id(), statsBox);

        var openBtn = new Button(I18n.t("sprint.open"));
        openBtn.getStyleClass().add("primary-button");
        openBtn.setMaxWidth(Double.MAX_VALUE);
        openBtn.setOnAction(e -> router.showSprintKanban(s.id()));

        var completeBtn = new Button(I18n.t("sprint.complete"));
        completeBtn.getStyleClass().add("topbar-btn");
        completeBtn.setMaxWidth(Double.MAX_VALUE);
        completeBtn.setOnAction(e -> doComplete(s));

        card.getChildren().addAll(nameLbl, dateLbl, statsBox, openBtn, completeBtn);
        card.setCursor(javafx.scene.Cursor.HAND);
        return card;
    }

    private void loadStats(UUID sprintId, HBox statsBox) {
        FxAsync.run(
                () -> services.sprintApi().getStatistics(sprintId),
                stats -> statsBox.getChildren().setAll(
                        statChip(stats.completedCards() + "/" + stats.totalCards(), I18n.t("sprint.stat.cards")),
                        statChip(stats.completedPoints() + "/" + stats.totalPoints(), "SP")
                ),
                err -> { /* skip quietly */ });
    }

    private ListCell<BoardResponse> boardCell() {
        return new ListCell<>() {
            @Override protected void updateItem(BoardResponse b, boolean empty) {
                super.updateItem(b, empty);
                setText(empty || b == null ? null : b.name());
            }
        };
    }

    private void loadSprints(UUID boardId) {
        createSprintBtn.setDisable(false);
        sprintsBox.getChildren().clear();
        FxAsync.run(
                () -> services.sprintApi().getSprints(boardId),
                sprints -> {
                    var active = sprints.stream()
                            .filter(s -> s.status() == SprintStatus.ACTIVE).toList();
                    renderActiveSprints(active);
                    renderSprints(sprints);
                },
                err -> {
                    if (err instanceof AuthExpiredException) { services.session().clear(); router.showLogin(); return; }
                    Dialogs.error(I18n.t("common.error"), I18n.t("sprint.loadError", err.getMessage()));
                });
    }

    private void renderSprints(List<SprintResponse> sprints) {
        sprintsBox.getChildren().clear();
        boolean empty = sprints.isEmpty();
        emptyLabel.setVisible(empty);
        emptyLabel.setManaged(empty);

        var planning  = sprints.stream().filter(s -> s.status() == SprintStatus.PLANNING).toList();
        var completed = sprints.stream().filter(s -> s.status() == SprintStatus.COMPLETED).toList();

        if (!planning.isEmpty()) {
            sprintsBox.getChildren().add(sectionHeader(I18n.t("sprint.section.planning")));
            planning.forEach(s -> sprintsBox.getChildren().add(buildSprintRow(s)));
        }
        if (!completed.isEmpty()) {
            sprintsBox.getChildren().add(sectionHeader(I18n.t("sprint.section.completed")));
            completed.forEach(s -> sprintsBox.getChildren().add(buildSprintRow(s)));
        }
    }

    private Label sectionHeader(String text) {
        var lbl = new Label(text);
        lbl.getStyleClass().add("sprint-section-header");
        VBox.setMargin(lbl, new Insets(12, 0, 4, 0));
        return lbl;
    }

    private HBox buildSprintRow(SprintResponse s) {
        var nameLbl = new Label(s.name());
        nameLbl.getStyleClass().add("sprint-row-name");

        var statusBadge = new Label(I18n.t("sprint.status." + s.status().name()));
        statusBadge.getStyleClass().addAll("sprint-status-badge",
                "sprint-status-" + s.status().name().toLowerCase());

        var dateLbl = new Label(formatDates(s));
        dateLbl.getStyleClass().add("hint");

        var left = new HBox(10, nameLbl, statusBadge, dateLbl);
        left.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(left, Priority.ALWAYS);

        var actions = buildRowActions(s);

        var row = new HBox(left, new Region(), actions);
        HBox.setHgrow(new Region(), Priority.ALWAYS);
        row.getStyleClass().add("sprint-list-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 14, 10, 14));
        return row;
    }

    private HBox buildRowActions(SprintResponse s) {
        var box = new HBox(6);
        box.setAlignment(Pos.CENTER_RIGHT);

        if (s.status() == SprintStatus.ACTIVE) {
            var openBtn = new Button(I18n.t("sprint.open"));
            openBtn.getStyleClass().add("primary-button");
            openBtn.setOnAction(e -> router.showSprintKanban(s.id()));

            var completeBtn = new Button(I18n.t("sprint.complete"));
            completeBtn.getStyleClass().add("topbar-btn");
            completeBtn.setOnAction(e -> doComplete(s));

            box.getChildren().addAll(completeBtn, openBtn);
        } else if (s.status() == SprintStatus.PLANNING) {
            var startBtn = new Button(I18n.t("sprint.start"));
            startBtn.getStyleClass().add("primary-button");
            startBtn.setOnAction(e -> doStart(s.id(), s.boardId()));

            var editBtn = new Button(I18n.t("common.rename"));
            editBtn.getStyleClass().add("topbar-btn");
            editBtn.setOnAction(e -> doEdit(s));

            var delBtn = new Button(I18n.t("common.delete"));
            delBtn.getStyleClass().add("nav-btn-logout");
            delBtn.setOnAction(e -> doDelete(s.id(), s.name(), s.boardId()));

            box.getChildren().addAll(editBtn, delBtn, startBtn);
        }
        return box;
    }

    @FXML
    private void onCreateSprint() {
        var selected = boardCombo.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        var nameField = new TextField();
        nameField.setPromptText(I18n.t("sprint.name"));
        var goalField = new TextField();
        goalField.setPromptText(I18n.t("sprint.goal.hint"));
        var startField = new DatePicker(LocalDate.now());
        var endField   = new DatePicker(LocalDate.now().plusWeeks(2));

        var grid = new javafx.scene.layout.GridPane();
        grid.setHgap(10); grid.setVgap(8);
        grid.addRow(0, new Label(I18n.t("sprint.name") + ":"), nameField);
        grid.addRow(1, new Label(I18n.t("sprint.goal") + ":"), goalField);
        grid.addRow(2, new Label(I18n.t("sprint.startDate") + ":"), startField);
        grid.addRow(3, new Label(I18n.t("sprint.endDate") + ":"), endField);
        javafx.scene.layout.GridPane.setHgrow(nameField, Priority.ALWAYS);
        javafx.scene.layout.GridPane.setHgrow(goalField, Priority.ALWAYS);

        var dialog = new Dialog<ButtonType>();
        dialog.setTitle(I18n.t("sprint.create"));
        dialog.initOwner(router.stage());
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(bt -> {
            if (bt != ButtonType.OK) return;
            String name = nameField.getText().trim();
            if (name.isEmpty()) { Dialogs.error(I18n.t("common.error"), I18n.t("sprint.name.required")); return; }
            var req = new CreateSprintRequest(name,
                    goalField.getText().isBlank() ? null : goalField.getText().trim(),
                    startField.getValue(), endField.getValue());
            FxAsync.run(
                    () -> services.sprintApi().createSprint(selected.id(), req),
                    v -> {
                        loadSprints(selected.id());
                        Dialogs.info(I18n.t("common.info"), I18n.t("sprint.created"));
                    },
                    err -> Dialogs.error(I18n.t("common.error"), I18n.t("sprint.createError", err.getMessage())));
        });
    }

    private void doEdit(SprintResponse s) {
        var nameField = new TextField(s.name());
        var goalField = new TextField(s.goal() != null ? s.goal() : "");
        var startField = new DatePicker(s.startDate());
        var endField   = new DatePicker(s.endDate());

        var grid = new javafx.scene.layout.GridPane();
        grid.setHgap(10); grid.setVgap(8);
        grid.addRow(0, new Label(I18n.t("sprint.name") + ":"), nameField);
        grid.addRow(1, new Label(I18n.t("sprint.goal") + ":"), goalField);
        grid.addRow(2, new Label(I18n.t("sprint.startDate") + ":"), startField);
        grid.addRow(3, new Label(I18n.t("sprint.endDate") + ":"), endField);
        javafx.scene.layout.GridPane.setHgrow(nameField, Priority.ALWAYS);
        javafx.scene.layout.GridPane.setHgrow(goalField, Priority.ALWAYS);

        var dialog = new Dialog<ButtonType>();
        dialog.setTitle(I18n.t("sprint.edit"));
        dialog.initOwner(router.stage());
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(bt -> {
            if (bt != ButtonType.OK) return;
            String name = nameField.getText().trim();
            if (name.isEmpty()) { Dialogs.error(I18n.t("common.error"), I18n.t("sprint.name.required")); return; }
            var req = new UpdateSprintRequest(name,
                    goalField.getText().isBlank() ? null : goalField.getText().trim(),
                    startField.getValue(), endField.getValue());
            FxAsync.run(
                    () -> services.sprintApi().updateSprint(s.id(), req),
                    v -> loadSprints(s.boardId()),
                    err -> Dialogs.error(I18n.t("common.error"), I18n.t("sprint.saveError", err.getMessage())));
        });
    }

    private void doStart(UUID sprintId, UUID boardId) {
        FxAsync.run(
                () -> services.sprintApi().startSprint(sprintId),
                v -> {
                    loadData();
                    Dialogs.info(I18n.t("common.info"), I18n.t("sprint.created"));
                },
                err -> Dialogs.error(I18n.t("common.error"), I18n.t("sprint.startError", err.getMessage())));
    }

    private void doComplete(SprintResponse s) {
        var confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(I18n.t("sprint.complete"));
        confirm.setHeaderText(I18n.t("sprint.complete.confirm.header"));
        confirm.setContentText(I18n.t("sprint.complete.confirm.content"));
        confirm.initOwner(router.stage());
        confirm.showAndWait().ifPresent(bt -> {
            if (bt != ButtonType.OK) return;
            FxAsync.run(
                    () -> services.sprintApi().completeSprint(s.id()),
                    resp -> {
                        Dialogs.info(I18n.t("sprint.complete.done.header"),
                                I18n.t("sprint.complete.done", resp.completedSprint().name()));
                        loadData();
                    },
                    err -> Dialogs.error(I18n.t("common.error"), I18n.t("sprint.completeError", err.getMessage())));
        });
    }

    private void doDelete(UUID sprintId, String name, UUID boardId) {
        var confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(I18n.t("sprint.delete"));
        confirm.setHeaderText(I18n.t("sprint.delete.confirm.header"));
        confirm.setContentText(I18n.t("sprint.delete.confirm.content", name));
        confirm.initOwner(router.stage());
        confirm.showAndWait().ifPresent(bt -> {
            if (bt != ButtonType.OK) return;
            FxAsync.run(
                    () -> { services.sprintApi().deleteSprint(sprintId); return null; },
                    v -> loadSprints(boardId),
                    err -> Dialogs.error(I18n.t("common.error"), I18n.t("sprint.deleteError", err.getMessage())));
        });
    }

    private HBox statChip(String value, String label) {
        var val = new Label(value);
        val.getStyleClass().add("stat-chip-value");
        var lbl = new Label(label);
        lbl.getStyleClass().add("stat-chip-label");
        var box = new HBox(3, val, lbl);
        box.getStyleClass().add("stat-chip");
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }

    private String formatDates(SprintResponse s) {
        if (s.startDate() == null && s.endDate() == null) return "";
        if (s.startDate() != null && s.endDate() != null)
            return s.startDate().format(DATE_FMT) + " — " + s.endDate().format(DATE_FMT);
        if (s.startDate() != null) return I18n.t("sprint.from") + " " + s.startDate().format(DATE_FMT);
        return I18n.t("sprint.until") + " " + s.endDate().format(DATE_FMT);
    }
}
