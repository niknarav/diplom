package ru.diplom.client.view;

import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.I18n;

import java.util.Optional;

/** Упрощённый диалог создания карточки — только заголовок. Остальные поля — в модалке деталей. */
public final class CardCreateDialog {

    private CardCreateDialog() {}

    public static Optional<String> show() {
        var dialog = new Dialog<String>();
        dialog.setTitle(I18n.t("card.create.title"));
        dialog.setHeaderText(null);

        var ok = new ButtonType(I18n.t("common.create"), ButtonType.OK.getButtonData());
        dialog.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);

        var titleField = new TextField();
        titleField.setPromptText(I18n.t("card.create.placeholder"));
        titleField.setPrefColumnCount(32);

        var box = new VBox(10, new Label(I18n.t("card.title")), titleField);
        box.setPadding(new Insets(16, 20, 10, 20));

        dialog.getDialogPane().setContent(box);
        Dialogs.applyStyle(dialog);
        javafx.application.Platform.runLater(titleField::requestFocus);

        var okButton = dialog.getDialogPane().lookupButton(ok);
        okButton.setDisable(true);
        titleField.textProperty().addListener((obs, old, v) -> okButton.setDisable(v == null || v.trim().isEmpty()));

        dialog.setResultConverter(btn -> btn == ok ? titleField.getText().trim() : null);
        return dialog.showAndWait();
    }
}
