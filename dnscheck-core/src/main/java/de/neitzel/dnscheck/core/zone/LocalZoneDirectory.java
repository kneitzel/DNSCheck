package de.neitzel.dnscheck.core.zone;

import de.neitzel.dnscheck.core.key.BindKeyFileParser;
import de.neitzel.dnscheck.core.ownership.SafeNames;
import de.neitzel.dnscheck.core.key.TsigKey;
import de.neitzel.dnscheck.core.model.ZoneDefinition;
import de.neitzel.dnscheck.core.reconcile.DefaultReconciliationEngine;
import de.neitzel.dnscheck.core.reconcile.ReconciliationRunResult;
import de.neitzel.dnscheck.core.reconcile.ZoneReconciliationResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** One flat, portable directory of .domain definitions and colocated BIND key files. */
public final class LocalZoneDirectory {
    /** Root containing local zone definitions and their TSIG keys. */
    private final Path directory;
    /** Reads and validates persisted definitions in this directory. */
    private final ZoneDefinitionStore store = ZoneDefinitionStore.localDirectoryStore();
    /** Parses BIND key files referenced by the definitions. */
    private final BindKeyFileParser keyParser = new BindKeyFileParser();
    /** Executes reconciliation against the selected nameserver. */
    private final DefaultReconciliationEngine engine;

    /**
     * Opens a local zone directory using the production reconciliation engine.
     *
     * @param directory local folder containing zone definitions and keys
     */
    public LocalZoneDirectory(Path directory) {
        this(directory, new DefaultReconciliationEngine(directory, directory));
    }

    /**
     * Opens a local zone directory using the supplied reconciliation engine.
     *
     * @param directory local folder containing zone definitions and keys
     * @param engine reconciliation engine used for local definitions
     */
    LocalZoneDirectory(Path directory, DefaultReconciliationEngine engine) {
        this.directory = directory.toAbsolutePath().normalize();
        this.engine = engine;
    }

    /**
     * Invalid files remain visible. An empty or unreadable directory is an error.
     *
     * @return local entries with validation diagnostics
     * @throws IOException if the required local definition or key cannot be accessed or parsed
     */
    public List<Entry> entries() throws IOException {
        if (!Files.isDirectory(directory)) {
            throw new IOException("Directory does not exist or is not a directory: " + directory);
        }
        List<Entry> entries = new ArrayList<>();
        try (var files = Files.list(directory)) {
            for (Path file : files.filter(p -> p.getFileName().toString().endsWith(".domain"))
                    .sorted().toList()) {
                String zone = file.getFileName().toString().replaceFirst("\\.domain$", "");
                try {
                    ZoneDefinition definition = read(zone);
                    entries.add(new Entry(zone, definition.nameserver(), definition.keyFile(), null));
                } catch (IOException | RuntimeException failure) {
                    entries.add(new Entry(zone, "", "", message(failure)));
                }
            }
        }
        if (entries.isEmpty()) {
            throw new IOException("No .domain definitions found in " + directory);
        }
        return List.copyOf(entries);
    }

    /**
     * Reads the local definition associated with the zone name.
     *
     * @param zone DNS zone to read, edit or reconcile
     * @return parsed local zone definition
     * @throws IOException if the required local definition or key cannot be accessed or parsed
     */
    public ZoneDefinition read(String zone) throws IOException {
        ZoneDefinition definition = store.read(containedFile(SafeNames.requireZoneName(zone) + ".domain"));
        key(definition);
        return definition;
    }

    /**
     * Validate before writing, including the current on-disk schema and file boundary.
     *
     * @param definition local zone definition used for this operation
     * @throws IOException if the required local definition or key cannot be accessed or parsed
     */
    public void write(ZoneDefinition definition) throws IOException {
        Path file = containedFile(definition.zone() + ".domain");
        if (!file.equals(definition.sourcePath().toAbsolutePath().normalize())) {
            throw new IllegalArgumentException("Definition must be saved to its original .domain file");
        }
        store.read(file);
        key(definition);
        store.write(definition);
    }

    /**
     * Processes all definitions in the local directory and collects per-zone outcomes.
     *
     * @param dryRun whether to compute changes without writing them to DNS
     * @return combined outcomes for the directory
     */
    public ReconciliationRunResult reconcileAll(boolean dryRun) {
        List<ZoneReconciliationResult> results = new ArrayList<>();
        try {
            for (Entry entry : entries()) {
                results.add(entry.valid() ? reconcile(entry.zone(), dryRun)
                        : ZoneReconciliationResult.failed(entry.zone(), entry.error()));
            }
        } catch (IOException | RuntimeException failure) {
            results.add(ZoneReconciliationResult.failed("*", message(failure)));
        }
        return new ReconciliationRunResult(results);
    }

    /**
     * Reconciles one local definition using its referenced key.
     *
     * @param zone DNS zone to read, edit or reconcile
     * @param dryRun whether to compute changes without writing them to DNS
     * @return outcome of the requested reconciliation
     */
    public ZoneReconciliationResult reconcile(String zone, boolean dryRun) {
        try {
            ZoneDefinition definition = read(zone);
            return engine.reconcileDefinition(definition, key(definition), dryRun);
        } catch (IOException | RuntimeException failure) {
            return ZoneReconciliationResult.failed(zone, message(failure));
        }
    }

    /**
     * Selects a diagnostic to display for a directory entry that failed to load.
     *
     * @param failure cause of the failed operation
     * @return displayable cause of the failure
     */
    private static String message(Exception failure) {
        return failure.getMessage() == null ? "Could not load definition or key file" : failure.getMessage();
    }

    /**
     * Reads a colocated key, enforcing the same path and symlink boundary as definitions.
     *
     * @param filename local filename, relative to the selected folder
     * @return parsed local TSIG key
     * @throws IOException if the required local definition or key cannot be accessed or parsed
     */
    public TsigKey readKey(String filename) throws IOException {
        return keyParser.parse(containedFile(filename));
    }

    /**
     * Loads the TSIG key referenced by the definition from the local directory.
     *
     * @param definition local zone definition used for this operation
     * @return parsed key referenced by the definition
     * @throws IOException if the required local definition or key cannot be accessed or parsed
     */
    private TsigKey key(ZoneDefinition definition) throws IOException {
        return readKey(definition.keyFile());
    }

    /**
     * Resolves a local filename and verifies that its location stays within the directory.
     *
     * @param filename local filename, relative to the selected folder
     * @return file path verified to remain in the selected directory
     * @throws IOException if the required local definition or key cannot be accessed or parsed
     */
    private Path containedFile(String filename) throws IOException {
        if (filename == null || filename.isBlank() || filename.contains("/") || filename.contains("\\")
                || filename.equals(".") || filename.equals("..") || Path.of(filename).isAbsolute()) {
            throw new IllegalArgumentException("Expected a filename inside the selected directory");
        }
        Path file = directory.resolve(filename);
        Path real = file.toRealPath();
        if (!real.startsWith(directory.toRealPath()) || !Files.isRegularFile(real)) {
            throw new IOException("File must stay inside the selected directory: " + filename);
        }
        return file;
    }

    /**
     * Catalog row containing either a usable local definition reference or its load error.
     *
     * @param zone DNS zone to read, edit or reconcile
     * @param nameserver authoritative server used to read or reconcile the zone
     * @param keyFile filename of the TSIG key used to authenticate DNS access
     * @param error diagnostic explaining why an entry or action failed
     */
    public record Entry(String zone, String nameserver, String keyFile, String error) {
        /**
         * Indicates that the entry has no recorded loading error.
         *
         * @return true for an entry without a validation error
         */
        public boolean valid() {
            return error == null;
        }
    }
}
