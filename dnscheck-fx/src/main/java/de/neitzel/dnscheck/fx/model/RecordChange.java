package de.neitzel.dnscheck.fx.model;

import de.neitzel.dnscheck.core.model.RecordSpec;

/**
 * Explicit and independent file-storage and immediate-DNS choices from the record dialog.
 *
 * @param original existing record row, if editing an entry
 * @param replacement proposed record specification
 * @param store whether to persist the edit in the local zone definition
 * @param online whether to apply this change to authoritative DNS
 */
public record RecordChange(RecordRow original, RecordSpec replacement, boolean store, boolean online) {
    /**
     * Captures an edit and its independent file and live-DNS destinations.
     *
     * @param original existing record row, if editing an entry
     * @param replacement proposed record specification
     * @param store whether to persist the edit in the local zone definition
     * @param online whether to apply this change to authoritative DNS
     */
    public RecordChange {
        if (!store && !online && (original == null || original.stored() == null)) {
            throw new IllegalArgumentException("Choose file storage or an immediate DNS change.");
        }
        if (original != null && original.readOnly() || replacement.type().equalsIgnoreCase("SOA")) {
            throw new IllegalArgumentException("SOA records are displayed read-only.");
        }
    }
}
