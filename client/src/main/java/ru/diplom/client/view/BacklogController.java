package ru.diplom.client.view;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import ru.diplom.client.api.AuthExpiredException;
import ru.diplom.client.model.board.BoardResponse;
import ru.diplom.client.model.card.CardResponse;
import ru.diplom.client.model.card.UpdateCardRequest;
import ru.diplom.client.model.column.ColumnResponse;
import ru.diplom.client.model.sprint.SprintResponse;
import ru.diplom.client.model.sprint.SprintStatus;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

import java.util.List;
import java.util.UUID;

public class BacklogController {

    private final SceneRouter router;
    private final Services services;

    @FXML private VBox sidebarPlaceholder;
    @FXML private ComboBox<BoardResponse> boardCombo;
    @FXML private HBox statsRow;
    @FXML private VBox backlogBox;
    @FXML private Label statusLabel;
    @FXML private Label emptyLabel;
    @FXML private Button refreshBtn;
    @FXML private Button addCardBtn;

    public BacklogController(SceneRouter router, Services services) {
        this.router = router;
        this.services = services;
    }

    @FXML
    public void initialize() {
        var sidebar = Sidebar.build(router, services, Sidebar.Page.BACKLOG);
        sidebarPlaceholder.getChildren().setAll(sidebar);
        VBox.setVgrow(sidebar, Priority.ALWAYS);

        boardCombo.setCellFactory(lv -> boardCell());
        boardCombo.setButtonCell(boardCell());
        boardCombo.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, nv) -> { if (nv != null) loadBacklog(nv.id()); });

        loadBoards();
    }

    private ListCell<BoardResponse> boardCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(BoardResponse b, boolean empty) {
                super.updateItem(b, empty);
                setText(empty || b == null ? null : b.name());
            }
        };
    }

    private void loadBoards() {
        statusLabel.setText(I18n.t("common.loading"));
        FxAsync.run(
                () -> services.boardApi().getBoards(),
                boards -> {
                    statusLabel.setText("");
                    boardCombo.getItems().setAll(boards);
                    if (!boards.isEmpty()) boardCombo.getSelectionModel().selectFirst();
                },
                err -> {
                    if (err instanceof AuthExpiredException) { services.session().clear(); router.showLogin(); return; }
                    statusLabel.setText(I18n.t("boards.loadError", err.getMessage()));
                });
    }

    @FXML
    private void onRefresh() {
        var selected = boardCombo.getSelectionModel().getSelectedItem();
        if (selected != null) loadBacklog(selected.id());
    }

    @FXML
    private void onAddCard() {
        var board = boardCombo.getSelectionModel().getSelectedItem();
        if (board == null) return;

        FxAsync.run(
                () -> services.boardApi().getDetail(board.id()).columns(),
                columns -> showAddCardDialog(columns, board.id()),
                err -> {
                    if (err instanceof AuthExpiredException) { services.session().clear(); router.showLogin(); return; }
                    Dialogs.error(I18n.t("common.error"), err.getMessage());
                });
    }

    private void showAddCardDialog(List<ColumnResponse> columns, UUID boardId) {
        if (columns == null || columns.isEmpty()) {
            Dialogs.info(I18n.t("common.info"), I18n.t("backlog.addCard.noColumns"));
            return;
        }

        var columnCombo = new ComboBox<ColumnResponse>();
        columnCombo.getItems().addAll(columns);
        columnCombo.setCellFactory(lv -> new ListCell<>() {
            @Override protected void updateItem(ColumnResponse c, boolean empty) {
                super.updateItem(c, empty);
                setText(empty || c == null ? null : c.name());
            }
        });
        columnCombo.setButtonCell(columnCombo.getCellFactory().call(null));
        columnCombo.getSelectionModel().selectFirst();
        columnCombo.setPrefWidth(280);

        var titleField = new TextField();
        titleField.setPromptText(I18n.t("card.create.placeholder"));
        titleField.setPrefWidth(280);

        var grid = new javafx.scene.layout.GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.add(new Label(I18n.t("backlog.addCard.selectColumn")), 0, 0);
        grid.add(columnCombo, 1, 0);
        grid.add(new Label(I18n.t("backlog.addCard.titleLabel")), 0, 1);
        grid.add(titleField, 1, 1);

        var dialog = new Dialog<ButtonType>();
        dialog.setTitle(I18n.t("backlog.addCard.title"));
        dialog.initOwner(router.stage());
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(bt -> {
            if (bt != ButtonType.OK) return;
            var title = titleField.getText().trim();
            if (title.isEmpty()) return;
            var col = columnCombo.getSelectionModel().getSelectedItem();
            if (col == null) return;
            FxAsync.run(
                    () -> services.cardApi().createInBacklog(col.id(), title),
                    created -> loadBacklog(boardId),
                    err -> Dialogs.error(I18n.t("common.error"), I18n.t("card.create.error", err.getMessage())));
        });
    }

    private void loadBacklog(UUID boardId) {
        backlogBox.getChildren().clear();
        statsRow.getChildren().clear();
        statusLabel.setText(I18n.t("common.loading"));
        FxAsync.run(
                () -> {
                    var cards = services.sprintApi().getBacklog(boardId);
                    var sprints = services.sprintApi().getSprints(boardId);
                    return new Object[]{cards, sprints};
                },
                result -> {
                    @SuppressWarnings("unchecked")
                    var cards = (List<CardResponse>) result[0];
                    @SuppressWarnings("unchecked")
                    var sprints = (List<SprintResponse>) result[1];
                    renderBacklog(cards, sprints, boardId);
                },
                err -> {
                    if (err instanceof AuthExpiredException) { services.session().clear(); router.showLogin(); return; }
                    statusLabel.setText(I18n.t("backlog.loadError", err.getMessage()));
                });
    }

    private void renderBacklog(List<CardResponse> cards, List<SprintResponse> sprints, UUID boardId) {
        statusLabel.setText("");
        boolean empty = cards.isEmpty();
        emptyLabel.setVisible(empty);
        emptyLabel.setManaged(empty);

        // Stats
        int totalSp = cards.stream().mapToInt(c -> c.storyPoints() != null ? c.storyPoints() : 0).sum();
        var countChip = statChip(I18n.t("backlog.stat.items"), String.valueOf(cards.size()));
        var spChip    = statChip(I18n.t("sprint.stat.points"), totalSp + " SP");
        statsRow.getChildren().setAll(countChip, spChip);
        statsRow.setVisible(true); statsRow.setManaged(true);

        // Active/planning sprints for "add to sprint" combo
        var activeSprints = sprints.stream()
                .filter(s -> s.status() != SprintStatus.COMPLETED)
                .toList();

        for (CardResponse card : cards) {
            backlogBox.getChildren().add(buildBacklogRow(card, activeSprints, boardId));
        }
    }

    private HBox buildBacklogRow(CardResponse card, List<SprintResponse> sprints, UUID boardId) {
        var titleLabel = new Label(card.title());
        titleLabel.getStyleClass().add("backlog-card-title");
        titleLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(titleLabel, Priority.ALWAYS);

        var priorityBadge = new Label(I18n.t("board.priority." + card.priority().name()));
        priorityBadge.getStyleClass().addAll("priority-badge", "priority-" + card.priority().name().toLowerCase());

        var spLabel = new Label(card.storyPoints() != null ? card.storyPoints() + " SP" : "— SP");
        spLabel.getStyleClass().add("hint");

        // Story points edit button
        var editSpBtn = new Button("✏");
        editSpBtn.getStyleClass().add("icon-btn");
        editSpBtn.setTooltip(new Tooltip(I18n.t("card.storyPoints.edit")));
        editSpBtn.setOnAction(e -> {
            e.consume();
            editStoryPoints(card, boardId);
        });

        var rightBox = new HBox(8, spLabel, editSpBtn);
        rightBox.setAlignment(Pos.CENTER_RIGHT);

        // Add to sprint
        if (!sprints.isEmpty()) {
            var sprintCombo = new ComboBox<SprintResponse>();
            sprintCombo.getItems().addAll(sprints);
            sprintCombo.setCellFactory(lv -> sprintCell());
            sprintCombo.setButtonCell(sprintCell());
            sprintCombo.setPromptText(I18n.t("backlog.addToSprint"));
            sprintCombo.setPrefWidth(180);
            sprintCombo.getSelectionModel().selectedItemProperty().addListener((obs, old, nv) -> {
                if (nv != null) addToSprint(card, nv, boardId);
            });
            sprintCombo.setOnMouseClicked(javafx.event.Event::consume);
            rightBox.getChildren().add(sprintCombo);
        }

        var row = new HBox(12, titleLabel, priorityBadge, rightBox);
        row.getStyleClass().add("backlog-row");
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 14, 10, 14));
        row.setCursor(Cursor.HAND);
        row.setOnMouseClicked(e -> router.showCardPage(card.id(), boardId, () -> router.showBacklog()));
        return row;
    }

    private void editStoryPoints(CardResponse card, UUID boardId) {
        var field = new TextField(card.storyPoints() != null ? String.valueOf(card.storyPoints()) : "");
        field.setPromptText("1, 2, 3, 5, 8, 13…");

        var dialog = new Dialog<ButtonType>();
        dialog.setTitle(I18n.t("card.storyPoints.edit"));
        dialog.setHeaderText(I18n.t("card.storyPoints.edit") + ": " + card.title());
        dialog.initOwner(router.stage());
        dialog.getDialogPane().setContent(field);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.showAndWait().ifPresent(bt -> {
            if (bt != ButtonType.OK) return;
            int sp;
            try {
                sp = Integer.parseInt(field.getText().trim());
                if (sp <= 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                Dialogs.error(I18n.t("common.error"), I18n.t("card.storyPoints.invalid"));
                return;
            }
            var req = new UpdateCardRequest(null, null, null, null, null, null, card.version(), sp, null);
            FxAsync.run(
                    () -> services.cardApi().update(card.id(), req),
                    updated -> loadBacklog(boardId),
                    err -> Dialogs.error(I18n.t("common.error"), I18n.t("card.saveError", err.getMessage())));
        });
    }

    private void addToSprint(CardResponse card, SprintResponse sprint, UUID boardId) {
        var req = new UpdateCardRequest(null, null, null, null, null, null, card.version(), null, sprint.id());
        FxAsync.run(
                () -> services.cardApi().update(card.id(), req),
                updated -> loadBacklog(boardId),
                err -> Dialogs.error(I18n.t("common.error"), I18n.t("sprint.addCardError", err.getMessage())));
    }

    private ListCell<SprintResponse> sprintCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(SprintResponse s, boolean empty) {
                super.updateItem(s, empty);
                if (empty || s == null) { setText(null); return; }
                String badge = s.status() == SprintStatus.ACTIVE ? " ▶" : "";
                setText(s.name() + badge);
            }
        };
    }

    private HBox statChip(String label, String value) {
        var lbl = new Label(label);
        lbl.getStyleClass().add("stat-chip-label");
        var val = new Label(value);
        val.getStyleClass().add("stat-chip-value");
        var box = new HBox(4, lbl, val);
        box.getStyleClass().add("stat-chip");
        box.setAlignment(Pos.CENTER_LEFT);
        return box;
    }
}
