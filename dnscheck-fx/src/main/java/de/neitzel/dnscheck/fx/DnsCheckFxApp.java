package de.neitzel.dnscheck.fx;

import de.neitzel.dnscheck.fx.model.CatalogSession;
import de.neitzel.dnscheck.fx.view.CatalogController;
import de.neitzel.fx.view.LoadedView;
import de.neitzel.fx.view.ViewLoader;
import de.neitzel.fx.view.ViewModelContext;
import de.neitzel.injection.ApplicationContext;
import javafx.application.Application;
import de.neitzel.fx.i18n.LanguageMenu;
import de.neitzel.fx.i18n.Localizer;
import java.util.Locale;

import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Opens the zone catalog and edits zone definitions with the fx library.
 */
public class DnsCheckFxApp extends Application {

    /**
     * Creates the JavaFX application.
     */
    public DnsCheckFxApp() {
    }

    /**
     * Launches the desktop application.
     *
     * @param args unused
     */
    public static void main(String[] args) {
        launch(args);
    }

    /**
     * Loads the catalog view and shows it.
     *
     * @param stage the primary stage
     */
    @Override
    public void start(Stage stage) {
        ApplicationContext context = new ApplicationContext(DnsCheckFxApp.class);
        RecentDirectories settings = context.getComponent(RecentDirectories.class);
        Locale saved = null;
        try {
            saved = settings.language();
        } catch (IOException failure) {
            System.getLogger(getClass().getName()).log(System.Logger.Level.WARNING, "Cannot read language preference", failure);
        }
        configureLanguage(context, saved);
        Desk desk = context.getComponent(Desk.class);
        desk.setGridConfiguration(de.neitzel.gson.grid.GridSetupFiles.forApplication("DNSCheck"));
        desk.prepare(session(settings), context);
        LoadedView loaded = ViewLoader.loadWithDependencies(
                CatalogController.class.getResource("Catalog.fxml"), desk.catalog(), DnsCheckViews.dependencies(context), new ViewModelContext());
        stage.setTitle("DNSCheck");
        stage.getIcons().add(new Image(DnsCheckFxApp.class.getResource("/icon.png").toExternalForm()));
        stage.setScene(new Scene(loaded.getRoot()));
        stage.addEventHandler(javafx.stage.WindowEvent.WINDOW_HIDDEN, event -> loaded.close());
        stage.show();
        context.getComponent(CatalogController.class).start(stage);
    }

    /**
     * Configures the application's localized resources using the initial locale.
     *
     * @param context application context supplying localization and view services
     * @param initial initial locale for application resources
     */
    static void configureLanguage(ApplicationContext context, Locale initial) {
        context.addSingleton(Localizer.class, languages(initial));
    }

    /**
     * Builds the localizer used by desktop views and dialogs.
     *
     * @param initial initial locale for application resources
     * @return localizer initialized with the selected language
     */
    public static Localizer languages(Locale initial) {
        return new Localizer(initial, Locale.ENGLISH,
                new Localizer.Catalog(DnsCheckFxApp.class, "DNSCheck"), LanguageMenu.CATALOG);
    }

    /**
     * A blank directory asks the main window to open the folder chooser.
     *
     * @param recent folder history service used by the fixture
     * @return catalog model for this desktop session
     */
    static CatalogSession session(RecentDirectories recent) {
        CatalogSession session = new CatalogSession();
        try {
            session.setDirectory(recent.lastDirectory().map(Path::toString).orElse(""));
        } catch (IOException | RuntimeException unavailableHistory) {
            // The Recent menu reports configuration errors after the window loads.
        }
        return session;
    }
}
