package de.neitzel.dnscheck.fx;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.inject.Singleton;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Persistent, most-recent-first history of successfully opened local directories. */
@Singleton
public class RecentDirectories {
    /** Maximum number of folders retained in recent history. */
    private static final int LIMIT = 10;
    /** User-level JSON file shared by history, language and theme preferences. */
    private final Path configuration;
    /** JSON codec for reading and preserving the settings document. */
    private final ObjectMapper mapper = new ObjectMapper();

    /** Uses the platform-specific application settings file. */
    public RecentDirectories() {
        this(configurationFile(System.getProperty("os.name", ""),
                Path.of(System.getProperty("user.home")), System.getenv()));
    }

    /**
     * Uses an explicit settings file for this history and its preferences.
     *
     * @param configuration preference storage used by this instance
     */
    RecentDirectories(Path configuration) {
        this.configuration = configuration.toAbsolutePath().normalize();
    }

    /**
     * Resolves the native settings path for the supplied operating system and environment.
     *
     * @param operatingSystem operating system name for path selection
     * @param home user home used for native configuration paths
     * @param environment environment variables used to locate user settings
     * @return resolved user settings file
     */
    static Path configurationFile(String operatingSystem, Path home, Map<String, String> environment) {
        String os = operatingSystem.toLowerCase(Locale.ROOT);
        if (os.startsWith("mac") || os.equals("darwin")) {
            return home.resolve("Library/Preferences/DNSCheck/config.json");
        }
        if (os.startsWith("windows")) {
            return absoluteOverride(environment.get("APPDATA"), home.resolve("AppData/Roaming"))
                    .resolve("DNSCheck/config.json");
        }
        return absoluteOverride(environment.get("XDG_CONFIG_HOME"), home.resolve(".config"))
                .resolve("dnscheck/config.json");
    }

    /**
     * Uses an absolute path override when available and otherwise the fallback.
     *
     * @param value input value to validate or convert
     * @param fallback default used when no valid override is available
     * @return absolute override or fallback path
     */
    private static Path absoluteOverride(String value, Path fallback) {
        if (value != null && !value.isBlank()) {
            try {
                Path path = Path.of(value);
                if (path.isAbsolute()) return path;
            } catch (InvalidPathException ignored) {
                // An invalid environment override must not prevent application startup.
            }
        }
        return fallback;
    }

    /**
     * Recheck the filesystem every time the submenu is opened. No zone files or keys are read.
     *
     * @return existing directories in recent-first order
     * @throws IOException if the settings document cannot be read or written
     */
    public synchronized List<Path> existingDirectories() throws IOException {
        return directories(read());
    }

    /**
     * Startup uses the last opened folder, even if older entries still exist.
     *
     * @return most recent usable directory if available
     * @throws IOException if the settings document cannot be read or written
     */
    public synchronized Optional<Path> lastDirectory() throws IOException {
        JsonNode entries = read().get("recentDirectories");
        if (entries == null || entries.isEmpty() || !entries.get(0).isTextual()) return Optional.empty();
        return existingDirectory(entries.get(0).textValue());
    }

    /**
     * Promotes the folder to the front of history and trims older entries.
     *
     * @param directory local folder containing zone definitions and keys
     * @throws IOException if the settings document cannot be read or written
     */
    public synchronized void remember(Path directory) throws IOException {
        Path opened = directory.toRealPath();
        if (!Files.isDirectory(opened)) throw new IOException("Not a directory: " + directory);
        ObjectNode settings = read();
        List<Path> recent = new ArrayList<>(directories(settings));
        recent.remove(opened);
        recent.addFirst(opened);
        var array = settings.putArray("recentDirectories");
        recent.stream().limit(LIMIT).map(Path::toString).forEach(array::add);
        write(settings);
    }

    /**
     * Reads the preferred language from user settings.
     *
     * @return preferred locale
     * @throws IOException if the settings document cannot be read or written
     */
    public synchronized Locale language() throws IOException {
        JsonNode value = read().get("language");
        return value == null || !value.isTextual() ? null : Locale.forLanguageTag(value.textValue());
    }

    /**
     * Updates the stored locale while retaining unrelated settings.
     *
     * @param locale locale to retain for the next session
     * @throws IOException if the settings document cannot be read or written
     */
    public synchronized void rememberLanguage(Locale locale) throws IOException {
        ObjectNode settings = read();
        settings.put("language", locale.toLanguageTag());
        write(settings);
    }

    /**
     * Application appearance preference, independent of directory and docking layouts.
     *
     * @return stored or default theme identifier
     * @throws IOException if the settings document cannot be read or written
     */
    public synchronized String theme() throws IOException {
        JsonNode value = read().get("theme");
        if (value == null) return "light";
        if (!value.isTextual()) throw new IOException("Expected theme to be a string in " + configuration);
        return value.textValue();
    }

    /**
     * Updates the preferred palette while retaining unrelated settings.
     *
     * @param id identifier used to look up the requested entry
     * @throws IOException if the settings document cannot be read or written
     */
    public synchronized void rememberTheme(String id) throws IOException {
        if (!java.util.Set.of("light", "dark", "high-contrast").contains(id))
            throw new IllegalArgumentException("Unknown DNSCheck theme: " + id);
        ObjectNode settings = read();
        settings.put("theme", id);
        write(settings);
    }

    /**
     * Loads the current settings document or supplies an empty document on first use.
     *
     * @return current JSON settings
     * @throws IOException if the settings document cannot be read or written
     */
    private ObjectNode read() throws IOException {
        if (!Files.exists(configuration)) return mapper.createObjectNode();
        JsonNode settings = mapper.readTree(configuration.toFile());
        if (!(settings instanceof ObjectNode object)) {
            throw new IOException("Expected a JSON object in " + configuration);
        }
        JsonNode recent = object.get("recentDirectories");
        if (recent != null && !recent.isArray()) {
            throw new IOException("Expected recentDirectories to be an array in " + configuration);
        }
        return object;
    }

    /**
     * Extracts existing directory paths from the persisted history.
     *
     * @param settings settings document or service supplying persisted values
     * @return retained existing directories in history order
     */
    private List<Path> directories(ObjectNode settings) {
        List<Path> recent = new ArrayList<>();
        JsonNode entries = settings.get("recentDirectories");
        if (entries == null) return List.of();
        for (JsonNode entry : entries) {
            if (!entry.isTextual()) continue;
            existingDirectory(entry.textValue()).filter(path -> !recent.contains(path)).ifPresent(recent::add);
            if (recent.size() == LIMIT) break;
        }
        return List.copyOf(recent);
    }

    /**
     * Resolves a stored entry only when it still names an accessible directory.
     *
     * @param value input value to validate or convert
     * @return existing local directory if the entry resolves to one
     */
    private static Optional<Path> existingDirectory(String value) {
        try {
            Path path = Path.of(value);
            return path.isAbsolute() && Files.isDirectory(path)
                    ? Optional.of(path.toRealPath()) : Optional.empty();
        } catch (IOException | InvalidPathException | SecurityException ignored) {
            return Optional.empty();
        }
    }

    /**
     * Replaces the settings document after serializing its complete updated contents.
     *
     * @param settings settings document or service supplying persisted values
     * @throws IOException if the settings document cannot be read or written
     */
    private void write(ObjectNode settings) throws IOException {
        Files.createDirectories(configuration.getParent());
        Path temporary = Files.createTempFile(configuration.getParent(), "config-", ".tmp");
        try {
            mapper.writerWithDefaultPrettyPrinter().writeValue(temporary.toFile(), settings);
            AtomicFiles.replace(temporary, configuration);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
