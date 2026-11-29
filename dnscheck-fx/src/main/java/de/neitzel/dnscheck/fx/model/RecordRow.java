package de.neitzel.dnscheck.fx.model;

import de.neitzel.dnscheck.core.model.DnsRecord;
import de.neitzel.dnscheck.core.model.LiveZone;
import de.neitzel.dnscheck.core.model.RecordSpec;
import de.neitzel.dnscheck.core.model.ZoneDefinition;
import de.neitzel.dnscheck.core.util.GlobMatcher;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A file entry, its matching live record, or a record found only in live DNS.
 *
 * @param stored record specification present in the local definition
 * @param live matching authoritative record, or null when unavailable
 * @param status comparison status rendered for this row
 */
public record RecordRow(RecordSpec stored, DnsRecord live, String status) {
    /** Identifies how a displayed row relates to the local definition. */
    public enum Kind {
        /** An expected DNS record stored in the definition. */
        ENFORCED,
        /** A removal marker stored in the definition. */
        REMOVAL,
        /** A DNS record present only in the live snapshot. */
        LIVE
    }

    /**
     * Classifies the row from its stored specification and live record.
     *
     * @return classification of this row
     */
    public Kind kind() {
        return stored == null ? Kind.LIVE : stored.deletionMarker() ? Kind.REMOVAL : Kind.ENFORCED;
    }

    /**
     * Formats the entry category for the record grid.
     *
     * @return display label for the entry category
     */
    public String entry() {
        return switch (kind()) {
            case ENFORCED -> "✓ Enforced entry";
            case REMOVAL -> "− Enforced removal";
            case LIVE -> "● Live only";
        };
    }

    /**
     * Selects the owner name from the stored or live side of the row.
     *
     * @return owner name for the displayed record
     */
    public String name() { return stored == null ? live.nameFqdn() : stored.nameFqdn(); }
    /**
     * Selects the DNS record type shown in the grid.
     *
     * @return DNS type for the displayed record
     */
    public String type() { return stored == null ? live.type() : stored.type(); }
    /**
     * Selects record data or the removal pattern for display.
     *
     * @return record data or deletion pattern for display
     */
    public String value() {
        return stored == null ? live.rdata() : stored.deletionMarker()
                ? "Pattern: " + (stored.rdataPattern() == null ? "*" : stored.rdataPattern()) : stored.rdata();
    }
    /**
     * Formats the stored TTL policy or live TTL for display.
     *
     * @return formatted TTL or policy
     */
    public String ttl() {
        if (stored == null) return Long.toString(live.ttl());
        if (stored.deletionMarker()) return "—";
        String policy = RecordEditor.from(stored).getTtl();
        return policy.isBlank() ? "Ignore" : policy.equals("-1") ? "Zone default" : policy;
    }
    /**
     * Determines whether editing is disabled for this record.
     *
     * @return true for a row protected against editing
     */
    public boolean readOnly() { return type().equalsIgnoreCase("SOA"); }

    /**
     * Pairs local entries with matching live records and retains unmatched records.
     *
     * @param definition local zone definition used for this operation
     * @param snapshot state captured before refreshing or restoring the view
     * @return stored and live records paired for display
     */
    public static List<RecordRow> merge(ZoneDefinition definition, LiveZone snapshot) {
        List<DnsRecord> live = snapshot == null ? List.of() : snapshot.records();
        List<RecordRow> rows = new ArrayList<>();
        Set<DnsRecord> claimed = new HashSet<>();
        for (RecordSpec spec : definition.records()) {
            List<DnsRecord> matches = live.stream().filter(record -> matches(spec, record)).toList();
            if (matches.isEmpty()) {
                rows.add(new RecordRow(spec, null, snapshot == null ? "Live not loaded"
                        : spec.deletionMarker() ? "Removal enforced · no live match" : "Missing in live DNS"));
            } else {
                for (DnsRecord record : matches) {
                    claimed.add(record);
                    String status = spec.deletionMarker() ? "Marked for removal"
                            : spec.ttlPolicy().isEnforced()
                                && record.ttl() != spec.ttlPolicy().resolveSeconds(snapshot.defaultTtl())
                                    ? "TTL drift" : "Live matches";
                    rows.add(new RecordRow(spec, record, status));
                }
            }
        }
        live.stream().filter(record -> !claimed.contains(record))
                .map(record -> new RecordRow(null, record, "Live only")).forEach(rows::add);
        rows.sort(Comparator.comparing(RecordRow::name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(RecordRow::type).thenComparing(RecordRow::value));
        return List.copyOf(rows);
    }

    /**
     * Tests whether the record satisfies the stored specification or deletion pattern.
     *
     * @param spec expected record or removal marker
     * @param record live DNS record involved in the change
     * @return whether this live record matches the specification
     */
    private static boolean matches(RecordSpec spec, DnsRecord record) {
        return spec.nameFqdn().equalsIgnoreCase(record.nameFqdn()) && spec.type().equalsIgnoreCase(record.type())
                && (spec.deletionMarker() ? GlobMatcher.matches(spec.rdataPattern(), record.rdata())
                    : Objects.equals(spec.rdata(), record.rdata()));
    }
}
