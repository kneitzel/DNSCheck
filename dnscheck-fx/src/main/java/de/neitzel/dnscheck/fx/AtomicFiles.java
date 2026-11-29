package de.neitzel.dnscheck.fx;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Moves a completed temporary file into place. */
final class AtomicFiles {
    /** Restricts construction of the file replacement utility. */
    private AtomicFiles() {}

    /**
     * Replaces the destination with the completed temporary file.
     *
     * @param temp completed temporary file
     * @param target destination for the operation
     * @throws IOException if the temporary file cannot replace the destination
     */
    static void replace(Path temp, Path target) throws IOException {
        try {
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException unsupported) {
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
