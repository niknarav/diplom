package ru.diplom.client.view;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.Region;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.api.AuthExpiredException;
import ru.diplom.client.model.board.BoardResponse;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

import java.util.Optional;

public class BoardsListController {

    private static final Logger log = LoggerFactory.getLogger(BoardsListController.class);

    private final SceneRouter router;
    private final Services services;

    private final ObservableList<BoardResponse> items = FXCollections.observableArrayList();

    @FXML private Label titleLabel;
    @FXML private Button createButton;
    @FXML private Button renameButton;
    @FXML private Button deleteButton;
    @FXML private Button openButton;
    @FXML private Button refreshButton;
    @FXML private Button inquiryButton;
    @FXML private Button ticketsButton;
    @FXML private Button adminButton;
    @FXML private Button myCardsButton;
    @FXML private Button logoutButton;
    @FXML private ListView<BoardResponse> boardsList;
    @FXML private Label statusLabel;
    @FXML private Label emptyLabel;

    public BoardsListController(SceneRouter router, Services services) {
        this.router = router;
        this.services = services;
    }

    @FXML
    public void initialize() {
        var user = services.session().user();
        titleLabel.setText(I18n.t("boards.title")
                + (user != null ? " — " + (user.displayName() != null ? user.displayName() : user.username()) : ""));

        boolean admin = services.session().isAdmin();
        adminButton.setVisible(admin);
        adminButton.setManaged(admin);
        ticketsButton.setVisible(admin);
        ticketsButton.setManaged(admin);
        myCardsButton.setVisible(!admin);
        myCardsButton.setManaged(!admin);

        boardsList.setItems(items);
        boardsList.setCellFactory(lv -> new BoardCell());
        boardsList.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2 && boardsList.getSelectionModel().getSelectedItem() != null) {
                onOpen();
            }
        });
        boardsList.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, sel) -> updateButtons(sel));
        updateButtons(null);

        reload();
    }

    private void updateButtons(BoardResponse selected) {
        boolean any = selected != null;
        renameButton.setDisable(!any);
        deleteButton.setDisable(!any);
        openButton.setDisable(!any);
    }

    private void setBusy(boolean busy, String message) {
        createButton.setDisable(busy);
        refreshButton.setDisable(busy);
        logoutButton.setDisable(busy);
        if (busy) {
            renameButton.setDisable(true);
            deleteButton.setDisable(true);
            openButton.setDisable(true);
        } else {
            updateButtons(boardsList.getSelectionModel().getSelectedItem());
        }
        statusLabel.setText(message == null ? "" : message);
    }

    private void reload() {
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> services.boardApi().getBoards(),
                list -> {
                    items.setAll(list);
                    emptyLabel.setVisible(list.isEmpty());
                    emptyLabel.setManaged(list.isEmpty());
                    setBusy(false, "");
                },
                err -> {
                    setBusy(false, "");
                    handleError(err, I18n.t("boards.loadError", errorMessage(err)));
                });
    }

    @FXML
    private void onRefresh() {
        reload();
    }

    @FXML
    private void onCreate() {
        BoardFormDialog.showCreate().ifPresent(result -> {
            setBusy(true, I18n.t("common.loading"));
            FxAsync.run(
                    () -> services.boardApi().create(result.name(), result.description()),
                    created -> {
                        items.add(created);
                        boardsList.getSelectionModel().select(created);
                        emptyLabel.setVisible(false);
                        emptyLabel.setManaged(false);
                        setBusy(false, "");
                        Dialogs.info(I18n.t("common.info"), I18n.t("boards.created"));
                    },
                    err -> {
                        setBusy(false, "");
                        handleError(err, I18n.t("boards.saveError", errorMessage(err)));
                    });
        });
    }

    @FXML
    private void onRename() {
        var sel = boardsList.getSelectionModel().getSelectedItem();
        if (sel == null) { Dialogs.info(null, I18n.t("boards.noSelection")); return; }
        BoardFormDialog.showEdit(sel.name(), sel.description()).ifPresent(result -> {
            setBusy(true, I18n.t("common.loading"));
            FxAsync.run(
                    () -> services.boardApi().update(sel.id(), result.name(), result.description()),
                    updated -> {
                        int idx = items.indexOf(sel);
                        if (idx >= 0) items.set(idx, updated);
                        boardsList.getSelectionModel().select(updated);
                        setBusy(false, "");
                    },
                    err -> {
                        setBusy(false, "");
                        handleError(err, I18n.t("boards.saveError", errorMessage(err)));
                    });
        });
    }

    @FXML
    private void onDelete() {
        var sel = boardsList.getSelectionModel().getSelectedItem();
        if (sel == null) { Dialogs.info(null, I18n.t("boards.noSelection")); return; }

        var confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(I18n.t("common.warning"));
        confirm.setHeaderText(I18n.t("boards.deleteConfirm.header"));
        confirm.setContentText(I18n.t("boards.deleteConfirm.content", sel.name()));
        Dialogs.applyStyle(confirm);
        Optional<ButtonType> answer = confirm.showAndWait();
        if (answer.isEmpty() || answer.get() != ButtonType.OK) return;

        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(
                () -> { services.boardApi().delete(sel.id()); return null; },
                ignored -> {
                    items.remove(sel);
                    emptyLabel.setVisible(items.isEmpty());
                    emptyLabel.setManaged(items.isEmpty());
                    setBusy(false, "");
                },
                err -> {
                    setBusy(false, "");
                    handleError(err, I18n.t("boards.deleteError", errorMessage(err)));
                });
    }

    @FXML
    private void onOpen() {
        var sel = boardsList.getSelectionModel().getSelectedItem();
        if (sel == null) { Dialogs.info(null, I18n.t("boards.noSelection")); return; }
        router.showBoard(sel.id());
    }

    @FXML
    private void onInquiry() {
        SubmitTicketDialog.openInquiry(router.stage(), services);
    }

    @FXML
    private void onAdmin() {
        router.showAdmin();
    }

    @FXML
    private void onTickets() {
        TicketsController.open(router.stage(), services);
    }

    @FXML
    private void onMyCards() {
        router.showMyCards();
    }

    @FXML
    private void onLogout() {
        var rt = services.session().refreshToken();
        setBusy(true, I18n.t("common.loading"));
        FxAsync.run(() -> {
            if (rt != null) {
                try { services.authApi().logout(rt); } catch (ApiException ignored) {}
            }
            return null;
        },
        ignored -> {
            services.session().clear();
            router.showLogin();
        },
        err -> {
            services.session().clear();
            router.showLogin();
        });
    }

    private void handleError(Throwable err, String fallbackMessage) {
        log.warn("Ошибка в списке досок", err);
        if (err instanceof AuthExpiredException) {
            services.session().clear();
            router.showLogin();
            Dialogs.warning(I18n.t("common.warning"), I18n.t("login.error.invalidCredentials"));
            return;
        }
        Dialogs.error(I18n.t("common.error"), fallbackMessage);
    }

    private static String errorMessage(Throwable err) {
        if (err instanceof ApiException api && api.problem() != null && api.problem().detail() != null) {
            return api.problem().detail();
        }
        return err.getMessage() == null ? err.getClass().getSimpleName() : err.getMessage();
    }

    /** Ячейка списка: название + описание + количество участников. */
    private static final class BoardCell extends ListCell<BoardResponse> {
        @Override
        protected void updateItem(BoardResponse item, boolean empty) {
            super.updateItem(item, empty);
            if (empty || item == null) {
                setText(null);
                setGraphic(null);
                return;
            }
            var title = new Label(item.name());
            title.getStyleClass().add("board-cell-title");
            var subtitle = new Label(
                    (item.description() == null || item.description().isBlank() ? "" : item.description() + "  ·  ")
                            + "Участников: " + (item.members() == null ? 0 : item.members().size()));
            subtitle.getStyleClass().add("hint");
            var box = new javafx.scene.layout.VBox(2, title, subtitle);
            box.setPadding(new javafx.geometry.Insets(6, 8, 6, 8));
            setText(null);
            setGraphic(box);
        }
    }
}
