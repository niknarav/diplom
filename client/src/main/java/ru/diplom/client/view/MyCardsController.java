package ru.diplom.client.view;

import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.DataFormat;
import javafx.scene.input.MouseButton;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import ru.diplom.client.view.Sidebar;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.api.AuthExpiredException;
import ru.diplom.client.model.card.AssignedCardResponse;
import ru.diplom.client.model.card.CardResponse;
import ru.diplom.client.model.column.ColumnResponse;
import ru.diplom.client.model.label.LabelResponse;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Личная доска «Мои задачи».
 *
 * Показывает ВСЕ колонки досок, в которых текущий пользователь
 * является исполнителем хотя бы одной задачи. Внутри каждой колонки
 * отображаются только задачи, назначенные текущему пользователю.
 * Поддерживает drag-and-drop между колонками (перемещение сохраняется
 * на сервере и отражается на исходной доске).
 */
public class MyCardsController {

    private static final Logger log = LoggerFactory.getLogger(MyCardsController.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DataFormat CARD_ID_FORMAT = getOrCreateFormat("application/x-kanban-card-id");

    private final SceneRouter router;
    private final Services services;

    @FXML private VBox sidebarPlaceholder;
    @FXML private Button refreshButton;
    @FXML private Label titleLabel;
    @FXML private Label statusLabel;
    @FXML private HBox columnsBox;
    @FXML private Label emptyLabel;

    public MyCardsController(SceneRouter router, Services services) {
        this.router = router;
        this.services = services;
    }

    @FXML
    public void initialize() {
        sidebarPlaceholder.getChildren().setAll(Sidebar.build(router, services, Sidebar.Page.MY_CARDS));

        var user = services.session().user();
        titleLabel.setText(I18n.t("mycards.title")
                + (user != null ? " — " + (user.displayName() != null ? user.displayName() : user.username()) : ""));
        emptyLabel.setVisible(false);
        emptyLabel.setManaged(false);
        loadCards();
    }

    @FXML
    private void onRefresh() {
        loadCards();
    }

    // ── Данные ──────────────────────────────────────────────────────────────

    /** Колонка с полным списком карточек (для позиционирования) и отфильтрованным (для отображения). */
    private record ColumnData(UUID id, String name, double position,
                              List<CardResponse> allCards, List<CardResponse> myCards) {}

    /** Доска со списком всех колонок. */
    private record BoardData(UUID boardId, String boardName, List<ColumnData> columns) {}

    private void loadCards() {
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(this::fetchAllData, this::render, this::handleError);
    }

    private List<BoardData> fetchAllData() {
        var assigned = services.cardApi().getMyAssignedCards();
        if (assigned == null || assigned.isEmpty()) return List.of();

        // Уникальные доски в порядке первого упоминания
        var boardIds = assigned.stream()
                .map(AssignedCardResponse::boardId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        // ID задач текущего пользователя по доскам
        Map<UUID, Set<UUID>> myCardIdsByBoard = assigned.stream()
                .filter(a -> a.boardId() != null && a.card() != null)
                .collect(Collectors.groupingBy(
                        AssignedCardResponse::boardId,
                        Collectors.mapping(a -> a.card().id(), Collectors.toSet())));

        var result = new ArrayList<BoardData>(boardIds.size());
        for (var boardId : boardIds) {
            try {
                var detail = services.boardApi().getDetail(boardId);
                var cols = detail.columns() == null ? List.<ColumnResponse>of() : detail.columns();
                var myIds = myCardIdsByBoard.getOrDefault(boardId, Set.of());

                var columnData = cols.stream()
                        .sorted(Comparator.comparingDouble(ColumnResponse::position))
                        .map(col -> {
                            var all = (col.cards() == null ? List.<CardResponse>of() : col.cards())
                                    .stream()
                                    .sorted(Comparator.comparingDouble(CardResponse::position))
                                    .toList();
                            var mine = all.stream()
                                    .filter(c -> myIds.contains(c.id()))
                                    .toList();
                            return new ColumnData(col.id(), col.name(), col.position(), all, mine);
                        })
                        .toList();

                result.add(new BoardData(boardId, detail.name() == null ? "" : detail.name(), columnData));
            } catch (RuntimeException e) {
                log.warn("Не удалось загрузить доску {}: {}", boardId, e.getMessage());
            }
        }
        return result;
    }

    // ── Отрисовка ───────────────────────────────────────────────────────────

    private void render(List<BoardData> boards) {
        columnsBox.getChildren().clear();

        if (boards.isEmpty()) {
            emptyLabel.setVisible(true);
            emptyLabel.setManaged(true);
            setBusy(false, "");
            return;
        }
        emptyLabel.setVisible(false);
        emptyLabel.setManaged(false);

        for (var board : boards) {
            for (var col : board.columns()) {
                columnsBox.getChildren().add(buildColumn(board, col));
            }
        }
        setBusy(false, "");
    }

    private VBox buildColumn(BoardData board, ColumnData col) {
        var title = new Label(col.name() == null ? "—" : col.name());
        title.getStyleClass().add("column-title");
        var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        var count = new Label(String.valueOf(col.myCards().size()));
        count.getStyleClass().add("column-count");
        var header = new HBox(8, title, spacer, count);
        header.setAlignment(Pos.CENTER_LEFT);

        var boardLabel = new Label(board.boardName());
        boardLabel.getStyleClass().addAll("hint", "column-board-name");

        var cardsBox = new VBox(6);
        cardsBox.getStyleClass().add("cards-box");
        cardsBox.setMinHeight(40);

        if (col.myCards().isEmpty()) {
            var placeholder = new Label(I18n.t("board.cards.empty"));
            placeholder.getStyleClass().add("hint");
            cardsBox.getChildren().add(placeholder);
        } else {
            for (int i = 0; i < col.myCards().size(); i++) {
                cardsBox.getChildren().add(buildCardNode(board, col, i));
            }
        }

        installColumnDropTarget(cardsBox, col);

        var cardsScroll = new ScrollPane(cardsBox);
        cardsScroll.setFitToWidth(true);
        cardsScroll.getStyleClass().add("cards-scroll");
        cardsScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        VBox.setVgrow(cardsScroll, Priority.ALWAYS);

        var column = new VBox(6, header, boardLabel, cardsScroll);
        column.getStyleClass().add("column");
        column.setPadding(new Insets(10));
        column.setMinWidth(260);
        column.setPrefWidth(280);
        column.setMaxWidth(320);
        return column;
    }

    private Node buildCardNode(BoardData board, ColumnData col, int index) {
        var c = col.myCards().get(index);

        var title = new Label(c.title());
        title.getStyleClass().add("card-title");
        title.setWrapText(true);
        HBox.setHgrow(title, Priority.ALWAYS);

        // Меню смены статуса (перемещение в другую колонку)
        var statusMenu = buildStatusMenu(board, col, c.id());

        var cardHeader = new HBox(6, title, statusMenu);
        cardHeader.setAlignment(Pos.TOP_LEFT);

        var metaBox = new HBox(6);
        metaBox.setAlignment(Pos.CENTER_LEFT);
        metaBox.getChildren().add(priorityBadge(c.priority()));
        if (c.dueDate() != null) {
            var due = new Label(c.dueDate().format(DATE_FMT));
            due.getStyleClass().add("due-date");
            metaBox.getChildren().add(due);
        }
        if (c.commentCount() > 0) {
            var cm = new Label("💬 " + c.commentCount());
            cm.getStyleClass().add("hint");
            metaBox.getChildren().add(cm);
        }

        var labelsBox = new FlowPane(4, 4);
        if (c.labels() != null) {
            for (LabelResponse l : c.labels()) {
                labelsBox.getChildren().add(labelChip(l));
            }
        }

        var box = new VBox(4, cardHeader);
        if (!labelsBox.getChildren().isEmpty()) box.getChildren().add(labelsBox);
        box.getChildren().add(metaBox);
        box.getStyleClass().add("card");
        box.setPadding(new Insets(8));

        // Двойной клик → детали
        box.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && e.getClickCount() == 2) {
                CardDetailController.open(router, services, board.boardId(), c.id(),
                        changed -> { if (changed) loadCards(); });
            }
        });

        // DnD: источник
        box.setOnDragDetected(e -> {
            var db = box.startDragAndDrop(TransferMode.MOVE);
            var content = new ClipboardContent();
            content.put(CARD_ID_FORMAT, c.id().toString());
            db.setContent(content);
            box.getStyleClass().add("card-dragging");
            e.consume();
        });
        box.setOnDragDone(e -> {
            box.getStyleClass().remove("card-dragging");
            e.consume();
        });

        // DnD: цель — вставка до (верхняя половина) / после (нижняя)
        box.setOnDragOver(e -> {
            if (e.getDragboard().hasContent(CARD_ID_FORMAT)) {
                e.acceptTransferModes(TransferMode.MOVE);
                boolean before = e.getY() < box.getHeight() / 2.0;
                box.getStyleClass().removeAll("drop-before", "drop-after");
                box.getStyleClass().add(before ? "drop-before" : "drop-after");
            }
            e.consume();
        });
        box.setOnDragExited(e -> {
            box.getStyleClass().removeAll("drop-before", "drop-after");
            e.consume();
        });
        box.setOnDragDropped(e -> {
            var db = e.getDragboard();
            box.getStyleClass().removeAll("drop-before", "drop-after");
            if (db.hasContent(CARD_ID_FORMAT)) {
                UUID draggedId;
                try {
                    draggedId = UUID.fromString((String) db.getContent(CARD_ID_FORMAT));
                } catch (RuntimeException ex) {
                    e.setDropCompleted(false);
                    e.consume();
                    return;
                }
                if (!Objects.equals(draggedId, c.id())) {
                    boolean before = e.getY() < box.getHeight() / 2.0;
                    double pos = computePositionNear(col.allCards(), c.id(), before, draggedId);
                    moveCard(draggedId, col.id(), pos);
                }
                e.setDropCompleted(true);
            } else {
                e.setDropCompleted(false);
            }
            e.consume();
        });

        return box;
    }

    /**
     * Строит MenuButton «⇄» со списком всех колонок доски.
     * Текущая колонка помечена галочкой и отключена.
     * Клик по другой колонке перемещает задачу в её конец.
     */
    private MenuButton buildStatusMenu(BoardData board, ColumnData currentCol, UUID cardId) {
        var menu = new MenuButton("⇄");
        menu.getStyleClass().add("card-status-menu");

        for (var targetCol : board.columns()) {
            var item = new MenuItem(targetCol.name() == null ? "—" : targetCol.name());
            if (Objects.equals(targetCol.id(), currentCol.id())) {
                item.setText("✓  " + item.getText());
                item.setDisable(true);
            } else {
                final var tc = targetCol;
                item.setOnAction(e -> {
                    var all = tc.allCards();
                    double pos = all.isEmpty() ? 1024.0 : all.get(all.size() - 1).position() + 1024.0;
                    moveCard(cardId, tc.id(), pos);
                });
            }
            menu.getItems().add(item);
        }
        return menu;
    }

    private void installColumnDropTarget(VBox cardsBox, ColumnData col) {
        cardsBox.setOnDragOver(e -> {
            if (e.getDragboard().hasContent(CARD_ID_FORMAT)) {
                e.acceptTransferModes(TransferMode.MOVE);
                cardsBox.getStyleClass().add("drop-target");
            }
            e.consume();
        });
        cardsBox.setOnDragExited(e -> {
            cardsBox.getStyleClass().remove("drop-target");
            e.consume();
        });
        cardsBox.setOnDragDropped(e -> {
            var db = e.getDragboard();
            cardsBox.getStyleClass().remove("drop-target");
            if (db.hasContent(CARD_ID_FORMAT)) {
                UUID draggedId;
                try {
                    draggedId = UUID.fromString((String) db.getContent(CARD_ID_FORMAT));
                } catch (RuntimeException ex) {
                    e.setDropCompleted(false);
                    e.consume();
                    return;
                }
                var all = col.allCards();
                // Позиция после последней карточки в колонке
                double pos = all.isEmpty() ? 1024.0 : all.get(all.size() - 1).position() + 1024.0;
                boolean alreadyLast = !all.isEmpty()
                        && Objects.equals(all.get(all.size() - 1).id(), draggedId);
                if (!alreadyLast) {
                    moveCard(draggedId, col.id(), pos);
                }
                e.setDropCompleted(true);
            } else {
                e.setDropCompleted(false);
            }
            e.consume();
        });
    }

    /**
     * Вычисляет позицию вставки рядом с карточкой {@code targetId}.
     * Использует полный список карточек колонки, чтобы не конфликтовать
     * с карточками других пользователей, которые не показаны в UI.
     */
    private double computePositionNear(List<CardResponse> all, UUID targetId,
                                       boolean before, UUID draggedId) {
        int targetIdx = -1;
        for (int i = 0; i < all.size(); i++) {
            if (Objects.equals(all.get(i).id(), targetId)) { targetIdx = i; break; }
        }
        if (targetIdx < 0) return 1024.0;

        int insertAt = before ? targetIdx : targetIdx + 1;

        CardResponse left = null;
        for (int i = insertAt - 1; i >= 0; i--) {
            if (!Objects.equals(all.get(i).id(), draggedId)) { left = all.get(i); break; }
        }
        CardResponse right = null;
        for (int i = insertAt; i < all.size(); i++) {
            if (!Objects.equals(all.get(i).id(), draggedId)) { right = all.get(i); break; }
        }
        if (left == null && right == null) return 1024.0;
        if (left == null) return right.position() - 1024.0;
        if (right == null) return left.position() + 1024.0;
        return (left.position() + right.position()) / 2.0;
    }

    private void moveCard(UUID cardId, UUID targetColumnId, double targetPosition) {
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.cardApi().move(cardId, targetColumnId, targetPosition),
                updated -> loadCards(),
                err -> {
                    setBusy(false, "");
                    if (err instanceof AuthExpiredException) {
                        services.session().clear();
                        router.showLogin();
                        return;
                    }
                    Dialogs.error(I18n.t("common.error"),
                            I18n.t("card.saveError", errorMessage(err)));
                    loadCards();
                });
    }

    // ── Helpers ──────────────────────────────────────────────────────────────

    private Label priorityBadge(ru.diplom.client.model.Priority p) {
        var label = new Label();
        if (p == null) {
            label.setText(I18n.t("board.priority.MEDIUM"));
            label.getStyleClass().addAll("priority-badge", "priority-MEDIUM");
        } else {
            label.setText(I18n.t("board.priority." + p.name()));
            label.getStyleClass().addAll("priority-badge", "priority-" + p.name());
        }
        return label;
    }

    private Label labelChip(LabelResponse l) {
        var chip = new Label(l.name());
        chip.getStyleClass().add("label-chip");
        if (l.color() != null && !l.color().isBlank()) {
            chip.setStyle("-fx-background-color:" + l.color() + "; -fx-text-fill: white;");
        }
        return chip;
    }

    private void setBusy(boolean busy, String message) {
        refreshButton.setDisable(busy);
        statusLabel.setText(message == null ? "" : message);
    }

    private void handleError(Throwable err) {
        log.warn("Ошибка загрузки моих задач", err);
        setBusy(false, "");
        if (err instanceof AuthExpiredException) {
            services.session().clear();
            router.showLogin();
            return;
        }
        Dialogs.error(I18n.t("common.error"), I18n.t("mycards.loadError", errorMessage(err)));
    }

    private static String errorMessage(Throwable err) {
        if (err instanceof ApiException api && api.problem() != null && api.problem().detail() != null) {
            return api.problem().detail();
        }
        return err.getMessage() == null ? err.getClass().getSimpleName() : err.getMessage();
    }

    private static DataFormat getOrCreateFormat(String mime) {
        var existing = DataFormat.lookupMimeType(mime);
        return existing != null ? existing : new DataFormat(mime);
    }
}
