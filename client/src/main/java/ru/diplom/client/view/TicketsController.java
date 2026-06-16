package ru.diplom.client.view;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.StringConverter;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.model.UserRole;
import ru.diplom.client.model.ticket.ResolveTicketRequest;
import ru.diplom.client.model.ticket.TicketType;
import ru.diplom.client.model.ticket.UserTicketResponse;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * Модальное окно администратора: просмотр и обработка заявок.
 */
public final class TicketsController {

    private static final DateTimeFormatter FMT =
            DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    public static void open(Stage owner, Services services) {
        new TicketsController(owner, services).show();
    }

    private final Stage stage;
    private final Services services;

    private final ObservableList<UserTicketResponse> items = FXCollections.observableArrayList();
    private final ListView<UserTicketResponse> listView = new ListView<>(items);
    private final Button viewButton = new Button(I18n.t("ticket.admin.view"));
    private final Button resolveButton = new Button(I18n.t("ticket.admin.resolve"));
    private final Button rejectButton = new Button(I18n.t("ticket.admin.reject"));
    private final Button refreshButton = new Button(I18n.t("boards.refresh"));
    private final Label statusLabel = new Label();

    private TicketsController(Stage owner, Services services) {
        this.services = services;
        this.stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(I18n.t("ticket.admin.title"));

        listView.setCellFactory(lv -> new TicketCell());
        listView.getSelectionModel().selectedItemProperty().addListener(
                (obs, old, sel) -> {
                    updateButtons(sel);
                    if (sel != null && sel.type() == TicketType.INQUIRY) {
                        resolveButton.setText(I18n.t("ticket.admin.close"));
                    } else {
                        resolveButton.setText(I18n.t("ticket.admin.resolve"));
                    }
                });

        viewButton.setOnAction(e -> onView());
        resolveButton.getStyleClass().add("primary-button");
        resolveButton.setOnAction(e -> onResolve());
        rejectButton.getStyleClass().add("danger-button");
        rejectButton.setOnAction(e -> onReject());
        refreshButton.setOnAction(e -> reload());
        updateButtons(null);

        stage.setScene(new Scene(buildRoot(), 560, 500));
        var css = getClass().getResource("/ru/diplom/client/css/app.css");
        if (css != null) stage.getScene().getStylesheets().add(css.toExternalForm());
    }

    private javafx.scene.Parent buildRoot() {
        var title = new Label(I18n.t("ticket.admin.title"));
        title.getStyleClass().add("app-title");

        var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        var top = new HBox(8, title, spacer, statusLabel, refreshButton);
        top.setAlignment(Pos.CENTER_LEFT);

        VBox.setVgrow(listView, Priority.ALWAYS);

        var btnRow = new HBox(8, viewButton, resolveButton, rejectButton);
        btnRow.setAlignment(Pos.CENTER_RIGHT);

        var root = new VBox(10, top, new Separator(), listView, btnRow);
        root.setPadding(new Insets(14));
        return root;
    }

    private void show() {
        stage.show();
        reload();
    }

    private void reload() {
        setBusy(true);
        FxAsync.run(
                () -> services.ticketApi().listPending(),
                list -> {
                    items.setAll(list);
                    setBusy(false);
                    if (list.isEmpty()) statusLabel.setText(I18n.t("ticket.admin.empty"));
                    else statusLabel.setText("");
                },
                err -> {
                    setBusy(false);
                    showError("ticket.admin.loadError", err);
                });
    }

    private void onResolve() {
        var ticket = listView.getSelectionModel().getSelectedItem();
        if (ticket == null) return;

        if (ticket.type() == TicketType.NEW_ACCOUNT) {
            resolveNewAccount(ticket);
        } else if (ticket.type() == TicketType.RESET_PASSWORD) {
            resolveResetPassword(ticket);
        } else {
            // INQUIRY — просто закрываем обращение
            resolveInquiry(ticket);
        }
    }

    private void resolveNewAccount(UserTicketResponse ticket) {
        // Диалог: пароль, email, displayName, роль
        var passField = new PasswordField();
        var emailField = new TextField(ticket.contactInfo() != null ? ticket.contactInfo() : "");
        var displayField = new TextField(ticket.username());
        var roleBox = new ChoiceBox<UserRole>();
        roleBox.getItems().setAll(UserRole.USER, UserRole.ADMIN);
        roleBox.setValue(UserRole.USER);
        roleBox.setConverter(new StringConverter<>() {
            @Override public String toString(UserRole r) {
                return r == null ? "" : I18n.t("admin.role." + r.name());
            }
            @Override public UserRole fromString(String s) { return null; }
        });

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
        grid.add(new Label(ticket.username()), 1, 0);
        grid.add(new Label(I18n.t("admin.email")), 0, 1);
        grid.add(emailField, 1, 1);
        grid.add(new Label(I18n.t("admin.displayName")), 0, 2);
        grid.add(displayField, 1, 2);
        grid.add(new Label(I18n.t("admin.password")), 0, 3);
        grid.add(passField, 1, 3);
        grid.add(new Label(I18n.t("admin.role")), 0, 4);
        grid.add(roleBox, 1, 4);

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
            var email = emailField.getText() == null ? "" : emailField.getText().trim();
            var dispName = displayField.getText() == null ? ticket.username() : displayField.getText().trim();
            setBusy(true);
            FxAsync.run(
                    () -> services.ticketApi().resolve(ticket.id(),
                            new ResolveTicketRequest(pass, email.isEmpty() ? null : email,
                                    dispName.isEmpty() ? ticket.username() : dispName,
                                    roleBox.getValue())),
                    r -> {
                        items.remove(ticket);
                        setBusy(false);
                        Dialogs.info(I18n.t("common.info"), I18n.t("ticket.admin.userCreated"));
                    },
                    err -> { setBusy(false); showResolveError(err); });
        });
    }

    private void resolveResetPassword(UserTicketResponse ticket) {
        var passField = new PasswordField();
        passField.setPromptText(I18n.t("ticket.admin.newPassword"));

        var content = new VBox(8,
                new Label(I18n.t("ticket.admin.resetFor", ticket.username())),
                passField);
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
                    r -> {
                        items.remove(ticket);
                        setBusy(false);
                        Dialogs.info(I18n.t("common.info"), I18n.t("ticket.admin.passwordChanged"));
                    },
                    err -> { setBusy(false); showResetError(err); });
        });
    }

    private void resolveInquiry(UserTicketResponse ticket) {
        setBusy(true);
        FxAsync.run(
                () -> services.ticketApi().resolve(ticket.id(),
                        new ResolveTicketRequest(null, null, null, null)),
                r -> { items.remove(ticket); setBusy(false); },
                err -> { setBusy(false); showError("ticket.admin.resolveError", err); });
    }

    private void onView() {
        var ticket = listView.getSelectionModel().getSelectedItem();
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

    private void onReject() {
        var ticket = listView.getSelectionModel().getSelectedItem();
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
                v -> { items.remove(ticket); setBusy(false); },
                err -> { setBusy(false); showError("ticket.admin.rejectError", err); });
    }

    private void updateButtons(UserTicketResponse sel) {
        viewButton.setDisable(sel == null);
        resolveButton.setDisable(sel == null);
        rejectButton.setDisable(sel == null);
    }

    private void setBusy(boolean busy) {
        boolean noSelection = listView.getSelectionModel().getSelectedItem() == null;
        viewButton.setDisable(busy || noSelection);
        resolveButton.setDisable(busy || noSelection);
        rejectButton.setDisable(busy || noSelection);
        refreshButton.setDisable(busy);
        statusLabel.setText(busy ? I18n.t("common.loading") : "");
    }

    /** Ошибка обработки заявки на новый аккаунт: конфликт логина показываем отдельным сообщением. */
    private void showResolveError(Throwable err) {
        if (err instanceof ApiException api && api.isConflict()) {
            var detail = api.problem() != null ? api.problem().detail() : null;
            // Email-конфликт показываем как есть, конфликт логина — отдельным сообщением.
            if (detail == null || !detail.toLowerCase().contains("email")) {
                Dialogs.error(I18n.t("common.error"), I18n.t("ticket.admin.userExists"));
                return;
            }
        }
        showError("ticket.admin.resolveError", err);
    }

    /** Ошибка смены пароля: отсутствие пользователя показываем отдельным сообщением. */
    private void showResetError(Throwable err) {
        if (err instanceof ApiException api && api.isNotFound()) {
            Dialogs.error(I18n.t("common.error"), I18n.t("ticket.admin.userNotFound"));
            return;
        }
        showError("ticket.admin.resolveError", err);
    }

    private void showError(String key, Throwable err) {
        setBusy(false);
        String msg;
        if (err instanceof ApiException api && api.problem() != null && api.problem().detail() != null) {
            msg = api.problem().detail();
        } else {
            msg = err.getMessage() == null ? err.getClass().getSimpleName() : err.getMessage();
        }
        Dialogs.error(I18n.t("common.error"), I18n.t(key, msg));
    }

    private final class TicketCell extends ListCell<UserTicketResponse> {
        @Override
        protected void updateItem(UserTicketResponse t, boolean empty) {
            super.updateItem(t, empty);
            if (empty || t == null) { setText(null); setGraphic(null); return; }

            var typeName = I18n.t("ticket.type." + t.type().name());
            var date = t.createdAt() != null
                    ? FMT.format(t.createdAt().atZone(ZoneId.systemDefault()))
                    : "";

            var header = new Label(typeName + "  ·  " + t.username() + "  ·  " + date);
            header.getStyleClass().add("card-title");

            var contact = new Label(t.contactInfo() != null ? t.contactInfo() : "");
            contact.getStyleClass().add("hint");

            var comment = new Label(t.comment() != null ? t.comment() : "");
            comment.setWrapText(true);

            setText(null);
            setGraphic(new VBox(3, header, contact, comment));
        }
    }
}
