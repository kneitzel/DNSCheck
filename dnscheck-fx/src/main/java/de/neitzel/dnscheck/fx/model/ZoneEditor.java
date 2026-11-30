package de.neitzel.dnscheck.fx.model;

import de.neitzel.dnscheck.core.model.RecordSpec;
import de.neitzel.dnscheck.core.model.ZoneDefinition;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** A local definition being edited. The original source path is retained on save. */
@Getter
@Setter
public class ZoneEditor {

    /** Creates an instance of {@code ZoneEditor}. */
    public ZoneEditor() {}

    /** Zone name in the current editor draft. */
    private String zone = "";
    /** Authoritative server selected for this zone. */
    private String nameserver = "";
    /** Local key filename used for authenticated DNS operations. */
    private String keyFile = "";
    /** File from which the editor loaded its definition. */
    private String sourcePath = "";
    /** Editable expected records in the local definition. */
    private List<RecordEditor> records = new ArrayList<>();
    /** Rows combining the local definition with available live DNS. */
    private List<RecordRow> recordRows = new ArrayList<>();
    /** Latest result message for this editor. */
    private String outcome = "";
    /** Indicates an operation that temporarily prevents conflicting edits. */
    private boolean applying;
    /** Last definition read from the backing file. */
    @Setter(AccessLevel.NONE)
    private ZoneDefinition diskDefinition;
    /** Baseline used for comparing the current draft with saved content. */
    @Getter(AccessLevel.NONE)
    @Setter(AccessLevel.NONE)
    private ZoneDefinition savedDefinition;

    /**
     * Creates an editable model initialized from a local zone definition.
     *
     * @param definition local zone definition used for this operation
     * @return editable copy initialized from the zone definition
     */
    public static ZoneEditor from(ZoneDefinition definition) {
        ZoneEditor editor = new ZoneEditor();
        editor.setZone(definition.zone());
        editor.setNameserver(definition.nameserver());
        editor.setKeyFile(definition.keyFile());
        editor.setSourcePath(definition.sourcePath().toString());
        editor.setRecords(new ArrayList<>(definition.records().stream().map(RecordEditor::from).toList()));
        editor.markSaved();
        editor.diskDefinition = definition;
        return editor;
    }

    /** Updates the saved baseline after a successful write. */
    public void markSaved() {
        savedDefinition = toDefinition();
        diskDefinition = savedDefinition;
    }

    /**
     * Accept a completed record operation without replacing the editor's ViewModel identity.
     *
     * @param definition local zone definition used for this operation
     */
    public void acceptDefinition(ZoneDefinition definition) {
        nameserver = definition.nameserver();
        keyFile = definition.keyFile();
        records.clear();
        definition.records().stream().map(RecordEditor::from).forEach(records::add);
        markSaved();
        diskDefinition = definition;
    }

    /**
     * Checks whether the editor now differs from its saved definition.
     *
     * @return whether the draft contains unsaved changes
     */
    public boolean isDirty() {
        try {
            return !toDefinition().equals(savedDefinition);
        } catch (RuntimeException invalidEdits) {
            return true;
        }
    }

    /**
     * Builds a zone definition from the current editor values.
     *
     * @return current draft as a zone definition
     */
    public ZoneDefinition toDefinition() {
        String server = nameserver == null ? "" : nameserver.trim();
        String key = keyFile == null ? "" : keyFile.trim();
        List<RecordSpec> specs = new ArrayList<>();
        int index = 1;
        for (RecordEditor record : records) {
            try {
                specs.add(record.toSpec());
            } catch (RuntimeException failure) {
                String detail = failure.getMessage() == null ? "invalid record" : failure.getMessage();
                throw new IllegalArgumentException("Record " + index + ": " + detail, failure);
            }
            index++;
        }
        return new ZoneDefinition(zone, server, key, specs, Path.of(sourcePath));
    }

}
