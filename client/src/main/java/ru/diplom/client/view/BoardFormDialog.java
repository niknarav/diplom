package ru.diplom.client.view;

import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.I18n;

import java.util.Optional;

/** Диалог «Создать/Переименовать доску»: название + описание. */
public final class BoardFormDialog {

    public record Result(String name, String description) {}

    private BoardFormDialog() {}

    public static Optional<Result> showCreate() {
        return show(I18n.t("boards.create"), I18n.t("common.create"), "", "");
    }

    public static Optional<Result> showEdit(String initialName, String initialDescription) {
        return show(I18n.t("boards.rename"), I18n.t("common.save"),
                initialName == null ? "" : initialName,
                initialDescription == null ? "" : initialDescription);
    }

    private static Optional<Result> show(String title, String okText,
                                         String initialName, String initialDescription) {
        var dialog = new Dialog<Result>();
        dialog.setTitle(title);
        dialog.setHeaderText(null);

        var ok = new ButtonType(okText, ButtonType.OK.getButtonData());
        dialog.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);
        dialog.getDialogPane().lookupButton(ButtonType.CANCEL);

        var nameField = new TextField(initialName);
        nameField.setPromptText(I18n.t("boards.name"));
        var descArea = new TextArea(initialDescription);
        descArea.setPromptText(I18n.t("boards.description"));
        descArea.setPrefRowCount(3);
        descArea.setWrapText(true);

        var grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16, 20, 10, 20));
        var c0 = new ColumnConstraints(); c0.setMinWidth(100);
        var c1 = new ColumnConstraints(); c1.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c0, c1);

        grid.add(new Label(I18n.t("boards.name")), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label(I18n.t("boards.description")), 0, 1);
        grid.add(descArea, 1, 1);

        dialog.getDialogPane().setContent(grid);
        Dialogs.applyStyle(dialog);
        javafx.application.Platform.runLater(nameField::requestFocus);

        var okButton = dialog.getDialogPane().lookupButton(ok);
        okButton.setDisable(initialName.isBlank());
        nameField.textProperty().addListener((obs, old, v) -> okButton.setDisable(v == null || v.trim().isEmpty()));

        dialog.setResultConverter(btn -> {
            if (btn != ok) return null;
            var name = nameField.getText().trim();
            var desc = descArea.getText();
            return new Result(name, desc != null && !desc.isBlank() ? desc.trim() : null);
        });

        return dialog.showAndWait();
    }
}
