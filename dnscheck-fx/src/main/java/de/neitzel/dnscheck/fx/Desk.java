package de.neitzel.dnscheck.fx;

import de.neitzel.dnscheck.fx.model.CatalogSession;
import de.neitzel.dnscheck.fx.model.ZoneEditor;
import de.neitzel.injection.ApplicationContext;
import jakarta.inject.Singleton;

import java.nio.file.Path;

/**
 * Holds the catalog Model, the zone Model currently open, and the container that loads Views.
 */
@Singleton
public class Desk {

    /**
     * The catalog Model the catalog View binds to.
     */
    private CatalogSession catalog;

    /**
     * The zone Model currently open, or {@code null} when none is open.
     */
    private ZoneEditor zone;

    /**
     * The container that loads Views.
     */
    private ApplicationContext context;

    /** Folder successfully loaded into the current workspace. */
    private Path loadedDirectory;

    /** Application-level storage for zone-record grid preferences. */
    @lombok.Getter @lombok.Setter
    private de.neitzel.grid.GridApplicationConfiguration gridConfiguration;

    /**
     * Capture pending configuration before loading.
     *
     * @return requested local folder
     */
    public Path requestedDirectory() {
        return Path.of(catalog.getDirectory()).toAbsolutePath().normalize();
    }

    /**
     * Apply only after a successful load.
     *
     * @param directory local folder containing zone definitions and keys
     */
    public void catalogLoaded(Path directory) {
        loadedDirectory = directory;
    }

    /**
     * Obtains the active folder or rejects an operation attempted before loading one.
     *
     * @return successfully loaded local directory
     */
    public Path requireLoadedDirectory() {
        if (loadedDirectory == null || !loadedDirectory.equals(requestedDirectory())) {
            throw new IllegalStateException("Reload the catalog before using the changed directory.");
        }
        return loadedDirectory;
    }

    /**
     * Creates an empty desk. The container calls this constructor.
     */
    public Desk() {
    }

    /**
     * Installs the catalog Model and the container before the catalog View loads.
     *
     * @param catalog the catalog Model
     * @param context the container that loads Views
     */
    public void prepare(CatalogSession catalog, ApplicationContext context) {
        this.catalog = catalog;
        this.context = context;
    }

    /**
     * Returns the catalog Model.
     *
     * @return the catalog Model
     */
    public CatalogSession catalog() {
        return catalog;
    }

    /**
     * Returns the container that loads Views.
     *
     * @return the container
     */
    public ApplicationContext context() {
        return context;
    }

    /**
     * Records the zone Model about to be shown.
     *
     * @param zone the zone Model
     */
    public void edit(ZoneEditor zone) {
        this.zone = zone;
    }

    /**
     * Returns the zone Model currently open.
     *
     * @return the zone Model, or {@code null} when none is open
     */
    public ZoneEditor zone() {
        return zone;
    }
}
