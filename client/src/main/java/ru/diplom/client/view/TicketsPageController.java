package ru.diplom.client.view;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.api.AuthExpiredException;
import ru.diplom.client.model.UserRole;
import ru.diplom.client.model.ticket.ResolveTicketRequest;
import ru.diplom.client.model.ticket.TicketStatus;
import ru.diplom.client.model.ticket.TicketType;
import ru.diplom.client.model.ticket.UserTicketResponse;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public class TicketsPageController {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private final SceneRouter router;
    private final Services services;

    private final ObservableList<UserTicketResponse> pendingItems   = FXCollections.observableArrayList();
    private final ObservableList<UserTicketResponse> completedItems = FXCollections.observableArrayList();

    @FXML private VBox sidebarPlaceholder;
    @FXML private TabPane tabPane;
    @FXML private Tab activeTab;
    @FXML private Tab completedTab;
    @FXML private ListView<UserTicketResponse> pendingList;
    @FXML private ListView<UserTicketResponse> completedList;
    @FXML private Button viewButton;
    @FXML private Button resolveButton;
    @FXML private Button rejectButton;
    @FXML private Button refreshButton;
    @FXML private Label statusLabel;
    @FXML private Label selectionHintLabel;

    public TicketsPageController(SceneRouter router, Services services) {
        this.router = router;
        this.services = services;
    }

    @FXML
    public void initialize() {
        sidebarPlaceholder.getChildren().setAll(
                Sidebar.build(router, services, Sidebar.Page.TICKETS));

        // Pending list
        pendingList.setItems(pendingItems);
        pendingList.setCellFactory(lv -> new TicketCell(false));
        pendingList.setPlaceholder(emptyPlaceholder(I18n.t("ticket.admin.empty")));
        pendingList.getSelectionModel().selectedItemProperty().addListener((obs, old, sel) -> {
            updateButtons(sel);
            if (sel != null && sel.type() == TicketType.INQUIRY) {
                resolveButton.setText(I18n.t("ticket.admin.close"));
            } else {
                resolveButton.setText(I18n.t("ticket.admin.resolve"));
            }
        });

        // Completed list
        completedList.setItems(completedItems);
        completedList.setCellFactory(lv -> new TicketCell(true));
        completedList.setPlaceholder(emptyPlaceholder(I18n.t("ticket.admin.completedEmpty")));

        // Tab badge — update count labels
        tabPane.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, sel) -> updateTabBadges());

        updateButtons(null);
        reload();
    }

    // ── Data ──────────────────────────────────────────────────────────────────

    private void reload() {
        setBusy(true);

        FxAsync.run(
                () -> services.ticketApi().listPending(),
                list -> {
                    pendingItems.setAll(list);
                    updateTabBadges();
                    setBusy(false);
                },
                err -> {
                    setBusy(false);
                    handleError(err, I18n.t("ticket.admin.loadError", errorMessage(err)));
                });

        FxAsync.run(
                () -> services.ticketApi().listCompleted(),
                list -> {
                    completedItems.setAll(list);
                    updateTabBadges();
                },
                err -> { /* тихо: история может быть пустой */ });
    }

    private void updateTabBadges() {
        activeTab.setText(I18n.t("ticket.tab.active")
                + (pendingItems.isEmpty() ? "" : "  (" + pendingItems.size() + ")"));
        completedTab.setText(I18n.t("ticket.tab.completed")
                + (completedItems.isEmpty() ? "" : "  (" + completedItems.size() + ")"));
    }

    // ── Actions ───────────────────────────────────────────────────────────────

    @FXML
    private void onRefresh() {
        reload();
    }

    @FXML
    private void onResolve() {
        var ticket = pendingList.getSelectionModel().getSelectedItem();
        if (ticket == null) return;
        if (ticket.type() == TicketType.NEW_ACCOUNT) {
            resolveNewAccount(ticket);
        } else if (ticket.type() == TicketType.RESET_PASSWORD) {
            resolveResetPassword(ticket);
        } else {
            resolveInquiry(ticket);
        }
    }

    private void resolveNewAccount(UserTicketResponse ticket) {
        var passField    = new PasswordField();
        var emailField   = new TextField(ticket.contactInfo() != null ? ticket.contactInfo() : "");
        var displayField = new TextField(ticket.username());
        var roleBox      = new ChoiceBox<UserRole>();
        roleBox.getItems().setAll(UserRole.USER, UserRole.ADMIN);
        roleBox.setValue(UserRole.USER);
        roleBox.setConverter(new StringConverter<>() {
            @Override public String toString(UserRole r) {
                return r == null ? "" : I18n.t("admin.role." + r.name());
            }
            @Override public UserRole fromString(String s) { return null; }
        });

        var grid = new GridPane();
        grid.setHgap(8); grid.setVgap(8);
        var c0 = new ColumnConstraints(); c0.setMinWidth(110);
        c0.setHalignment(javafx.geometry.HPos.RIGHT);
        var c1 = new ColumnConstraints(); c1.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c0, c1);

        grid.add(new Label(I18n.t("admin.username")),    0, 0);
        grid.add(new Label(ticket.username()),            1, 0);
        grid.add(new Label(I18n.t("admin.email")),       0, 1);
        grid.add(emailField,                             1, 1);
        grid.add(new Label(I18n.t("admin.displayName")), 0, 2);
        grid.add(displayField,                           1, 2);
        grid.add(new Label(I18n.t("admin.password")),    0, 3);
        grid.add(passField,                              1, 3);
        grid.add(new Label(I18n.t("admin.role")),        0, 4);
        grid.add(roleBox,                                1, 4);

        var dialog = new Dialog<ButtonType>();
        dialog.setTitle(I18n.t("ticket.admin.createAccount"));
        dialog.setHeaderText(I18n.t("ticket.admin.createAccountFor", ticket.username()));
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Dialogs.applyStyle(dialog);

        dialog.showAndWait().ifPresent(bt -> {
            if (bt != ButtonType.OK) return;
            var pass = passField.getText();
            if (pass == null || pass.length() < 6) {
                Dialogs.error(I18n.t("common.error"), I18n.t("admin.validation.password"));
                return;
            }
            var email    = emailField.getText()   == null ? "" : emailField.getText().trim();
            var dispName = displayField.getText() == null ? ticket.username() : displayField.getText().trim();
            setBusy(true);
            FxAsync.run(
                    () -> services.ticketApi().resolve(ticket.id(),
                            new ResolveTicketRequest(pass,
                                    email.isEmpty()    ? null : email,
                                    dispName.isEmpty() ? ticket.username() : dispName,
                                    roleBox.getValue())),
                    resolved -> {
                        moveToCompleted(ticket, resolved);
                        Dialogs.info(I18n.t("common.info"), I18n.t("ticket.admin.userCreated"));
                    },
                    err -> { setBusy(false); handleResolveError(err); });
        });
    }

    private void resolveResetPassword(UserTicketResponse ticket) {
        var passField = new PasswordField();
        passField.setPromptText(I18n.t("ticket.admin.newPassword"));
        var content = new VBox(8,
                new Label(I18n.t("ticket.admin.resetFor", ticket.username())), passField);
        content.setPadding(new Insets(8, 0, 0, 0));

        var dialog = new Dialog<ButtonType>();
        dialog.setTitle(I18n.t("ticket.admin.resetPassword"));
        dialog.setHeaderText(null);
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        Dialogs.applyStyle(dialog);

        dialog.showAndWait().ifPresent(bt -> {
            if (bt != ButtonType.OK) return;
            var pass = passField.getText();
            if (pass == null || pass.length() < 6) {
                Dialogs.error(I18n.t("common.error"), I18n.t("admin.validation.password"));
                return;
            }
            setBusy(true);
            FxAsync.run(
                    () -> services.ticketApi().resolve(ticket.id(),
                            new ResolveTicketRequest(pass, null, null, null)),
                    resolved -> {
                        moveToCompleted(ticket, resolved);
                        Dialogs.info(I18n.t("common.info"), I18n.t("ticket.admin.passwordChanged"));
                    },
                    err -> { setBusy(false); handleResetError(err); });
        });
    }

    private void resolveInquiry(UserTicketResponse ticket) {
        setBusy(true);
        FxAsync.run(
                () -> services.ticketApi().resolve(ticket.id(),
                        new ResolveTicketRequest(null, null, null, null)),
                resolved -> moveToCompleted(ticket, resolved),
                err -> { setBusy(false); handleError(err, I18n.t("ticket.admin.resolveError", errorMessage(err))); });
    }

    @FXML
    private void onView() {
        var ticket = pendingList.getSelectionModel().getSelectedItem();
        if (ticket == null) return;
        var dialog = new Dialog<ButtonType>();
        dialog.setTitle(I18n.t("ticket.admin.inquiryTitle"));
        dialog.setHeaderText(null);
        dialog.getDialogPane().setContent(inquiryContent(ticket));
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        Dialogs.applyStyle(dialog);
        dialog.showAndWait();
    }

    /** Карточка обращения: логин и почта автора + текст обращения. */
    private static VBox inquiryContent(UserTicketResponse ticket) {
        var grid = new GridPane();
        grid.setHgap(8);
        grid.setVgap(8);
        var c0 = new ColumnConstraints();
        c0.setMinWidth(110);
        c0.setHalignment(javafx.geometry.HPos.RIGHT);
        var c1 = new ColumnConstraints();
        c1.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c0, c1);

        grid.add(new Label(I18n.t("admin.username")), 0, 0);
        grid.add(new Label(ticket.username() != null ? ticket.username() : ""), 1, 0);
        grid.add(new Label(I18n.t("admin.email")), 0, 1);
        grid.add(new Label(ticket.contactInfo() != null ? ticket.contactInfo() : ""), 1, 1);

        var textLabel = new Label(I18n.t("ticket.admin.inquiryText"));
        textLabel.getStyleClass().add("section-title");
        var text = ticket.comment() != null && !ticket.comment().isBlank()
                ? ticket.comment() : I18n.t("ticket.admin.inquiryNoText");
        var textArea = new TextArea(text);
        textArea.setEditable(false);
        textArea.setWrapText(true);
        textArea.setPrefRowCount(5);

        var content = new VBox(10, grid, textLabel, textArea);
        content.setPadding(new Insets(8, 0, 0, 0));
        content.setPrefWidth(420);
        return content;
    }

    @FXML
    private void onReject() {
        var ticket = pendingList.getSelectionModel().getSelectedItem();
        if (ticket == null) return;

        var confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle(I18n.t("common.warning"));
        confirm.setHeaderText(I18n.t("ticket.admin.rejectConfirm", ticket.username()));
        confirm.getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        Dialogs.applyStyle(confirm);
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;

        setBusy(true);
        FxAsync.run(
                () -> { services.ticketApi().reject(ticket.id()); return null; },
                v -> {
                    // Конструируем rejected-версию записи локально
                    var rejected = new UserTicketResponse(
                            ticket.id(), ticket.type(), ticket.username(),
                            ticket.contactInfo(), ticket.comment(),
                            TicketStatus.REJECTED, ticket.createdAt());
                    moveToCompleted(ticket, rejected);
                },
                err -> { setBusy(false); handleError(err, I18n.t("ticket.admin.rejectError", errorMessage(err))); });
    }

    /** Убирает из списка активных и добавляет в историю (в начало). */
    private void moveToCompleted(UserTicketResponse pending, UserTicketResponse completed) {
        pendingItems.remove(pending);
        completedItems.add(0, completed);
        updateButtons(null);
        updateTabBadges();
        setBusy(false);
        // Переключаем на вкладку «Выполненные» чтобы дать визуальную обратную связь
        tabPane.getSelectionModel().select(completedTab);
    }

    // ── UI helpers ────────────────────────────────────────────────────────────

    private void updateButtons(UserTicketResponse sel) {
        viewButton.setDisable(sel == null);
        resolveButton.setDisable(sel == null);
        rejectButton.setDisable(sel == null);
        selectionHintLabel.setText(sel == null ? I18n.t("members.selectFirst") : "");
    }

    private void setBusy(boolean busy) {
        boolean noSelection = pendingList.getSelectionModel().getSelectedItem() == null;
        viewButton.setDisable(busy || noSelection);
        resolveButton.setDisable(busy || noSelection);
        rejectButton.setDisable(busy || noSelection);
        refreshButton.setDisable(busy);
        statusLabel.setText(busy ? I18n.t("common.loading") : "");
    }

    private static Label emptyPlaceholder(String text) {
        var lbl = new Label(text);
        lbl.getStyleClass().add("empty-hint");
        return lbl;
    }

    /** Ошибка обработки заявки на новый аккаунт: конфликт логина показываем отдельным сообщением. */
    private void handleResolveError(Throwable err) {
        if (err instanceof ApiException api && api.isConflict()) {
            var detail = api.problem() != null ? api.problem().detail() : null;
            // Email-конфликт показываем как есть, конфликт логина — отдельным сообщением.
            if (detail == null || !detail.toLowerCase().contains("email")) {
                Dialogs.error(I18n.t("common.error"), I18n.t("ticket.admin.userExists"));
                return;
            }
        }
        handleError(err, I18n.t("ticket.admin.resolveError", errorMessage(err)));
    }

    /** Ошибка смены пароля: отсутствие пользователя показываем отдельным сообщением. */
    private void handleResetError(Throwable err) {
        if (err instanceof ApiException api && api.isNotFound()) {
            Dialogs.error(I18n.t("common.error"), I18n.t("ticket.admin.userNotFound"));
            return;
        }
        handleError(err, I18n.t("ticket.admin.resolveError", errorMessage(err)));
    }

    private void handleError(Throwable err, String fallbackMessage) {
        if (err instanceof AuthExpiredException) {
            services.session().clear();
            router.showLogin();
            return;
        }
        Dialogs.error(I18n.t("common.error"), fallbackMessage);
    }

    private static String errorMessage(Throwable err) {
        if (err instanceof ApiException api
                && api.problem() != null
                && api.problem().detail() != null) {
            return api.problem().detail();
        }
        return err.getMessage() == null ? err.getClass().getSimpleName() : err.getMessage();
    }

    // ── Cell ──────────────────────────────────────────────────────────────────

    private final class TicketCell extends ListCell<UserTicketResponse> {

        private final boolean showStatus;

        TicketCell(boolean showStatus) {
            this.showStatus = showStatus;
        }

        @Override
        protected void updateItem(UserTicketResponse t, boolean empty) {
            super.updateItem(t, empty);
            if (empty || t == null) { setText(null); setGraphic(null); return; }

            String typeName = I18n.t("ticket.type." + t.type().name());
            String date = t.createdAt() != null
                    ? FMT.format(t.createdAt().atZone(ZoneId.systemDefault())) : "";

            var typeChip = new Label(typeName);
            typeChip.getStyleClass().add("ticket-type-chip");
            typeChip.setStyle(typeChipColor(t.type()));

            var userLbl = styledLabel(t.username(), "ticket-cell-username");
            var dateLbl = styledLabel(date,         "ticket-cell-date");

            var header = new HBox(10, typeChip, userLbl, dateLbl);
            header.setAlignment(Pos.CENTER_LEFT);

            if (showStatus && t.status() != null) {
                var statusChip = new Label(I18n.t("ticket.status." + t.status().name()));
                statusChip.getStyleClass().add("ticket-type-chip");
                statusChip.setStyle(statusChipColor(t.status()));
                header.getChildren().add(statusChip);
            }

            var contact = new Label(t.contactInfo() != null ? t.contactInfo() : "");
            contact.getStyleClass().add("ticket-cell-contact");

            var comment = new Label(t.comment() != null ? t.comment() : "");
            comment.setWrapText(true);
            comment.getStyleClass().add("ticket-cell-comment");

            var cell = new VBox(6, header, contact, comment);
            cell.setPadding(new Insets(10, 12, 10, 12));

            setText(null);
            setGraphic(cell);
        }

        private static Label styledLabel(String text, String styleClass) {
            var l = new Label(text);
            l.getStyleClass().add(styleClass);
            return l;
        }

        private static String typeChipColor(TicketType type) {
            return switch (type) {
                case NEW_ACCOUNT    -> "-fx-background-color:#dbeafe;-fx-text-fill:#1d4ed8;";
                case RESET_PASSWORD -> "-fx-background-color:#fef3c7;-fx-text-fill:#92400e;";
                case INQUIRY        -> "-fx-background-color:#d1fae5;-fx-text-fill:#065f46;";
            };
        }

        private static String statusChipColor(TicketStatus status) {
            return switch (status) {
                case RESOLVED -> "-fx-background-color:#d1fae5;-fx-text-fill:#065f46;";
                case REJECTED -> "-fx-background-color:#fee2e2;-fx-text-fill:#991b1b;";
                case PENDING  -> "-fx-background-color:#fef3c7;-fx-text-fill:#92400e;";
            };
        }
    }
}
