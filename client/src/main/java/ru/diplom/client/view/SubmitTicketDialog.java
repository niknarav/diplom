package ru.diplom.client.view;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import ru.diplom.client.api.ApiException;
import ru.diplom.client.model.ticket.CreateTicketRequest;
import ru.diplom.client.model.ticket.TicketType;
import ru.diplom.client.session.Services;
import ru.diplom.client.util.FxAsync;
import ru.diplom.client.util.I18n;

import java.util.List;

/**
 * Модальное окно подачи заявки.
 * Режим «гость» (с экрана входа): типы NEW_ACCOUNT / RESET_PASSWORD, логин вводится вручную.
 * Режим «пользователь» (из системы): только тип INQUIRY, логин подставляется автоматически.
 */
public final class SubmitTicketDialog {

    /** Открыть с экрана входа (без аутентификации). */
    public static void open(Stage owner, Services services, TicketType preselectedType) {
        new SubmitTicketDialog(owner, services, preselectedType, null).show();
    }

    /** Открыть из-под авторизованного пользователя — только тип «Обращение». */
    public static void openInquiry(Stage owner, Services services) {
        var user = services.session().user();
        var username = user != null
                ? (user.username() != null ? user.username() : "")
                : "";
        new SubmitTicketDialog(owner, services, TicketType.INQUIRY, username).show();
    }

    private final Stage stage;
    private final Services services;
    private final String lockedUsername; // не null → поле логина заблокировано

    private final ChoiceBox<TicketType> typeBox = new ChoiceBox<>();
    private final TextField usernameField = new TextField();
    private final TextField contactField = new TextField();
    private final TextArea commentArea = new TextArea();
    private final Button submitButton = new Button(I18n.t("ticket.submit"));
    private final Button cancelButton = new Button(I18n.t("common.cancel"));
    private final Label statusLabel = new Label();

    private SubmitTicketDialog(Stage owner, Services services,
                               TicketType preselectedType, String lockedUsername) {
        this.services = services;
        this.lockedUsername = lockedUsername;

        this.stage = new Stage();
        stage.initOwner(owner);
        stage.initModality(Modality.WINDOW_MODAL);
        stage.setTitle(I18n.t("ticket.dialog.title"));
        stage.setResizable(false);

        if (lockedUsername != null) {
            // Авторизованный пользователь — только «Обращение»
            typeBox.getItems().setAll(TicketType.INQUIRY);
            typeBox.setValue(TicketType.INQUIRY);
            typeBox.setDisable(true);
            usernameField.setText(lockedUsername);
            usernameField.setEditable(false);
            usernameField.setDisable(true);
        } else {
            typeBox.getItems().setAll(TicketType.NEW_ACCOUNT, TicketType.RESET_PASSWORD);
            typeBox.setValue(preselectedType != null ? preselectedType : TicketType.NEW_ACCOUNT);
        }

        typeBox.setConverter(new javafx.util.StringConverter<>() {
            @Override public String toString(TicketType t) {
                return t == null ? "" : I18n.t("ticket.type." + t.name());
            }
            @Override public TicketType fromString(String s) { return null; }
        });

        usernameField.setPromptText(I18n.t("ticket.username.hint"));
        contactField.setPromptText(I18n.t("ticket.contact.hint"));
        commentArea.setPromptText(I18n.t("ticket.comment.hint"));
        commentArea.setPrefRowCount(4);
        commentArea.setWrapText(true);

        submitButton.getStyleClass().add("primary-button");
        submitButton.setOnAction(e -> onSubmit());
        cancelButton.setOnAction(e -> stage.close());

        stage.setScene(new Scene(buildRoot(), 420, 380));
        var css = getClass().getResource("/ru/diplom/client/css/app.css");
        if (css != null) stage.getScene().getStylesheets().add(css.toExternalForm());
    }

    private javafx.scene.Parent buildRoot() {
        var grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        var col0 = new ColumnConstraints();
        col0.setMinWidth(110);
        col0.setHalignment(javafx.geometry.HPos.RIGHT);
        var col1 = new ColumnConstraints();
        col1.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(col0, col1);

        grid.add(new Label(I18n.t("ticket.type")), 0, 0);
        grid.add(typeBox, 1, 0);
        GridPane.setFillWidth(typeBox, true);
        typeBox.setMaxWidth(Double.MAX_VALUE);

        grid.add(new Label(I18n.t("ticket.username")), 0, 1);
        grid.add(usernameField, 1, 1);

        grid.add(new Label(I18n.t("ticket.contact")), 0, 2);
        grid.add(contactField, 1, 2);

        grid.add(new Label(I18n.t("ticket.comment")), 0, 3);
        grid.add(commentArea, 1, 3);

        statusLabel.getStyleClass().add("error-label");
        statusLabel.setWrapText(true);

        var spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        var buttons = new HBox(8, spacer, cancelButton, submitButton);
        buttons.setAlignment(Pos.CENTER_RIGHT);

        var root = new VBox(12, grid, statusLabel, buttons);
        root.setPadding(new Insets(16));
        VBox.setVgrow(grid, Priority.ALWAYS);
        return root;
    }

    private void show() {
        stage.show();
    }

    private void onSubmit() {
        var type = typeBox.getValue();
        var username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        var contact = contactField.getText() == null ? "" : contactField.getText().trim();
        var comment = commentArea.getText() == null ? "" : commentArea.getText().trim();

        if (username.isEmpty()) {
            statusLabel.setText(I18n.t("ticket.username.required"));
            return;
        }

        setBusy(true);
        FxAsync.run(
                () -> services.ticketApi().createTicket(
                        new CreateTicketRequest(type, username,
                                contact.isEmpty() ? null : contact,
                                comment.isEmpty() ? null : comment)),
                result -> {
                    setBusy(false);
                    statusLabel.getStyleClass().remove("error-label");
                    statusLabel.getStyleClass().add("hint");
                    statusLabel.setText(I18n.t("ticket.submitted"));
                    submitButton.setDisable(true);
                    cancelButton.setText(I18n.t("common.close"));
                },
                err -> {
                    setBusy(false);
                    String msg;
                    if (err instanceof ApiException api && api.problem() != null
                            && api.problem().detail() != null) {
                        msg = api.problem().detail();
                    } else {
                        msg = err.getMessage() == null ? err.getClass().getSimpleName() : err.getMessage();
                    }
                    statusLabel.setText(I18n.t("ticket.submitError", msg));
                });
    }

    private void setBusy(boolean busy) {
        submitButton.setDisable(busy);
        if (lockedUsername == null) {
            usernameField.setDisable(busy);
            typeBox.setDisable(busy);
        }
        contactField.setDisable(busy);
        commentArea.setDisable(busy);
    }
}
