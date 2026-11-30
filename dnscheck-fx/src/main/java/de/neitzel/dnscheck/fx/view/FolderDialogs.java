package de.neitzel.dnscheck.fx.view;

import de.neitzel.fx.i18n.Messages;
import de.neitzel.dnscheck.fx.LocalFileImport;
import javafx.event.ActionEvent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.stage.Window;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/** Modal forms for adding files to the current working folder. */
final class FolderDialogs {

    /**
     * Prepares the folder dialogs for the current window.
     *
     * @param resources localized resources for the dialogs
     * @param owner parent window for modal actions
     * @param imports validator for local imports
     */
    public FolderDialogs(Messages resources, Window owner, LocalFileImport imports) {
        this.resources = resources;
        this.owner = owner;
        this.imports = imports;
    }

    /** Localized resources used for folder dialogs. */
    private final Messages resources;
    /** Parent window for modal folder actions. */
    private final Window owner;
    /** Validates zone names, key material and import destinations. */
    private final LocalFileImport imports;

    /** Commits a validated key import after the required user decisions. */
    @FunctionalInterface
    interface KeyInstaller {
        /**
         * Requests installation of the pending TSIG key.
         *
         * @param key validated, pending key import whose destination may require replacement approval
         * @param owner parent window for modal UI
         * @return whether installation was accepted
         * @throws IOException if validation fails or the local file operation cannot complete
         */
        boolean install(LocalFileImport.Pending key, Window owner) throws IOException;
    }

    /**
     * Prompts for and creates a definition in the target directory.
     *
     * @param directory local folder containing zone definitions and keys
     * @return created zone identifier or null on cancellation
     * @throws IOException if validation fails or the local file operation cannot complete
     */
    String createZone(Path directory) throws IOException {
        List<String> keys = imports.keyFiles(directory);
        TextField zone = new TextField();
        zone.setId("newZoneName");
        TextField nameserver = new TextField();
        nameserver.setId("newZoneNameserver");
        ComboBox<String> key = new ComboBox<>();
        key.setId("newZoneKey");
        key.getItems().setAll(keys);
        if (keys.size() == 1) key.setValue(keys.getFirst());
        Dialog<ButtonType> dialog = dialog(resources.text("dialog.newZone"));
        GridPane fields = fields();
        field(fields, 0, resources.text("dialog.zoneName"), zone);
        field(fields, 1, resources.text("dialog.nameserver"), nameserver);
        field(fields, 2, resources.text("dialog.keyFile"), key);
        if (keys.isEmpty()) fields.add(new Label(resources.text("dialog.addValidKey")), 0, 3, 2, 1);
        dialog.getDialogPane().setContent(fields);
        Button create = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        create.setText(resources.text("dialog.create"));
        create.disableProperty().bind(zone.textProperty().isEmpty()
                .or(nameserver.textProperty().isEmpty()).or(key.valueProperty().isNull()));
        create.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                imports.createZone(directory, zone.getText(), nameserver.getText(), key.getValue());
            } catch (IOException | RuntimeException failure) {
                showError(dialog, failure);
                event.consume();
            }
        });
        return dialog.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK ? zone.getText().strip() : null;
    }

    /**
     * Prompts for key material and passes its validated import to the installer.
     *
     * @param directory local folder containing zone definitions and keys
     * @param install callback that commits the validated key
     */
    void addKey(Path directory, KeyInstaller install) {
        TextArea content = new TextArea();
        content.setId("bindKeyText");
        content.setPromptText(resources.text("dialog.pasteKey"));
        content.setPrefRowCount(6);
        TextField filename = new TextField();
        filename.setId("bindKeyFilename");
        content.textProperty().addListener((observable, old, current) -> {
            if (filename.getText().isBlank() || filename.getText().equals(imports.keyName(old))) {
                filename.setText(imports.keyName(current));
            }
        });
        Dialog<ButtonType> dialog = dialog(resources.text("dialog.addKey"));
        GridPane fields = fields();
        field(fields, 0, resources.text("dialog.filename"), filename);
        field(fields, 1, resources.text("dialog.bindKey"), content);
        dialog.getDialogPane().setContent(fields);
        Button add = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        add.setText(resources.text("dialog.add"));
        add.disableProperty().bind(filename.textProperty().isEmpty().or(content.textProperty().isEmpty()));
        add.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                if (!install.install(imports.pastedKey(directory, filename.getText(), content.getText()),
                        dialog.getDialogPane().getScene().getWindow())) event.consume();
            } catch (IOException | RuntimeException failure) {
                showError(dialog, failure);
                event.consume();
            }
        });
        dialog.showAndWait();
    }

    /**
     * Creates an owned dialog with a localized title.
     *
     * @param title title displayed in the window
     * @return dialog configured for the parent window
     */
    private Dialog<ButtonType> dialog(String title) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(owner);
        dialog.setTitle(title);
        dialog.getDialogPane().getButtonTypes().setAll(ButtonType.OK, ButtonType.CANCEL);
        return dialog;
    }

    /**
     * Builds the form grid used by folder dialogs.
     *
     * @return form grid ready for labeled controls
     */
    private static GridPane fields() {
        GridPane fields = new GridPane(8, 8);
        fields.setStyle("-fx-padding: 12;");
        return fields;
    }

    /**
     * Adds the label and input control for one dialog row.
     *
     * @param fields dialog grid receiving the label and control
     * @param row zero-based row in the dialog grid
     * @param text localized field label
     * @param control input node added to the dialog
     */
    private static void field(GridPane fields, int row, String text, javafx.scene.Node control) {
        Label label = new Label(text);
        label.setLabelFor(control);
        fields.addRow(row, label, control);
    }

    /**
     * Displays a validation or file-operation failure in the current dialog.
     *
     * @param dialog dialog being inspected or updated
     * @param failure cause of the failed operation
     */
    private static void showError(Dialog<ButtonType> dialog, Exception failure) {
        String text = failure.getMessage();
        Alert error = new Alert(Alert.AlertType.ERROR,
                text == null || text.isBlank() ? "Could not write the file." : text, ButtonType.OK);
        error.initOwner(dialog.getDialogPane().getScene().getWindow());
        error.showAndWait();
    }
}
