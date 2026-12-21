package de.neitzel.dnscheck.fx.view;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import de.neitzel.fx.i18n.Messages;
import de.neitzel.dnscheck.fx.ZoneFiles;
import de.neitzel.dnscheck.fx.model.RecordChange;
import de.neitzel.dnscheck.fx.model.RecordEditor;
import de.neitzel.dnscheck.fx.model.RecordRow;
import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import org.xbill.DNS.Type;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;

/** One details/edit dialog for stored entries, live records, removal markers and new records. */
public class RecordDialog extends Dialog<RecordChange> {
    /** IANA names mapped to the spelling understood by the bundled dnsjava version. */
    private static final Map<String, String> RECORD_TYPES = loadRecordTypes();

    /** Zone definition supplying defaults and validation context. */
    private final String zone;
    /** Existing row being edited, when present. */
    private final RecordRow original;
    /** Input for the DNS owner name. */
    private final TextField name = new TextField();
    /** Input for the record type. */
    private final ComboBox<String> type = new ComboBox<>();
    /** Input for expected record data. */
    private final TextArea rdata = new TextArea();
    /** Input for the record's TTL policy. */
    private final TextField ttl = new TextField();
    /** Input for the removal marker's data pattern. */
    private final TextField pattern = new TextField();
    /** Selects removal-marker editing. */
    private final CheckBox removal = new CheckBox();
    /** Selects persistence of the change in the local definition. */
    private final CheckBox store = new CheckBox();
    /** Selects applying the change to live DNS. */
    private final CheckBox online = new CheckBox();
    /** Displays validation failures while keeping the dialog open. */
    private final Label error = new Label();
    /** Tracks whether the current record can be edited. */
    private boolean editing;
    /** Last record change accepted by dialog validation. */
    private RecordChange validated;

    /**
     * Opens the record editor for the supplied owner, zone and optional row.
     *
     * @param owner parent window for modal UI
     * @param zone DNS zone to read, edit or reconcile
     * @param original existing record row, if editing an entry
     */
    public RecordDialog(Window owner, String zone, RecordRow original) {
        this(owner, zone, original, de.neitzel.dnscheck.fx.DnsCheckFxApp.languages(null).forClass(RecordDialog.class));
    }

    /**
     * Creates the record editor with the given localized resources.
     *
     * @param owner parent window for modal UI
     * @param zone DNS zone to read, edit or reconcile
     * @param original existing record row, if editing an entry
     * @param resources localized text used by the desktop UI
     */
    RecordDialog(Window owner, String zone, RecordRow original, Messages resources) {
        this.zone = zone;
        this.original = original;
        online.setText(resources.text("dialog.applyLive"));
        store.setText(resources.text("dialog.store"));
        removal.setText(resources.text("dialog.remove"));
        if (owner != null) initOwner(owner);
        setTitle(original == null ? resources.text("dialog.newRecord") : resources.text("dialog.details"));
        setResizable(true);
        RecordEditor draft = original == null ? new RecordEditor() : original.stored() != null
                ? RecordEditor.from(original.stored()) : new RecordEditor();
        if (original == null) {
            draft.setName("@");
            draft.setType("A");
        } else if (original.stored() == null) {
            draft.setName(original.live().nameFqdn());
            draft.setType(original.live().type());
            draft.setRdata(original.live().rdata());
            draft.setTtl(Long.toString(original.live().ttl()));
        }
        name.setText(draft.getName()); name.setId("recordName");
        initializeType(draft.getType());
        rdata.setText(draft.getRdata()); rdata.setId("recordRdata");
        rdata.setPrefRowCount(3); rdata.setWrapText(true);
        ttl.setText(draft.getTtl()); ttl.setId("recordTtl");
        ttl.setPromptText(resources.text("dialog.ttlHint"));
        pattern.setText(draft.getRdataPattern()); pattern.setId("recordPattern");
        pattern.setPromptText(resources.text("dialog.patternHint"));
        removal.setSelected(draft.isDeletionMarker()); removal.setId("recordRemoval");
        store.setSelected(original == null || original.stored() != null); store.setId("recordStore");
        online.setSelected(false); online.setId("recordOnline");
        GridPane fields = new GridPane();
        fields.setHgap(12); fields.setVgap(8);
        ColumnConstraints labels = new ColumnConstraints(115);
        ColumnConstraints inputs = new ColumnConstraints();
        inputs.setHgrow(Priority.ALWAYS);
        inputs.setMinWidth(0);
        fields.getColumnConstraints().addAll(labels, inputs);
        rdata.setMinWidth(0);
        fields.addRow(0, new Label(resources.text("dialog.name")), name);
        fields.addRow(1, new Label(resources.text("dialog.type")), type);
        fields.addRow(2, new Label(resources.text("dialog.value")), rdata);
        fields.addRow(3, new Label(resources.text("dialog.ttl")), ttl);
        fields.addRow(4, new Label(resources.text("dialog.pattern")), pattern);
        String details = original == null ? "New record in " + zone : original.status() + "\n"
                + (original.stored() == null ? "Not stored in the domain file."
                    : "File value: " + original.value() + "\nFile TTL policy: " + original.ttl())
                + (original.live() == null ? "\nNo live value available."
                    : "\nLive value: " + original.live().rdata() + "\nLive TTL: " + original.live().ttl());
        Label description = new Label(details);
        description.setWrapText(true); description.setId("recordDetails");
        Label behavior = new Label(resources.text("dialog.behavior"));
        behavior.setWrapText(true);
        error.setWrapText(true); error.getStyleClass().add("dns-error"); error.setId("recordError");
        VBox content = new VBox(12, description, fields, removal, store, online, behavior, error);
        content.setPadding(new Insets(12)); content.setPrefWidth(610);
        getDialogPane().setContent(content);
        ButtonType edit = new ButtonType(resources.text("dialog.edit"), ButtonBar.ButtonData.OTHER);
        ButtonType apply = new ButtonType(resources.text("dialog.apply"), ButtonBar.ButtonData.OK_DONE);
        getDialogPane().getButtonTypes().addAll(edit, apply, ButtonType.CANCEL);
        Button editButton = (Button) getDialogPane().lookupButton(edit);
        Button applyButton = (Button) getDialogPane().lookupButton(apply);
        editButton.setId("editRecordButton"); applyButton.setId("applyRecordButton");
        editing = original == null;
        boolean readOnly = original != null && original.readOnly();
        editButton.setDisable(editing || readOnly);
        applyButton.setDisable(!editing || readOnly);
        if (readOnly) description.setText(details + "\nSOA records are read-only.");
        editButton.addEventFilter(ActionEvent.ACTION, event -> {
            event.consume(); editing = true; updateFields(); editButton.setDisable(true); applyButton.setDisable(false);
        });
        removal.selectedProperty().addListener((observable, before, after) -> updateFields());
        applyButton.addEventFilter(ActionEvent.ACTION, event -> {
            try {
                RecordEditor value = new RecordEditor();
                value.setName(name.getText());
                value.setType(RECORD_TYPES.getOrDefault(type.getValue(), type.getValue()));
                value.setRdata(rdata.getText());
                value.setTtl(ttl.getText()); value.setDeletionMarker(removal.isSelected()); value.setRdataPattern(pattern.getText());
                validated = new RecordChange(original, ZoneFiles.validateRecord(zone, value.toSpec()),
                        store.isSelected(), online.isSelected());
            } catch (Exception failure) {
                validated = null; error.setText(failure.getMessage()); event.consume();
            }
        });
        setResultConverter(button -> button == apply ? validated : null);
        updateFields();
    }

    /**
     * Reads the shared list of selectable zone record types once, without network access.
     *
     * @return DNS type names and their corresponding validation inputs
     * @throws UncheckedIOException if the bundled catalog cannot be read
     */
    private static Map<String, String> loadRecordTypes() {
        var stream = RecordDialog.class.getResourceAsStream("/dns-record-types.json");
        try (var reader = new InputStreamReader(Objects.requireNonNull(stream), StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, new TypeToken<Map<String, String>>() {});
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }

    /**
     * Selects the current type by its DNS code so numeric and named aliases agree.
     *
     * @param initialType type from the stored record, live record or new record defaults
     */
    private void initializeType(String initialType) {
        type.setId("recordType");
        type.setMaxWidth(Double.MAX_VALUE);
        type.getItems().setAll(RECORD_TYPES.keySet().stream().sorted().toList());
        int code = Type.value(initialType, true);
        String current = code < 0 ? initialType : Type.string(code);
        String selected = RECORD_TYPES.entrySet().stream()
                .filter(entry -> entry.getValue().equals(current))
                .map(Map.Entry::getKey).findFirst().orElse(current);
        // Keep private or legacy types selectable only for the record that already uses them.
        if (!type.getItems().contains(selected)) type.getItems().add(selected);
        type.setValue(selected);
    }

    /** Updates enabled fields when edit mode, record kind or destinations change. */
    private void updateFields() {
        name.setEditable(editing); type.setDisable(!editing); rdata.setEditable(editing); ttl.setEditable(editing); pattern.setEditable(editing);
        removal.setDisable(!editing); store.setDisable(!editing); online.setDisable(!editing);
        rdata.setDisable(removal.isSelected()); ttl.setDisable(removal.isSelected()); pattern.setDisable(!removal.isSelected());
    }
}
