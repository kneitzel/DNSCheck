package de.neitzel.dnscheck.core.build;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Validates Maven against the files actually copied before Docker's dependency prefetch. */
class DockerReactorTest {

    /** Creates the DockerReactorTest fixture. */
    DockerReactorTest() {}

    /** Temporary reactor directory populated with the files copied by Docker. */
    @TempDir Path build;

    /**
     * The service and CLI resolve their Maven reactor from the Docker build inputs.
     *
     * @throws Exception if preparing, reading or updating the test fixture fails
     */
    @Test
    void serviceAndCliReactorLoadsWithDockerBuildInputs() throws Exception {
        Path root = Path.of("").toAbsolutePath();
        while (!Files.exists(root.resolve("Dockerfile"))) {
            root = root.getParent();
            assertNotNull(root, "Cannot locate repository Dockerfile");
        }
        boolean copied = false;
        for (String line : Files.readAllLines(root.resolve("Dockerfile"))) {
            if (line.startsWith("RUN mvn ")) break;
            if (!line.startsWith("COPY ")) continue;
            String[] copy = line.trim().split("\\s+");
            assertEquals(3, copy.length, "Extend this build-input harness for new COPY syntax");
            Path source = root.resolve(copy[1]);
            Path destination = build.resolve(copy[2]);
            if (copy[2].endsWith("/") || copy[2].equals(".")) {
                destination = destination.resolve(source.getFileName());
            }
            Files.createDirectories(destination.getParent());
            Files.copy(source, destination);
            copied = true;
        }
        assertTrue(copied);
        Path output = build.resolve("maven.log");
        var maven = new ArrayList<>(OS.WINDOWS.isCurrentOs()
                ? List.of("cmd.exe", "/d", "/c", "mvn.cmd") : List.of("mvn"));
        maven.addAll(List.of("-o", "-B", "-ntp", "-f", build.resolve("pom.xml").toString(),
                "-pl", ":dnscheck-service,:dnscheck-cli", "-am", "validate"));
        Process process = new ProcessBuilder(maven)
                .directory(build.toFile()).redirectErrorStream(true).redirectOutput(output.toFile()).start();
        try {
            assertTrue(process.waitFor(60, TimeUnit.SECONDS), "Docker reactor validation timed out");
            assertEquals(0, process.exitValue(), () -> {
                try { return Files.readString(output); }
                catch (java.io.IOException e) { return e.toString(); }
            });
        } finally {
            if (process.isAlive()) process.destroyForcibly();
        }
    }
}
