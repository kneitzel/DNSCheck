package de.neitzel.dnscheck.fx;

import de.neitzel.dnscheck.core.key.BindKeyFileParser;
import de.neitzel.dnscheck.core.model.ZoneDefinition;
import de.neitzel.dnscheck.core.ownership.SafeNames;
import de.neitzel.dnscheck.core.zone.LocalZoneDirectory;
import de.neitzel.dnscheck.core.zone.ZoneDefinitionStore;
import org.xbill.DNS.Name;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;
import java.util.Base64;

import static java.nio.charset.StandardCharsets.UTF_8;

/** Validates and installs files in the selected desktop directory. */
public final class LocalFileImport {

    /** Creates an instance of {@code LocalFileImport}. */
    public LocalFileImport() {}

    /** Parses BIND key content before allowing an import. */
    private final BindKeyFileParser keys = new BindKeyFileParser();
    /** Checks imported JSON against the local zone definition format. */
    private final ZoneDefinitionStore definitions = ZoneDefinitionStore.localDirectoryStore();

    /** Classifies the file to be installed in the local directory. */
    public enum Kind {
        /** A TSIG key file used to authenticate DNS operations. */
        KEY,
        /** A local JSON zone definition. */
        ZONE
    }

    /** File material stays local and is never presented as diagnostic text. */
    public static final class Pending {

        /**
         * Holds validated file material until the operator confirms the import.
         *
         * @param target validated destination in the selected directory
         * @param kind type of local file to import
         * @param content validated bytes to write
         */
        private Pending(Path target, Kind kind, byte[] content) {
            this.target = target;
            this.kind = kind;
            this.content = content;
        }

        /** Validated destination within the selected local folder. */
        private final Path target;
        /** Distinguishes a zone import from a TSIG key import. */
        private final Kind kind;
        /** Validated bytes to write when the operator confirms the import. */
        private final byte[] content;

        /**
         * Identifies the destination that would be written by this import.
         *
         * @return destination file for this import
         */
        public Path target() { return target; }
        /**
         * Identifies the kind of validated file being imported.
         *
         * @return import category
         */
        public Kind kind() { return kind; }
        /**
         * Checks whether installing the pending import would replace an existing file.
         *
         * @return whether a destination entry already exists
         */
        public boolean exists() { return Files.exists(target, LinkOption.NOFOLLOW_LINKS); }

        /**
         * Writes the validated content subject to the specified replacement policy.
         *
         * @param replace whether an existing destination may be overwritten
         * @throws IOException if validation fails or the local file operation cannot complete
         */
        public void install(boolean replace) throws IOException {
            Path temp = Files.createTempFile(target.getParent(), ".dnscheck-import-", ".tmp");
            try {
                Files.write(temp, content);
                if (replace) AtomicFiles.replace(temp, target);
                else Files.move(temp, target);
            } finally {
                Files.deleteIfExists(temp);
            }
        }
    }

    /**
     * Determines whether the dropped filename is a supported zone or key format.
     *
     * @param file filesystem location being inspected
     * @return whether this filename has a supported extension
     */
    public static boolean supports(Path file) {
        String name = file.getFileName().toString();
        return name.endsWith(".key") || name.endsWith(".domain");
    }

    /**
     * Derives a suggested key filename from pasted BIND key text.
     *
     * @param text pasted BIND key definition
     * @return suggested local key filename
     */
    public String keyName(String text) {
        try {
            String name = keys.parseContent(text).name().replaceAll("[^a-zA-Z0-9._-]", "_");
            return name.endsWith(".key") ? name : name + ".key";
        } catch (IOException | RuntimeException failure) {
            return "";
        }
    }

    /**
     * Validates pasted key material and prepares an import into the selected folder.
     *
     * @param directory local folder containing zone definitions and keys
     * @param filename local filename, relative to the selected folder
     * @param text BIND key text to validate before installation
     * @return validated pending import
     * @throws IOException if validation fails or the local file operation cannot complete
     */
    public Pending pastedKey(Path directory, String filename, String text) throws IOException {
        validateKey(text);
        return new Pending(directory.resolve(filename(filename, ".key")), Kind.KEY, text.getBytes(UTF_8));
    }

    /**
     * Validates a dropped file before proposing its destination.
     *
     * @param directory local folder containing zone definitions and keys
     * @param source source file to read or import
     * @return validated pending import
     * @throws IOException if validation fails or the local file operation cannot complete
     */
    public Pending droppedFile(Path directory, Path source) throws IOException {
        if (!supports(source) || !Files.isRegularFile(source)) throw new IOException("Choose a .key or .domain file.");
        String name = source.getFileName().toString();
        if (name.endsWith(".key")) {
            return pastedKey(directory, name, Files.readString(source));
        }
        String zone = name.substring(0, name.length() - ".domain".length());
        validateZoneName(zone);
        byte[] content = Files.readAllBytes(source);
        Path stagedDirectory = Files.createTempDirectory("dnscheck-definition-");
        Path staged = stagedDirectory.resolve(name);
        try {
            Files.write(staged, content);
            ZoneDefinition definition = definitions.read(staged);
            localFilename(definition.keyFile());
            return new Pending(directory.resolve(name), Kind.ZONE, content);
        } finally {
            Files.deleteIfExists(staged);
            Files.deleteIfExists(stagedDirectory);
        }
    }

    /**
     * Creates the first definition for a zone using the selected server and local key.
     *
     * @param directory local folder containing zone definitions and keys
     * @param zone DNS zone to read, edit or reconcile
     * @param nameserver authoritative server used to read or reconcile the zone
     * @param key selected TSIG key filename in this folder
     * @throws IOException if validation fails or the local file operation cannot complete
     */
    public void createZone(Path directory, String zone, String nameserver, String key) throws IOException {
        String name = validateZoneName(zone.strip()) + ".domain";
        new LocalZoneDirectory(directory).readKey(key);
        Path tempDirectory = Files.createTempDirectory(directory, ".dnscheck-zone-");
        Path temp = tempDirectory.resolve(name);
        try {
            definitions.write(new ZoneDefinition(zone.strip(), nameserver.strip(), key, List.of(), temp));
            Files.move(temp, directory.resolve(name));
        } finally {
            Files.deleteIfExists(temp);
            Files.deleteIfExists(tempDirectory);
        }
    }

    /**
     * Lists usable key filenames for the local zone creation dialog.
     *
     * @param directory local folder containing zone definitions and keys
     * @return filenames available for local TSIG key selection
     * @throws IOException if the required local definition or key cannot be accessed or parsed
     */
    public List<String> keyFiles(Path directory) throws IOException {
        LocalZoneDirectory local = new LocalZoneDirectory(directory);
        try (var paths = Files.list(directory)) {
            return paths.map(Path::getFileName).map(Path::toString).filter(name -> name.endsWith(".key"))
                    .filter(name -> validKey(local, name)).sorted().toList();
        }
    }

    /**
     * Normalizes the proposed zone name and checks its DNS syntax.
     *
     * @param value proposed zone name
     * @return validated zone name
     * @throws IOException if validation fails or the local file operation cannot complete
     */
    private static String validateZoneName(String value) throws IOException {
        String zone = SafeNames.requireZoneName(value);
        Name.fromString(zone, Name.root);
        return zone;
    }

    /**
     * Parses the supplied text to verify that it describes a TSIG key.
     *
     * @param text BIND TSIG key text to parse
     * @throws IOException if validation fails or the local file operation cannot complete
     */
    private void validateKey(String text) throws IOException {
        try {
            var key = keys.parseContent(text);
            Name.fromString(key.name(), Name.root);
            Base64.getDecoder().decode(key.secret());
        } catch (IOException | RuntimeException failure) {
            throw new IOException("The file does not contain a valid BIND key.");
        }
    }

    /**
     * Checks whether a named local file contains a usable TSIG key.
     *
     * @param directory local folder containing zone definitions and keys
     * @param name local key filename to validate
     * @return whether the directory contains a valid named key
     */
    private static boolean validKey(LocalZoneDirectory directory, String name) {
        try {
            directory.readKey(name);
            return true;
        } catch (IOException | RuntimeException failure) {
            return false;
        }
    }

    /**
     * Validates an import filename and its required extension.
     *
     * @param value requested destination filename
     * @param suffix required filename ending
     * @return validated filename with the expected suffix
     */
    private static String filename(String value, String suffix) {
        String name = localFilename(value.strip());
        if (!name.endsWith(suffix) || name.length() == suffix.length()) {
            throw new IllegalArgumentException("Enter a filename ending in " + suffix + ".");
        }
        return name;
    }

    /**
     * Rejects path traversal and accepts only a single local filename.
     *
     * @param name proposed local filename
     * @return validated single-component filename
     */
    private static String localFilename(String name) {
        if (name.isBlank() || name.contains("/") || name.contains("\\") || name.equals(".")
                || name.equals("..") || Path.of(name).getRoot() != null) {
            throw new IllegalArgumentException("Enter a filename in the working folder.");
        }
        return name;
    }
}
