package de.neitzel.dnscheck.fx;

import de.neitzel.fx.theme.Theme;
import de.neitzel.fx.theme.ThemeManager;

import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.value.ChangeListener;
import javafx.scene.Scene;
import javafx.scene.control.Menu;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.ToggleGroup;

import java.net.URL;
import java.util.*;
import java.util.function.Function;

/** Application-owned themes and preference persistence; no zone/query operations. */
public final class DnsThemes implements AutoCloseable {
    /** Installs the selected theme on application and owned windows. */
    private final ThemeManager manager = new ThemeManager();
    /** Persists the operator's theme selection alongside recent directories. */
    private final RecentDirectories settings;
    /** Observable diagnostic shown when theme selection or persistence fails. */
    private final ReadOnlyStringWrapper themeDiagnostic = new ReadOnlyStringWrapper("");
    /** Menu choices indexed by theme identifier. */
    private final Map<String, RadioMenuItem> choices = new LinkedHashMap<>();

    /** Receives theme application errors for presentation. */
    private final ChangeListener<ThemeManager.Failure> failures =
            (observable, previous, failure) -> {
                if (failure != null) themeDiagnostic.set(failure.message());
            };

    /**
     * Creates the theme controls using application resources.
     *
     * @param settings settings document or service supplying persisted values
     */
    public DnsThemes(RecentDirectories settings) {
        this(settings, id -> DnsThemes.class.getResource("theme/" + id + ".css"));
    }

    /**
     * Creates the theme controls for the supplied preferences and localized resources.
     *
     * @param settings settings document or service supplying persisted values
     * @param resources localized text used by the desktop UI
     */
    DnsThemes(RecentDirectories settings, Function<String, URL> resources) {
        try {
            this.settings = Objects.requireNonNull(settings);
            manager.failureProperty().addListener(failures);
            for (var base : List.of(Theme.light(), Theme.dark(), Theme.highContrast())) {
                URL resource = resources.apply(base.id());
                if (resource == null) continue;
                var sheets = new ArrayList<>(base.stylesheets());
                sheets.add(resource.toExternalForm());
                manager.addTheme(new Theme("dns-" + base.id(), sheets));
            }
            if (!manager.select("dns-light")) {
                throw new IllegalStateException(
                        "Bundled DNSCheck Light theme unavailable. Repair the application"
                            + " installation. "
                                + manager.failureProperty().get().message());
            }
            try {
                String saved = settings.theme();
                if (!manager.select("dns-" + saved)) {
                    String reason = manager.failureProperty().get().message();
                    // A failed selection retains the already installed Light bundle.
                    themeDiagnostic.set(reason + " Using Light; choose a theme from View → Theme.");
                }
            } catch (java.io.IOException | RuntimeException failure) {
                themeDiagnostic.set(
                        "Could not read theme preference; using Light. " + failure.getMessage());
            }
        } catch (RuntimeException failure) {
            close();
            throw failure;
        }
    }

    /**
     * Installs the active theme on the scene and populates the selection menu.
     *
     * @param scene scene receiving the application palette
     * @param menu menu receiving the theme choices
     */
    public void install(Scene scene, Menu menu) {
        manager.register(scene);
        var group = new ToggleGroup();
        for (String id : List.of("light", "dark", "high-contrast")) {
            var item =
                    new RadioMenuItem(
                            switch (id) {
                                case "light" -> "Light";
                                case "dark" -> "Dark";
                                default -> "High contrast";
                            });
            item.setToggleGroup(group);
            item.setOnAction(e -> select(id));
            choices.put(id, item);
            menu.getItems().add(item);
        }
        sync();
    }

    /**
     * Applies the requested palette and records a successful selection.
     *
     * @param id identifier used to look up the requested entry
     * @return whether theme selection succeeded
     */
    public boolean select(String id) {
        boolean installed = manager.select("dns-" + id);
        if (!installed) themeDiagnostic.set(manager.failureProperty().get().message());
        else {
            themeDiagnostic.set("");
            try {
                settings.rememberTheme(id);
            } catch (java.io.IOException | RuntimeException failure) {
                themeDiagnostic.set(
                        "Theme applied, but its preference could not be saved. "
                                + failure.getMessage());
            }
        }
        sync();
        return installed;
    }

    /**
     * Identifies the currently selected theme.
     *
     * @return identifier of the active DNSCheck theme
     */
    public String selected() {
        String id = manager.selectedThemeProperty().get().id();
        return id.startsWith("dns-") ? id.substring(4) : id;
    }

    /**
     * Exposes the most recent theme diagnostic to the view.
     *
     * @return read-only property containing the latest theme message
     */
    public ReadOnlyStringProperty messageProperty() {
        return themeDiagnostic.getReadOnlyProperty();
    }

    /**
     * Exposes theme support to newly created and floating windows.
     *
     * @return manager shared with owned windows
     */
    ThemeManager manager() {
        return manager;
    }

    /** Updates the selected menu item to match the active theme. */
    private void sync() {
        choices.forEach((id, item) -> item.setSelected(id.equals(selected())));
    }

    /** Releases theme listeners and resources held by this controller. */
    public void close() {
        manager.failureProperty().removeListener(failures);
        manager.close();
    }
}
