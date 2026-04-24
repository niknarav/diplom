package ru.diplom.client.view;

import javafx.geometry.Insets;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import ru.diplom.client.util.Dialogs;
import ru.diplom.client.util.I18n;

import java.util.Optional;

/** Диалог «Создать/Переименовать колонку»: название + WIP-лимит. */
public final class ColumnFormDialog {

    public record Result(String name, Integer wipLimit) {}

    private ColumnFormDialog() {}

    public static Optional<Result> showCreate() {
        return show(I18n.t("column.create.title"), I18n.t("common.create"), "", null);
    }

    public static Optional<Result> showEdit(String initialName, Integer initialWipLimit) {
        return show(I18n.t("column.rename.title"), I18n.t("common.save"),
                initialName == null ? "" : initialName, initialWipLimit);
    }

    private static Optional<Result> show(String title, String okText,
                                         String initialName, Integer initialWipLimit) {
        var dialog = new Dialog<Result>();
        dialog.setTitle(title);
        dialog.setHeaderText(null);

        var ok = new ButtonType(okText, ButtonType.OK.getButtonData());
        dialog.getDialogPane().getButtonTypes().addAll(ok, ButtonType.CANCEL);

        var nameField = new TextField(initialName);
        nameField.setPromptText(I18n.t("column.name"));
        var wipField = new TextField(initialWipLimit == null ? "" : String.valueOf(initialWipLimit));
        wipField.setPromptText(I18n.t("column.wipLimit"));

        var grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(16, 20, 10, 20));
        var c0 = new ColumnConstraints(); c0.setMinWidth(120);
        var c1 = new ColumnConstraints(); c1.setHgrow(Priority.ALWAYS);
        grid.getColumnConstraints().addAll(c0, c1);

        grid.add(new Label(I18n.t("column.name")), 0, 0);
        grid.add(nameField, 1, 0);
        grid.add(new Label(I18n.t("column.wipLimit")), 0, 1);
        grid.add(wipField, 1, 1);
        var hint = new Label(I18n.t("column.wipLimit.hint"));
        hint.getStyleClass().add("hint");
        grid.add(hint, 1, 2);

        dialog.getDialogPane().setContent(grid);
        Dialogs.applyStyle(dialog);
        javafx.application.Platform.runLater(nameField::requestFocus);

        var okButton = dialog.getDialogPane().lookupButton(ok);
        okButton.setDisable(initialName.isBlank());
        nameField.textProperty().addListener((obs, old, v) -> okButton.setDisable(v == null || v.trim().isEmpty()));

        dialog.setResultConverter(btn -> {
            if (btn != ok) return null;
            var name = nameField.getText().trim();
            Integer wip = null;
            var wipText = wipField.getText();
            if (wipText != null && !wipText.isBlank()) {
                try {
                    int value = Integer.parseInt(wipText.trim());
                    if (value <= 0) throw new NumberFormatException();
                    wip = value;
                } catch (NumberFormatException e) {
                    Dialogs.error(I18n.t("common.error"), I18n.t("column.wipLimit.invalid"));
                    return null;
                }
            }
            return new Result(name, wip);
        });

        return dialog.showAndWait();
    }
}
