package de.neitzel.dnscheck.fx;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

/** Checks how a desktop session chooses its initial local folder. */
class StartupDirectoryTest {

    /** Creates the StartupDirectoryTest fixture. */
    StartupDirectoryTest() {}

    /** Isolated directory for startup preferences and zones. */
    @TempDir Path temp;

    /**
     * The most recently opened folder is restored across application instances.
     *
     * @throws Exception if the fixture cannot be initialized or the desktop operation fails
     */
    @Test void restoresTheLastOpenedFolderAcrossInstances() throws Exception {
        Path config = temp.resolve("config.json");
        var recent = new RecentDirectories(config);
        recent.remember(Files.createDirectory(temp.resolve("first")));
        Path last = Files.createDirectory(temp.resolve("last"));
        recent.remember(last);
        assertEquals(last.toRealPath().toString(), DnsCheckFxApp.session(new RecentDirectories(config)).getDirectory());
    }
    /**
     * Startup requests a folder selection when the last directory is missing.
     *
     * @throws Exception if the fixture cannot be initialized or the desktop operation fails
     */
    @Test void requestsAChooserWhenTheLastOpenedFolderIsGone() throws Exception {
        var recent = new RecentDirectories(temp.resolve("config.json"));
        Path previous = Files.createDirectory(temp.resolve("previous"));
        Path last = Files.createDirectory(temp.resolve("last"));
        recent.remember(previous);
        recent.remember(last);
        Files.delete(last);
        assertEquals("", DnsCheckFxApp.session(recent).getDirectory());
    }

    /**
     * Missing or corrupt history leaves the application able to start.
     *
     * @throws Exception if the fixture cannot be initialized or the desktop operation fails
     */
    @Test void missingOrCorruptHistoryDoesNotPreventStartup() throws Exception {
        Path config = temp.resolve("config.json");
        var recent = new RecentDirectories(config);
        assertEquals("", DnsCheckFxApp.session(recent).getDirectory());
        Files.writeString(config, "invalid JSON");
        assertEquals("", DnsCheckFxApp.session(recent).getDirectory());
        assertEquals("invalid JSON", Files.readString(config));
    }
}
