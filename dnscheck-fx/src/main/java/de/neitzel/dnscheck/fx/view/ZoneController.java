package de.neitzel.dnscheck.fx.view;

import de.neitzel.fx.i18n.Messages;
import de.neitzel.dnscheck.core.model.LiveZone;
import de.neitzel.dnscheck.core.model.ZoneDefinition;
import de.neitzel.dnscheck.core.reconcile.ZoneReconciliationResult;
import de.neitzel.dnscheck.fx.*;
import de.neitzel.dnscheck.fx.model.*;
import de.neitzel.fx.view.HasViewModel;
import de.neitzel.fx.view.Message;
import de.neitzel.fx.view.ViewModel;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.nio.file.Path;

/** A merged file/live record view with explicit popup editing and background network operations. */
@Singleton
public class ZoneController implements HasViewModel {
    /** Shared application state for directory, preferences and view services. */
    private final Desk desk;
    /** Local definition and live DNS operations used by this editor. */
    private final ZoneFiles zoneFiles;
    /** View model used to bind the current editor to its controls. */
    private ViewModel viewModel;
    /** Editable zone model displayed by this controller. */
    private ZoneEditor editor;
    /** Most recent live records used to merge the displayed rows. */
    private LiveZone liveSnapshot;
    /** Generation identifying the latest requested live refresh. */
    private long loadSequence;
    /** Whether this controller has already been disposed. */
    private boolean closed;
    /** Whether the tab is handling a pending close decision. */
    private boolean closing;
    /** Receives status from editor actions for display in the catalog. */
    private java.util.function.Consumer<String> status = text -> {};
    /** Whether an initial live read has been requested. */
    private boolean liveRequested;
    /** Outstanding editor operation observed during navigation and close. */
    private java.util.concurrent.CompletableFuture<Boolean> operation =
            java.util.concurrent.CompletableFuture.completedFuture(true);

    /** Localized strings used by the zone editor. */
    @FXML private Messages resources;
    /** Root node of the zone editor loaded from FXML. */
    @FXML private VBox zoneRoot;
    /** Indicator showing live DNS state and diagnostics. */
    @FXML private Label liveStatus;
    /** Selector for the local key used for zone operations. */
    @FXML private ComboBox<String> keyFileField;
    /** Previews reconciliation using the persisted file. */
    @FXML private Button dryRunFileButton;
    /** Reconciles live DNS using the persisted file. */
    @FXML private Button reconcileFileButton;
    /** Previews reconciliation using the editor action. */
    @FXML private Button dryRunButton;
    /** Applies reconciliation from the editor action. */
    @FXML private Button reconcileButton;
    /** Table control for merged local and live records. */
    @FXML private de.neitzel.fx.view.DataGrid<String, RecordRow> recordTable;
    /** Configures the NeitzelLib grid for record data and actions. */
    private ZoneRecordGrid records;

    /**
     * Connects a zone view to shared desktop and file services.
     *
     * @param desk desktop session and its shared services
     * @param zoneFiles file and DNS service for the local desktop catalog
     */
    @Inject
    public ZoneController(Desk desk, ZoneFiles zoneFiles) {
        this.desk = desk;
        this.zoneFiles = zoneFiles;
    }

    @Override
    public void setViewModel(ViewModel viewModel) {
        this.viewModel = viewModel;
        this.editor = desk.zone();
        liveSnapshot = null;
        records = new ZoneRecordGrid(recordTable, this::showRecord, desk.getGridConfiguration());
        records.grid().setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER && event.getTarget() == records.grid()) editRecord();
        });
        showRows();
        zoneRoot.setUserData(this);
        icon(dryRunFileButton, "zone.dryFile", "M2,1 H11 L15,5 V16 H2 Z M10,1 V6 H15 M5,9 H11 M5,12 H9");
        icon(reconcileFileButton, "zone.applyFile", "M2,1 H11 L15,5 V16 H2 Z M10,1 V6 H15 M5,10 L7,13 L12,8");
        icon(dryRunButton, "zone.dry", "M2,1 H13 L16,4 V16 H2 Z M5,1 V6 H12 V1 M5,16 V10 H12 V16");
        icon(reconcileButton, "zone.apply", "M8,1 L3,9 H8 L7,16 L14,6 H9 Z");
    }

    /**
     * Exposes the editable zone currently displayed by the tab.
     *
     * @return zone model attached to the current editor
     */
    ZoneEditor editor() { return editor; }

    /**
     * Sets the destination for user-visible status updates.
     *
     * @param status callback receiving editor status updates
     */
    void setStatus(java.util.function.Consumer<String> status) { this.status = status; }

    /**
     * Presents an editor failure through the configured status channel.
     *
     * @param error diagnostic explaining why an entry or action failed
     */
    void reportError(String error) { note(Message.Severity.ERROR, error); }

    /**
     * Refreshes the selectable TSIG key filenames.
     *
     * @param available key filenames available in the local directory
     */
    void refreshKeys(java.util.List<String> available) {
        String current = editor.getKeyFile();
        keyFileField.getItems().setAll(available);
        keyFileField.setValue(current);
    }

    /**
     * Sets a localized accessible label and graphical icon on a button.
     *
     * @param button control to configure
     * @param text accessible description of the action
     * @param path vector path used to draw the button icon
     */
    private void icon(Button button, String text, String path) {
        var graphic = new javafx.scene.shape.SVGPath();
        graphic.setContent(path);
        graphic.getStyleClass().add("zone-action-icon");
        button.setGraphic(graphic);
        button.accessibleTextProperty().bind(resources.localizer().localeProperty().map(locale -> resources.text(text)));
        button.setOnMouseEntered(event -> status.accept(button.getAccessibleText()));
        button.setOnMouseExited(event -> status.accept(""));
        button.focusedProperty().addListener((observable, previous, focused) -> status.accept(focused ? button.getAccessibleText() : ""));
    }

    /**
     * Reloads the backing definition after resolving outstanding edits.
     *
     * @param discard whether unsaved editor changes may be discarded
     */
    void reload(boolean discard) {
        if (closed) return;
        if (editor.isApplying()) {
            operation.thenRun(() -> reload(discard));
            return;
        }
        try {
            var definition = zoneFiles.readDefinition(Path.of(editor.getSourcePath()));
            if (editor.isDirty() && !discard) {
                if (!definition.equals(editor.getDiskDefinition())) {
                    note(Message.Severity.WARN, "Zone file changed on disk. Reload from disk to discard pending edits.");
                }
                return;
            }
            if (!definition.equals(editor.getDiskDefinition()) || discard) {
                editor.acceptDefinition(definition);
                Attributes.set(viewModel, "nameserver", definition.nameserver());
                Attributes.set(viewModel, "keyFile", definition.keyFile());
                showRows();
                if (liveRequested) refreshUsingSavedSettings();
            }
        } catch (IOException | RuntimeException failure) {
            note(Message.Severity.ERROR, text(failure));
        }
    }

    /** Replaces the editor contents with the current definition on disk. */
    @FXML public void reloadFromDisk() {
        if (editor.isDirty()) {
            Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION, resources.text("dialog.discardAsk"));
            if (zoneRoot.getScene() != null) confirmation.initOwner(zoneRoot.getScene().getWindow());
            if (confirmation.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
        }
        reload(true);
    }

    /** Remembers activation requested before the view is ready. */
    private boolean activationPending;
    /** Activates the tab and requests its initial live read when ready. */
    void activated() {
        if (liveRequested || activationPending || closed) return;
        activationPending = true;
        records.ready().whenComplete((ok,error) -> Platform.runLater(() -> {
            activationPending = false;
            if (!closed && error == null && !liveRequested) refreshLive();
        }));
    }

    /**
     * Blocks conflicting editor actions during a close decision.
     *
     * @param closing whether closing is in progress
     */
    void setClosing(boolean closing) {
        this.closing = closing;
        updateDisabled();
    }

    /** Updates action availability to reflect the editor and operation state. */
    private void updateDisabled() {
        zoneRoot.setDisable(closing || editor.isApplying());
    }

    /** Releases the editor and prevents late callbacks from changing its view. */
    void disposed() {
        status.accept("");
        closed = true;
        ++loadSequence;
        records.close();
    }

    /**
     * Exposes pending work to the close and navigation handlers.
     *
     * @return completion indicating whether the pending operation succeeded
     */
    java.util.concurrent.CompletionStage<Boolean> pendingOperation() { return operation; }

    /** Requests a background refresh of the authoritative record snapshot. */
    @FXML public void refreshLive() {
        if (!records.ready().toCompletableFuture().isDone() || records.ready().toCompletableFuture().isCompletedExceptionally()) {
            liveStatus.setText("Restore or reset grid settings before loading records."); return;
        }
        if (editor.isApplying()) return;
        if (editor.isDirty()) { note(Message.Severity.WARN, "Save zone settings before refreshing live DNS."); return; }
        refreshUsingSavedSettings();
    }

    /** Reads live DNS using the last saved server and key settings. */
    void refreshUsingSavedSettings() {
        if (closed) return;
        if (!records.ready().toCompletableFuture().isDone() || records.ready().toCompletableFuture().isCompletedExceptionally()) {
            activated(); return;
        }
        if (editor.isApplying()) return;
        liveRequested = true;
        ZoneEditor opened = editor;
        ZoneDefinition definition = definition();
        long sequence = ++loadSequence;
        liveSnapshot = null;
        showRows();
        liveStatus.setText(resources.text("zone.loading", definition.nameserver()));
        Thread.startVirtualThread(() -> {
            try {
                LiveZone loaded = zoneFiles.readLive(definition);
                Platform.runLater(() -> {
                    if (!current(opened, sequence)) return;
                    liveSnapshot = loaded;
                    liveStatus.setText("Live DNS from " + definition.nameserver() + ": " + loaded.records().size() + " records (SOA is read-only).");
                    showRows();
                });
            } catch (Exception failure) {
                Platform.runLater(() -> {
                    if (!current(opened, sequence)) return;
                    liveSnapshot = null;
                    liveStatus.setText("Live DNS unavailable: " + text(failure) + ". Showing domain-file entries only.");
                    showRows();
                });
            }
        });
    }

    /**
     * Checks whether an asynchronous result still belongs to the current editor generation.
     *
     * @param opened editor associated with the original asynchronous request
     * @param sequence generation recorded when the operation was requested
     * @return whether the response may still update this view
     */
    private boolean current(ZoneEditor opened, long sequence) {
        return editor == opened && !closed && sequence == loadSequence;
    }

    /**
     * Builds the definition used by the current operation.
     *
     * @return current definition used for the zone operation
     */
    private ZoneDefinition definition() {
        return editor.getDiskDefinition() == null ? editor.toDefinition() : editor.getDiskDefinition();
    }

    /** Refreshes the grid from the local definition and latest live data. */
    private void showRows() {
        var merged = RecordRow.merge(definition(), liveSnapshot);
        records.show(merged);
        // Mutate the shared observable list installed by the ViewModel.
        @SuppressWarnings("unchecked")
        var rows = (javafx.collections.ObservableList<RecordRow>) viewModel.property("recordRows").getValue();
        rows.setAll(merged);
    }

    /** Opens the dialog for a new DNS record or removal marker. */
    @FXML public void addRecord() { showRecord(null); }
    /** Opens the selected record for inspection or editing. */
    @FXML public void editRecord() {
        RecordRow selected = records.grid().selectedElementProperty().get();
        if (selected == null) { note(Message.Severity.WARN, "Select a record to view its details."); return; }
        showRecord(selected);
    }

    /**
     * Builds the dialog for a new or existing grid row.
     *
     * @param row row to edit, or null when creating a new record
     * @return initialized record dialog
     */
    protected RecordDialog dialog(RecordRow row) {
        return new RecordDialog(zoneRoot.getScene() == null ? null : zoneRoot.getScene().getWindow(), editor.getZone(), row, resources.localizer().forClass(RecordDialog.class));
    }

    /**
     * Shows the record dialog and applies a confirmed edit.
     *
     * @param row record to display or edit
     */
    private void showRecord(RecordRow row) {
        if (editor.isApplying()) return;
        if (editor.isDirty()) { note(Message.Severity.WARN, "Save zone settings before editing records."); return; }
        dialog(row).showAndWait().ifPresent(this::apply);
    }

    /**
     * Executes the selected file and live-DNS portions of a record edit.
     *
     * @param request confirmed record edit and its selected destinations
     */
    private void apply(RecordChange request) {
        final Path directory;
        try { directory = desk.requireLoadedDirectory(); }
        catch (RuntimeException failure) { note(Message.Severity.ERROR, text(failure)); return; }
        ZoneEditor opened = editor;
        ZoneDefinition expected = definition();
        if (!expected.sourcePath().toAbsolutePath().getParent().equals(directory)) {
            note(Message.Severity.ERROR, "Reload the domain before editing records."); return;
        }
        ++loadSequence; // An older AXFR must not overwrite the result of this edit.
        operation = new java.util.concurrent.CompletableFuture<>();
        opened.setApplying(true);
        updateDisabled();
        note(Message.Severity.INFO, request.online() ? "Applying record change…" : "Saving file entry…");
        Thread.startVirtualThread(() -> {
            try {
                ZoneFiles.MutationResult result = zoneFiles.applyRecord(expected, request);
                Platform.runLater(() -> {
                    opened.setApplying(false);
                    if (closed || editor != opened) return;
                    updateDisabled();
                    opened.acceptDefinition(result.definition());
                    if (result.onlineAttempted()) {
                        liveSnapshot = result.live();
                        liveStatus.setText(result.live() == null ? "Live state is unconfirmed. Refresh live DNS to inspect it."
                                : "Live DNS refreshed: " + result.live().records().size() + " records.");
                    }
                    showRows();
                    note(result.onlineAttempted() && !result.onlineApplied() ? Message.Severity.ERROR
                            : result.onlineAttempted() && result.live() == null ? Message.Severity.WARN : Message.Severity.INFO, result.message());
                    operation.complete(!result.onlineAttempted() || result.onlineApplied());
                });
            } catch (Exception failure) {
                Platform.runLater(() -> {
                    opened.setApplying(false);
                    if (closed || editor != opened) return;
                    updateDisabled();
                    note(Message.Severity.ERROR, text(failure));
                    operation.complete(false);
                });
            }
        });
    }

    /** Writes the editor draft to the local definition. */
    @FXML public void save() {
        if (editor.isApplying()) return;
        if (write()) { note(Message.Severity.INFO, "Zone settings saved."); refreshLive(); }
    }
    /** Previews the editor's reconciliation plan. */
    @FXML public void dryRun() { run(true, true); }
    /** Applies the editor's reconciliation plan. */
    @FXML public void reconcile() { run(false, true); }
    /** Previews reconciliation against the saved definition. */
    @FXML public void dryRunFile() { run(true, false); }
    /** Applies reconciliation against the saved definition. */
    @FXML public void reconcileFile() { run(false, false); }

    /**
     * Runs the chosen reconciliation mode with optional persistence beforehand.
     *
     * @param dryRun whether to compute changes without writing them to DNS
     * @param saveFirst whether to persist the draft before reconciliation
     */
    private void run(boolean dryRun, boolean saveFirst) {
        if (editor.isApplying()) { note(Message.Severity.WARN, "A record operation is already running."); return; }
        final Path directory;
        try { directory = desk.requireLoadedDirectory(); }
        catch (RuntimeException failure) { note(Message.Severity.ERROR, text(failure)); return; }
        if (saveFirst && !write()) return;
        ZoneEditor opened = editor;
        operation = new java.util.concurrent.CompletableFuture<>();
        opened.setApplying(true);
        updateDisabled();
        ++loadSequence;
        note(Message.Severity.INFO, dryRun ? "Dry-run…" : "Reconciling…");
        Thread.startVirtualThread(() -> {
            ZoneReconciliationResult result;
            try { result = zoneFiles.reconcile(directory, opened.getZone(), dryRun); }
            catch (RuntimeException failure) { result = ZoneReconciliationResult.failed(opened.getZone(), text(failure)); }
            ZoneReconciliationResult completed = result;
            Platform.runLater(() -> {
                opened.setApplying(false);
                if (closed || editor != opened) return;
                updateDisabled();
                note(OutcomeText.severity(completed.outcome()), OutcomeText.of(completed));
                if (!opened.isDirty()) refreshLive();
                operation.complete(OutcomeText.severity(completed.outcome()) != Message.Severity.ERROR);
            });
        });
    }

    /**
     * Writes local changes and reports whether the operation succeeded.
     *
     * @return whether the file write succeeded
     */
    private boolean write() {
        try { zoneFiles.save(editor); return true; }
        catch (RuntimeException | IOException failure) { note(Message.Severity.ERROR, text(failure)); return false; }
    }
    /**
     * Publishes localized action feedback with the specified severity.
     *
     * @param severity severity assigned to the status message
     * @param message diagnostic or progress text shown to the operator
     */
    private void note(Message.Severity severity, String message) {
        viewModel.addMessage(new Message(severity, message, "records"));
        Attributes.set(viewModel, "outcome", message);
    }
    /**
     * Extracts a diagnostic for a failed zone operation.
     *
     * @param failure cause of the failed operation
     * @return readable failure message
     */
    private static String text(Exception failure) {
        return failure.getMessage() == null || failure.getMessage().isBlank() ? failure.getClass().getSimpleName() : failure.getMessage();
    }
}
