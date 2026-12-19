package de.neitzel.dnscheck.fx.view;

import de.neitzel.dnscheck.fx.DnsCheckViews;
import de.neitzel.fx.i18n.LanguageMenu;
import de.neitzel.fx.i18n.Messages;
import de.neitzel.dnscheck.fx.Attributes;
import de.neitzel.dnscheck.fx.Desk;
import de.neitzel.dnscheck.fx.DnsCheckFxApp;
import de.neitzel.injection.ApplicationContext;
import de.neitzel.dnscheck.fx.FolderLayout;
import de.neitzel.dnscheck.fx.LocalFileImport;
import de.neitzel.dnscheck.fx.RecentDirectories;
import de.neitzel.dnscheck.fx.UnsavedChanges;
import de.neitzel.dnscheck.fx.ZoneFiles;
import de.neitzel.dnscheck.fx.model.CatalogEntryModel;
import de.neitzel.fx.docking.*;
import de.neitzel.fx.view.HasViewModel;
import de.neitzel.fx.view.ViewLoader;
import de.neitzel.fx.view.ViewModelContext;
import de.neitzel.fx.view.ViewModel;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.fxml.FXML;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.TransferMode;
import javafx.util.Duration;
import javafx.stage.DirectoryChooser;
import javafx.stage.Stage;
import javafx.stage.Screen;
import javafx.stage.WindowEvent;

import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.concurrent.CompletableFuture;

/** Manages navigation between local folders and their docked zone editors. */
@Singleton
public class CatalogController implements HasViewModel {
    /** Docking group identifier used for open zone editor tabs. */
    private static final DockTarget EDITORS = new DockTarget.Area(new DockAreaId("editors"));
    /** Shared desktop state and services used by catalog actions. */
    private final Desk desk;
    /** Reads and writes the selected folder's zone definitions. */
    private final ZoneFiles zoneFiles;
    /** User settings and history used by the recent-folders menu. */
    private final RecentDirectories recentDirectories;
    /** Open zone controllers indexed by their docking identities. */
    private final Map<DockableId, ZoneController> editors = new LinkedHashMap<>();
    /** Reads and writes per-folder docking state. */
    private final FolderLayout layouts = new FolderLayout();
    /** Validates and stages dropped or pasted local files. */
    private final LocalFileImport imports = new LocalFileImport();
    /** Debounces persistence of window and docking changes. */
    private final PauseTransition saveDelay = new PauseTransition(Duration.millis(250));
    /** View model bound to the catalog's controls. */
    private ViewModel viewModel;
    /** Context used when constructing docked zone views. */
    private ApplicationContext tabContext;
    /** Directory to which the displayed catalog belongs. */
    private Path workingFolder;
    /** Suppresses persistence callbacks while restoring a saved layout. */
    private boolean installingLayout;
    /** Folder waiting for running operations or close decisions. */
    private Path pendingFolder;
    /** Catalog contents staged for a pending directory switch. */
    private List<CatalogEntryModel> pendingEntries;
    /** Current catalog status text. */
    private String status = "";
    /** Feedback for the operator's most recent action. */
    private String actionStatus = "";
    /** Diagnostic retained when docking-state persistence fails. */
    private String layoutFailure = "";
    /** Docking manager hosting the zone editors. */
    private DockingManager docking;
    /** Main application window for native dialogs and layout persistence. */
    private Stage stage;
    /** Shares palette selection across the main and owned windows. */
    private de.neitzel.dnscheck.fx.DnsThemes themes;

    /** Split pane separating the folder catalog from its editors. */
    @FXML private SplitPane catalogSplit;
    /** Lists local zone definitions and their load status. */
    @FXML private ListView<CatalogEntryModel> zonesList;
    /** Lists TSIG key files available in the folder. */
    @FXML private ListView<String> keysList;
    /** Heading for the zone definitions list. */
    @FXML private Label zonesHeading;
    /** Heading for the available TSIG keys. */
    @FXML private Label keysHeading;
    /** Container in which the docked editor area is installed. */
    @FXML private DockPane editorHost;
    /** Localized strings for catalog menus and diagnostics. */
    @FXML private Messages resources;
    /** Application menu bar supplied by FXML. */
    @FXML private MenuBar fileMenuBar;
    /** Menu populated from existing recently opened folders. */
    @FXML private Menu recentMenu;
    /** Palette selector in the application menu. */
    @FXML private Menu themeMenu;
    /** Displays failures applying the selected palette. */
    @FXML private Label themeMessage;
    /** Opens the local zone creation dialog. */
    @FXML private Button newZoneButton;
    /** Opens the TSIG key import dialog. */
    @FXML private Button addKeyButton;
    /** Displays catalog and action feedback. */
    @FXML private Label statusLabel;

    /**
     * Connects the catalog to desktop state, file operations and folder history.
     *
     * @param desk desktop session and its shared services
     * @param zoneFiles file and DNS service for the local desktop catalog
     * @param recentDirectories user settings containing recently opened folders
     */
    @Inject
    public CatalogController(Desk desk, ZoneFiles zoneFiles, RecentDirectories recentDirectories) {
        this.desk = desk;
        this.zoneFiles = zoneFiles;
        this.recentDirectories = recentDirectories;
    }

    @Override
    public void setViewModel(ViewModel viewModel) {
        this.viewModel = viewModel;
        sizeAddButton(newZoneButton, zonesHeading);
        sizeAddButton(addKeyButton, keysHeading);
        zonesList.setCellFactory(list -> new ListCell<>() {
            @Override protected void updateItem(CatalogEntryModel entry, boolean empty) {
                super.updateItem(entry, empty);
                setText(empty || entry == null ? null : entry.getZone()
                        + (entry.isValid() ? "" : "\n" + entry.getError()));
                setWrapText(true);
                setOnMouseClicked(empty || entry == null ? null : event -> {
                    if (event.getButton() == javafx.scene.input.MouseButton.PRIMARY) open(entry);
                });
            }
        });
        zonesList.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) open();
        });
        refreshRecent();
        acceptFileDrops(catalogSplit.getParent() == null ? catalogSplit : catalogSplit.getParent());
        catalogSplit.getDividers().getFirst().positionProperty().addListener(observable -> scheduleSave());
        saveDelay.setOnFinished(event -> {
            if (stage.isShowing()) saveLayout(docking.snapshot());
        });
    }

    /**
     * Sizes the add control to accompany its list heading.
     *
     * @param button control to configure
     * @param heading section heading whose size guides the add button
     */
    private static void sizeAddButton(Button button, Label heading) {
        button.minHeightProperty().bind(heading.heightProperty());
        button.prefHeightProperty().bind(heading.heightProperty());
        button.maxHeightProperty().bind(heading.heightProperty());
        button.minWidthProperty().bind(heading.heightProperty());
        button.prefWidthProperty().bind(heading.heightProperty());
        button.maxWidthProperty().bind(heading.heightProperty());
    }

    /**
     * Sets up catalog actions and initial content for the main stage.
     *
     * @param stage window owned by the application
     */
    public void start(Stage stage) {
        this.stage = stage;
        var languages = resources.localizer();
        fileMenuBar.getMenus().add(LanguageMenu.create(languages, () -> stage,
                locale -> {
                    try {
                        recentDirectories.rememberLanguage(locale);
                    } catch (IOException failure) {
                        note(text(failure));
                    }
                }, java.util.Locale.ENGLISH, java.util.Locale.GERMAN));
        var about = new MenuItem();
        about.textProperty().bind(resources.observable("catalog.about"));
        about.setOnAction(event -> showAbout());
        var help = new Menu();
        help.textProperty().bind(resources.observable("catalog.help"));
        help.getItems().add(about);
        fileMenuBar.getMenus().add(help);
        fileMenuBar.setUseSystemMenuBar(System.getProperty("os.name").startsWith("Mac"));
        var file = fileMenuBar.getMenus().getFirst();
        file.textProperty().bind(resources.observable("catalog.file"));
        file.getItems().get(0).textProperty().bind(resources.observable("catalog.open"));
        file.getItems().get(1).textProperty().bind(resources.observable("catalog.reload"));
        recentMenu.textProperty().bind(resources.observable("catalog.recent"));
        themeMenu.textProperty().bind(resources.observable("catalog.theme"));
        fileMenuBar.getMenus().get(1).textProperty().bind(resources.observable("catalog.view"));
        zonesHeading.textProperty().bind(resources.observable("catalog.zones"));
        keysHeading.textProperty().bind(resources.observable("catalog.keys"));
        themes = new de.neitzel.dnscheck.fx.DnsThemes(recentDirectories);
        themes.install(stage.getScene(), themeMenu);
        themeMessage.textProperty().bind(themes.messageProperty());
        themeMessage.managedProperty().bind(themeMessage.textProperty().isNotEmpty());
        themeMessage.visibleProperty().bind(themeMessage.managedProperty());
        stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> themes.close());
        tabContext = new ApplicationContext(DnsCheckFxApp.class) {
            @Override public <T> T getComponent(Class<? extends T> type) {
                if (type == ZoneController.class) return type.cast(new ZoneController(desk, zoneFiles));
                return desk.context().getComponent(type);
            }
        };
        stage.xProperty().addListener(observable -> scheduleSave());
        stage.yProperty().addListener(observable -> scheduleSave());
        stage.widthProperty().addListener(observable -> scheduleSave());
        stage.heightProperty().addListener(observable -> scheduleSave());
        stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> saveDelay.stop());
        attach();
        String initial = desk.catalog().getDirectory();
        if (!initial.isBlank() && openDirectory(Path.of(initial))) return;
        Attributes.set(viewModel, "directory", "");
        Platform.runLater(this::browse);
    }

    /** Shows build and runtime details without consulting the open zone catalog. */
    private void showAbout() {
        var dialog = new Alert(Alert.AlertType.INFORMATION);
        dialog.initOwner(stage);
        dialog.setTitle(resources.text("catalog.about"));
        dialog.setHeaderText("DNSCheck " + ResourceBundle.getBundle("de.neitzel.dnscheck.fx.Build").getString("version"));
        dialog.setContentText(resources.text("catalog.about.description")
                + "\n\n© 2026 Konrad Neitzel · MIT"
                + "\nJava " + System.getProperty("java.version") + " · JavaFX " + System.getProperty("javafx.version"));
        dialog.show();
    }

    /** Connects the catalog's model and FXML controls. */
    private void attach() {
        DockLayout layout = new DockLayout();
        layout.setCenter(new DockGroupDefinition("editors"));
        editorHost.setInitialLayout(layout);
        DockingOptions options = new DockingOptions();
        options.setResourceBundle(resources);
        options.setFallbackTarget(EDITORS);
        options.setFloatingWindowCustomizer(window -> window.setTitle("DNSCheck"));
        options.setBeforeShutdown(request -> {
            if (request.reason() == ShutdownReason.MANAGER_ONLY && pendingFolder != null) {
                try {
                    pendingEntries = zoneFiles.load(pendingFolder);
                } catch (IOException | RuntimeException failure) {
                    note("Could not open " + pendingFolder + ": " + text(failure));
                    return CompletableFuture.completedFuture(ShutdownDecision.CANCEL);
                }
            }
            saveDelay.stop();
            saveLayout(request.snapshot());
            if (request.reason() == ShutdownReason.MAIN_WINDOW && desk.getGridConfiguration() != null)
                return closeGridConfiguration();
            return CompletableFuture.completedFuture(ShutdownDecision.PROCEED);
        });
        docking = DockingManager.attach(stage, editorHost, options);
        docking.activeDockableProperty().addListener((observable, previous, active) -> {
            ZoneController editor = active == null ? null : editors.get(active.getId());
            desk.edit(editor == null ? null : editor.editor());
            if (editor != null) editor.activated();
        });
        docking.layoutProperty().addListener((observable, previous, current) -> {
            if (docking.closingScopeProperty().get() == null) showVisibleEditors();
            scheduleSave();
        });
        docking.closingScopeProperty().addListener((observable, previous, current) -> {
            editors.forEach((id, editor) -> editor.setClosing(current != null && current.dockableIds().contains(id)));
            if (current == null && previous != null
                    && (previous.kind() == CloseScope.Kind.TAB || previous.kind() == CloseScope.Kind.FLOATING_WINDOW)) {
                showVisibleEditors();
                scheduleSave();
            }
        });
    }

    /**
     * Flushes shared grid preferences and obtains the shutdown decision.
     *
     * @return asynchronous decision for the pending shutdown
     */
    private java.util.concurrent.CompletionStage<ShutdownDecision> closeGridConfiguration() {
        CompletableFuture<ShutdownDecision> answer = new CompletableFuture<>();
        attemptGridSettingsClose(answer);
        return answer;
    }

    /**
     * Continues the close decision after a grid settings write or a retry.
     *
     * @param answer completion used to report the shutdown decision
     */
    private void attemptGridSettingsClose(CompletableFuture<ShutdownDecision> answer) {
        desk.getGridConfiguration().closeAsync().whenComplete((ok,error) -> Platform.runLater(() -> {
            if (error == null) { answer.complete(ShutdownDecision.PROCEED); return; }
            ButtonType retry = new ButtonType(resources.text("dialog.retry"), ButtonBar.ButtonData.OK_DONE);
            ButtonType without = new ButtonType(resources.text("dialog.quitWithoutSaving"), ButtonBar.ButtonData.OTHER);
            ButtonType cancel = new ButtonType(resources.text("dialog.cancelQuit"), ButtonBar.ButtonData.CANCEL_CLOSE);
            Alert alert = new Alert(Alert.AlertType.ERROR,
                    "Grid settings could not be saved: " + text(error) + "\nZone edits and DNS operations retain their own checks.",
                    retry, without, cancel);
            alert.setTitle(resources.text("dialog.unsavedGrid"));
            alert.setHeaderText(resources.text("dialog.finishQuit"));
            alert.initOwner(stage);
            alert.setOnHidden(event -> {
                if (alert.getResult() == retry) attemptGridSettingsClose(answer);
                else if (alert.getResult() == without) desk.getGridConfiguration().discardAndCloseAsync()
                        .whenComplete((ignored,failure) -> Platform.runLater(() -> {
                            if (failure != null) note("Could not close grid settings: " + text(failure));
                            answer.complete(failure == null ? ShutdownDecision.PROCEED : ShutdownDecision.CANCEL);
                        }));
                else answer.complete(ShutdownDecision.CANCEL);
            });
            alert.show();
        }));
    }

    /** Debounces writing the current folder's view arrangement. */
    private void scheduleSave() {
        if (!installingLayout && workingFolder != null && docking != null && stage.isShowing()
                && docking.closingScopeProperty().get() == null) saveDelay.playFromStart();
    }

    /**
     * Persists the supplied dock snapshot and window geometry.
     *
     * @param snapshot state captured before refreshing or restoring the view
     */
    private void saveLayout(LayoutSnapshot snapshot) {
        if (workingFolder == null) return;
        try {
            layouts.write(workingFolder, new FolderLayout.Saved(snapshot,
                    catalogSplit.getItems().getFirst().getLayoutBounds().getWidth(),
                    new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight())));
        } catch (IOException | RuntimeException failure) {
            layoutFailure = "Could not save the layout for " + workingFolder.getFileName() + ": " + text(failure);
            note(layoutFailure);
        }
    }

    /** Restores saved editor placement for the working directory. */
    private void restoreLayout() {
        installingLayout = true;
        try {
            catalogSplit.setDividerPosition(0, 0.22);
            var saved = layouts.read(workingFolder).orElse(null);
            if (saved == null || saved.layout() == null) return;
            LayoutSnapshot snapshot = saved.layout();
            RestoreResult result = docking.restore(snapshot, id -> desk.catalog().getEntries().stream()
                    .filter(entry -> entry.isValid() && entry.getZone().equals(id.value()))
                    .findFirst().<DockableResolution>map(entry -> {
                        try {
                            return new DockableResolution.Available(createDockable(id, entry));
                        } catch (RuntimeException missing) {
                            return new DockableResolution.Missing();
                        }
                    }).orElseGet(DockableResolution.Missing::new));
            if (result instanceof RestoreResult.Applied) {
                restoreMainWindow(saved.mainWindow());
                if (Double.isFinite(saved.sidebarWidth()) && saved.sidebarWidth() > 0 && stage.getWidth() > 0) {
                    catalogSplit.setDividerPosition(0, Math.min(0.85, saved.sidebarWidth() / stage.getWidth()));
                }
                showVisibleEditors();
            }
        } catch (IOException | RuntimeException unavailable) {
            // Layout is best effort. The attached manager already has the default arrangement.
        } finally {
            installingLayout = false;
        }
    }

    /**
     * Applies saved window position and size to the main stage.
     *
     * @param bounds saved main-window bounds
     */
    private void restoreMainWindow(Rectangle2D bounds) {
        if (bounds == null || !Double.isFinite(bounds.getMinX()) || !Double.isFinite(bounds.getMinY())
                || !Double.isFinite(bounds.getWidth()) || !Double.isFinite(bounds.getHeight())
                || bounds.getWidth() < 320 || bounds.getHeight() < 240) return;
        var screens = Screen.getScreensForRectangle(bounds);
        if (screens.isEmpty()) return;
        Rectangle2D visible = screens.getFirst().getVisualBounds();
        double width = Math.min(bounds.getWidth(), visible.getWidth());
        double height = Math.min(bounds.getHeight(), visible.getHeight());
        stage.setWidth(width);
        stage.setHeight(height);
        stage.setX(Math.clamp(bounds.getMinX(), visible.getMinX(), visible.getMaxX() - width));
        stage.setY(Math.clamp(bounds.getMinY(), visible.getMinY(), visible.getMaxY() - height));
    }

    /** Activates the editors that are visible in the restored layout. */
    private void showVisibleEditors() {
        for (var window : docking.snapshot().windows()) {
            for (var root : window.roots()) activateVisible(root.branch());
        }
    }

    /**
     * Visits active editor tabs in a docking layout branch.
     *
     * @param branch docking branch whose visible editors are visited
     */
    private void activateVisible(LayoutSnapshot.Branch branch) {
        if (branch instanceof LayoutSnapshot.Split split) {
            activateVisible(split.first());
            activateVisible(split.second());
        } else if (branch instanceof LayoutSnapshot.Group group && !group.collapsed()) {
            ZoneController editor = editors.get(group.selected());
            if (editor != null) editor.activated();
        }
    }

    /** Prompts for another local folder and attempts to open it. */
    @FXML public void browse() {
        Path selected = chooseDirectory();
        if (selected != null) openDirectory(selected);
    }

    /**
     * Obtains the operator's folder selection.
     *
     * @return selected directory or null on cancellation
     */
    protected Path chooseDirectory() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle(resources.text("dialog.openDirectory"));
        if (!desk.catalog().getDirectory().isBlank()) {
            var current = desk.requestedDirectory().toFile();
            if (current.isDirectory()) chooser.setInitialDirectory(current);
        }
        var selected = chooser.showDialog(stage);
        return selected == null ? null : selected.toPath();
    }

    /** Rescans the active directory and refreshes editors from disk subject to unsaved changes. */
    @FXML public void reload() {
        if (desk.catalog().getDirectory().isBlank()) return;
        try {
            List<CatalogEntryModel> loaded = zoneFiles.load(desk.requireLoadedDirectory());
            refreshCatalog(loaded);
            List<String> keys = imports.keyFiles(workingFolder);
            for (ZoneController editor : editors.values()) {
                editor.refreshKeys(keys);
                editor.reload(false);
                loaded.stream().filter(entry -> !entry.isValid() && entry.getZone().equals(editor.editor().getZone()))
                        .findFirst().ifPresent(entry -> editor.reportError(entry.getError()));
            }
        } catch (IOException | RuntimeException failure) {
            note(text(failure));
        }
    }

    /**
     * Scans a requested folder and coordinates the switch with open editors.
     *
     * @param requested directory selected for opening
     * @return whether the folder-open request was accepted
     */
    public boolean openDirectory(Path requested) {
        if (pendingFolder != null) return false;
        try {
            Path directory = requested.toRealPath();
            List<CatalogEntryModel> loaded = zoneFiles.load(directory);
            if (directory.equals(workingFolder)) {
                reload();
                return true;
            }
            if (workingFolder == null) {
                useDirectory(directory, loaded);
            } else {
                pendingFolder = directory;
                docking.requestManagerClose().thenAccept(result -> {
                    List<CatalogEntryModel> refreshed = pendingEntries;
                    pendingFolder = null;
                    pendingEntries = null;
                    if (result instanceof CloseResult.Closed && refreshed != null && stage.isShowing()) {
                        attach();
                        useDirectory(directory, refreshed);
                    } else {
                        scheduleSave();
                    }
                });
            }
            return true;
        } catch (IOException | RuntimeException failure) {
            note(text(failure));
            return false;
        }
    }

    /**
     * Commits a loaded folder and its entries to the desktop session.
     *
     * @param directory local folder containing zone definitions and keys
     * @param loaded result of loading the local folder or view
     */
    private void useDirectory(Path directory, List<CatalogEntryModel> loaded) {
        workingFolder = directory;
        Attributes.set(viewModel, "directory", directory.toString());
        desk.catalogLoaded(directory);
        refreshCatalog(loaded);
        newZoneButton.setDisable(false);
        addKeyButton.setDisable(false);
        note(layoutFailure);
        layoutFailure = "";
        restoreLayout();
        try {
            recentDirectories.remember(directory);
        } catch (IOException | RuntimeException failure) {
            note("Folder opened, but recent history could not be saved: " + text(failure));
        }
        refreshRecent();
    }

    /**
     * Replaces the catalog rows from the completed directory scan.
     *
     * @param entries entries obtained from the folder scan
     */
    private void refreshCatalog(List<CatalogEntryModel> entries) {
        desk.catalog().setEntries(entries);
        zonesList.getItems().setAll(entries);
        try {
            keysList.getItems().setAll(imports.keyFiles(workingFolder));
        } catch (IOException | RuntimeException failure) {
            keysList.getItems().clear();
            note("Could not list keys: " + text(failure));
        }
    }

    /** Rebuilds the recent-folders menu from current settings. */
    @FXML public void refreshRecent() {
        recentMenu.getItems().clear();
        try {
            for (Path directory : recentDirectories.existingDirectories()) {
                MenuItem item = new MenuItem(directory.toString());
                item.setMnemonicParsing(false);
                item.setOnAction(event -> openDirectory(directory));
                recentMenu.getItems().add(item);
            }
            if (recentMenu.getItems().isEmpty()) recentPlaceholder(resources.text("dialog.noRecent"));
        } catch (IOException | RuntimeException failure) {
            recentPlaceholder(resources.text("dialog.recentUnavailable"));
            note("Could not read recent folders: " + text(failure));
        }
    }

    /**
     * Shows an inactive menu item when recent folders cannot be listed.
     *
     * @param text message replacing unavailable history entries
     */
    private void recentPlaceholder(String text) {
        MenuItem item = new MenuItem(text);
        item.setDisable(true);
        recentMenu.getItems().setAll(item);
    }

    /** Opens the zone currently selected in the catalog. */
    public void open() {
        var selected = zonesList.getSelectionModel().getSelectedItem();
        if (selected != null) open(selected);
    }

    /**
     * Activates the existing zone editor or creates a docked editor for the entry.
     *
     * @param entry local catalog row for the selected zone
     */
    private void open(CatalogEntryModel entry) {
        if (!entry.isValid()) {
            note(entry.getZone() + ": " + entry.getError());
            return;
        }
        DockableId id = new DockableId(entry.getZone());
        ActionResult result = editors.containsKey(id) ? docking.activate(id)
                : docking.open(id, () -> createDockable(id, entry), EDITORS);
        if (result instanceof ActionResult.Rejected rejected) {
            var failure = rejected.failure();
            note(failure.cause() == null ? docking.describeFailure(failure) : "Could not open " + entry.getZone()
                    + ": " + failure.cause().getMessage());
        } else {
            showVisibleEditors();
        }
    }

    /**
     * Creates a dockable zone view for the given catalog identity.
     *
     * @param id stable docking identity for the editor tab
     * @param entry local catalog row for the selected zone
     * @return dockable view for the selected zone
     */
    private Dockable createDockable(DockableId id, CatalogEntryModel entry) {
        var previous = desk.zone();
        try {
            var model = zoneFiles.open(desk.requireLoadedDirectory(), entry);
            desk.edit(model);
            var view = ViewLoader.loadWithDependencies(ZoneController.class.getResource("Zone.fxml"), model, DnsCheckViews.dependencies(tabContext), new ViewModelContext());
            var editor = (ZoneController) view.getRoot().getUserData();
            editor.setStatus(this::showAction);
            editor.refreshKeys(imports.keyFiles(workingFolder));
            acceptFileDrops(view.getRoot());
            var dockable = new Dockable(id, view.getRoot());
            dockable.setTitle(entry.getZone());
            editors.put(id, editor);
            dockable.setCloseCheck(request -> {
                var pending = editor.editor().isApplying() ? editor.pendingOperation()
                        : CompletableFuture.completedFuture(true);
                return pending.thenApply(success -> success && UnsavedChanges.confirm(model, zoneFiles, request.owner(), resources.localizer().forClass(UnsavedChanges.class))
                        ? CloseConsent.ALLOW : CloseConsent.VETO);
            });
            Runnable remove = () -> {
                editors.remove(id, editor);
                try {
                    view.close();
                } finally {
                    editor.disposed();
                }
            };
            dockable.setOnClosed(remove);
            dockable.setOnDiscarded(remove);
            return dockable;
        } catch (IOException failure) {
            throw new java.io.UncheckedIOException(failure);
        } finally {
            desk.edit(previous);
        }
    }

    /** Prompts for zone details and creates its local definition. */
    @FXML public void newZone() {
        if (workingFolder == null) return;
        try {
            String zone = new FolderDialogs(resources.localizer().forClass(FolderDialogs.class), stage, imports).createZone(workingFolder);
            if (zone != null) {
                refreshCatalog(zoneFiles.load(workingFolder));
                desk.catalog().getEntries().stream().filter(entry -> entry.getZone().equals(zone))
                        .findFirst().ifPresent(this::open);
            }
        } catch (IOException | RuntimeException failure) {
            note(text(failure));
        }
    }

    /** Prompts for a key and installs it into the working folder. */
    @FXML public void addKey() {
        if (workingFolder != null) new FolderDialogs(resources.localizer().forClass(FolderDialogs.class), stage, imports).addKey(workingFolder, this::install);
    }

    /**
     * Registers supported file drag and drop actions on a catalog control.
     *
     * @param node JavaFX node to configure or inspect
     */
    private void acceptFileDrops(Node node) {
        node.setOnDragOver(event -> {
            if (workingFolder != null && event.getDragboard().hasFiles()
                    && event.getDragboard().getFiles().stream().map(java.io.File::toPath).anyMatch(LocalFileImport::supports)) {
                event.acceptTransferModes(TransferMode.COPY);
                event.consume();
            }
        });
        node.setOnDragDropped(event -> {
            if (workingFolder == null || !event.getDragboard().hasFiles()) return;
            List<Path> dropped = event.getDragboard().getFiles().stream().map(java.io.File::toPath)
                    .filter(LocalFileImport::supports).toList();
            if (dropped.isEmpty()) return;
            event.setDropCompleted(true);
            event.consume();
            Path directory = workingFolder;
            var owner = node.getScene().getWindow();
            Platform.runLater(() -> {
                if (!directory.equals(workingFolder)) return;
                for (Path file : dropped) {
                    try {
                        install(imports.droppedFile(directory, file), owner);
                    } catch (IOException | RuntimeException failure) {
                        note(text(failure));
                    }
                }
            });
        });
    }

    /**
     * Coordinates replacement confirmation and any affected open editor.
     *
     * @param pending validated local import awaiting confirmation
     * @param owner parent window for modal UI
     * @return whether the import request was accepted
     * @throws IOException if validation fails or the local file operation cannot complete
     */
    private boolean install(LocalFileImport.Pending pending, javafx.stage.Window owner) throws IOException {
        String filename = pending.target().getFileName().toString();
        boolean replace = pending.exists();
        boolean key = pending.kind() == LocalFileImport.Kind.KEY;
        List<ZoneController> affected = editors.values().stream().filter(editor -> key
                ? filename.equals(editor.editor().getDiskDefinition().keyFile())
                : filename.equals(Path.of(editor.editor().getSourcePath()).getFileName().toString())).toList();
        var busy = affected.stream().filter(editor -> editor.editor().isApplying())
                .map(editor -> editor.pendingOperation().toCompletableFuture()).toList();
        if (!busy.isEmpty()) {
            CompletableFuture.allOf(busy.toArray(CompletableFuture[]::new)).thenRun(() -> Platform.runLater(() -> {
                if (!pending.target().getParent().equals(workingFolder) || !stage.isShowing() || pendingFolder != null) return;
                try {
                    install(pending, owner != null && owner.isShowing() ? owner : stage);
                } catch (IOException | RuntimeException failure) {
                    note(text(failure));
                }
            }));
            return true;
        }
        if (replace) {
            StringBuilder text = new StringBuilder("Replace ").append(filename).append('?');
            for (ZoneController editor : affected) {
                text.append("\n").append(editor.editor().getZone());
                if (!key && editor.editor().isDirty()) text.append(" — pending edits will be discarded.");
            }
            Alert alert = new Alert(Alert.AlertType.CONFIRMATION, text.toString(), ButtonType.OK, ButtonType.CANCEL);
            alert.initOwner(owner);
            if (alert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return false;
        }
        installNow(pending, replace, affected);
        return true;
    }

    /**
     * Installs the pending local file and refreshes affected views.
     *
     * @param pending validated local import awaiting confirmation
     * @param replace whether an existing destination may be overwritten
     * @param affected open editor affected by replacing the file
     * @throws IOException if validation fails or the local file operation cannot complete
     */
    private void installNow(LocalFileImport.Pending pending, boolean replace, List<ZoneController> affected)
            throws IOException {
        Path directory = pending.target().getParent();
        if (!directory.equals(workingFolder)) return;
        pending.install(replace);
        refreshCatalog(zoneFiles.load(directory));
        if (pending.kind() == LocalFileImport.Kind.KEY) {
            List<String> keys = imports.keyFiles(directory);
            editors.values().forEach(editor -> editor.refreshKeys(keys));
            affected.stream().filter(editors::containsValue).forEach(ZoneController::refreshUsingSavedSettings);
        } else {
            affected.stream().filter(editors::containsValue).forEach(editor -> editor.reload(true));
        }
    }

    /**
     * Records catalog feedback for display.
     *
     * @param text catalog diagnostic to display
     */
    private void note(String text) {
        status = text;
        renderStatus();
    }

    /**
     * Sets feedback describing the most recent user action.
     *
     * @param text latest action result for the status area
     */
    private void showAction(String text) {
        actionStatus = text;
        renderStatus();
    }

    /** Updates the visible status from catalog and action messages. */
    private void renderStatus() {
        statusLabel.setText(actionStatus.isEmpty() ? status : actionStatus);
    }

    /**
     * Extracts displayable text from a failed catalog action.
     *
     * @param failure cause of the failed operation
     * @return displayable failure diagnostic
     */
    private static String text(Throwable failure) {
        String message = failure.getMessage();
        return message == null || message.isBlank() ? "Could not read the zone catalog." : message;
    }
}
