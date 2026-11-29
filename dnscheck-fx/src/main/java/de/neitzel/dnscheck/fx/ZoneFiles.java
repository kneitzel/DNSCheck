package de.neitzel.dnscheck.fx;

import de.neitzel.dnscheck.core.dns.LiveZoneClient;
import de.neitzel.dnscheck.core.dns.NsupdateClient;
import de.neitzel.dnscheck.core.model.*;
import de.neitzel.dnscheck.core.reconcile.ZoneReconciliationResult;
import de.neitzel.dnscheck.core.util.GlobMatcher;
import de.neitzel.dnscheck.core.zone.LocalZoneDirectory;
import de.neitzel.dnscheck.core.zone.ZoneNameNormalizer;
import de.neitzel.dnscheck.core.zone.ZoneDefinitionStore;
import de.neitzel.dnscheck.fx.model.*;
import jakarta.inject.Singleton;
import org.xbill.DNS.DClass;
import org.xbill.DNS.Name;
import org.xbill.DNS.Type;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Desktop file access and explicit, record-scoped live DNS operations. */
@Singleton
public class ZoneFiles {
    /** Reads authoritative records for the desktop editor. */
    private final LiveZoneClient liveClient;
    /** Applies the operator's selected DNS changes. */
    private final NsupdateClient updater;
    /** Reads and writes the local JSON definition format. */
    private final ZoneDefinitionStore definitions = ZoneDefinitionStore.localDirectoryStore();

    /** Connects the desktop file operations to their production DNS services. */
    public ZoneFiles() { this(new LiveZoneClient(), new NsupdateClient()); }
    /**
     * Connects desktop file operations to supplied DNS read and update services.
     *
     * @param liveClient client used to read authoritative zone data
     * @param updater client applying planned DNS changes
     */
    ZoneFiles(LiveZoneClient liveClient, NsupdateClient updater) {
        this.liveClient = liveClient;
        this.updater = updater;
    }

    /**
     * Scans a folder and converts its valid and invalid definitions into catalog rows.
     *
     * @param directory local folder containing zone definitions and keys
     * @return catalog rows including per-entry diagnostics
     * @throws IOException if the required local definition or key cannot be accessed or parsed
     */
    public List<CatalogEntryModel> load(Path directory) throws IOException {
        try (var files = Files.list(directory)) {
            if (files.noneMatch(file -> file.getFileName().toString().endsWith(".domain"))) return List.of();
        }
        return new LocalZoneDirectory(directory).entries().stream().map(CatalogEntryModel::from).toList();
    }
    /**
     * Builds a zone editor from the selected local catalog entry.
     *
     * @param directory local folder containing zone definitions and keys
     * @param entry local catalog row for the selected zone
     * @return editor initialized from the selected definition
     * @throws IOException if the required local definition or key cannot be accessed or parsed
     */
    public ZoneEditor open(Path directory, CatalogEntryModel entry) throws IOException {
        return ZoneEditor.from(new LocalZoneDirectory(directory).read(entry.getZone()));
    }
    /**
     * Parses one local zone definition from disk.
     *
     * @param source source file to read or import
     * @return parsed and validated zone definition
     * @throws IOException if the required local definition or key cannot be accessed or parsed
     */
    public ZoneDefinition readDefinition(Path source) throws IOException {
        Path file = source.toAbsolutePath().normalize();
        Path real = file.toRealPath();
        if (!real.startsWith(file.getParent().toRealPath()) || !Files.isRegularFile(real)) {
            throw new IOException("Zone file must stay inside the working folder.");
        }
        return definitions.read(file);
    }

    /**
     * Writes the editor's definition to its source path.
     *
     * @param editor editable local zone model
     * @throws IOException if the required local definition or key cannot be accessed or parsed
     */
    public void save(ZoneEditor editor) throws IOException {
        var definition = editor.toDefinition();
        if (!Objects.equals(readDefinition(definition.sourcePath()), editor.getDiskDefinition())) {
            throw new IOException("Zone file changed on disk. Reload it before saving.");
        }
        directory(definition).write(definition);
        editor.markSaved();
    }
    /**
     * Reconciles the named local zone with optional dry-run planning.
     *
     * @param directory local folder containing zone definitions and keys
     * @param zone DNS zone to read, edit or reconcile
     * @param dryRun whether to compute changes without writing them to DNS
     * @return reconciliation result for the requested zone
     */
    public ZoneReconciliationResult reconcile(Path directory, String zone, boolean dryRun) {
        return new LocalZoneDirectory(directory).reconcile(zone, dryRun);
    }
    /**
     * Transfers authoritative records using the server and key in the definition.
     *
     * @param definition local zone definition used for this operation
     * @return authoritative snapshot including displayable records
     * @throws IOException if the authoritative zone transfer fails
     */
    public LiveZone readLive(ZoneDefinition definition) throws IOException {
        return liveClient.loadIncludingSoa(definition.zone(), definition.nameserver(),
                directory(definition).readKey(definition.keyFile()));
    }

    /**
     * Validate and canonicalize one edited record without accessing the network.
     *
     * @param zone DNS zone to read, edit or reconcile
     * @param record proposed expected record or removal marker to validate
     * @return validated record specification
     * @throws IOException if the required local definition or key cannot be accessed or parsed
     */
    public static RecordSpec validateRecord(String zone, RecordSpec record) throws IOException {
        ZoneNameNormalizer normalizer = new ZoneNameNormalizer();
        String name = normalizer.normalize(record.nameFqdn(), zone);
        Name dnsName = normalizer.toDnsName(name);
        if (!dnsName.subdomain(normalizer.toDnsName(normalizer.normalize("@", zone)))) {
            throw new IllegalArgumentException("Record name must belong to " + zone);
        }
        int type = Type.value(record.type().toUpperCase(), true);
        if (type < 0 || !Type.isRR(type) || type == Type.SOA) {
            throw new IllegalArgumentException("Unsupported editable record type: " + record.type());
        }
        String rdata = record.rdata();
        if (!record.deletionMarker()) {
            var parsed = org.xbill.DNS.Record.fromString(dnsName, type, DClass.IN, 3600, rdata, Name.root);
            rdata = parsed.rdataToString();
        }
        return new RecordSpec(name, Type.string(type), rdata, record.rdataPattern(),
                record.deletionMarker(), record.ttlPolicy());
    }

    /**
     * File intent is committed first. A failed online step is reported separately and never rolls it back.
     *
     * @param expected desired records specified for the zone
     * @param request confirmed record edit and its selected destinations
     * @return result of the selected file and DNS changes
     * @throws IOException if the required local definition or key cannot be accessed or parsed
     */
    public MutationResult applyRecord(ZoneDefinition expected, RecordChange request) throws IOException {
        LocalZoneDirectory directory = directory(expected);
        ZoneDefinition current = directory.read(expected.zone());
        if (!current.equals(expected)) throw new IOException("The domain file changed on disk. Reload it before editing records.");
        RecordSpec replacement = validateRecord(current.zone(), request.replacement());
        List<RecordSpec> records = new ArrayList<>(current.records());
        RecordSpec original = request.original() == null ? null : request.original().stored();
        int index = original == null ? -1 : records.indexOf(original);
        if (original != null && index < 0) throw new IOException("The file entry no longer exists. Reload the domain.");
        if (index >= 0) records.remove(index);
        if (request.store()) {
            if (records.contains(replacement)) throw new IllegalArgumentException("This entry is already stored in the domain file.");
            records.add(index < 0 ? records.size() : index, replacement);
        }
        ZoneDefinition updated = new ZoneDefinition(current.zone(), current.nameserver(), current.keyFile(), records, current.sourcePath());
        boolean fileChanged = !updated.equals(current);
        if (fileChanged) {
            directory.write(updated);
            // The JSON writer normalizes optional fields; keep the exact new on-disk snapshot for later edits.
            updated = directory.read(updated.zone());
        }
        String fileMessage = fileChanged ? "Domain file saved. " : "Domain file unchanged. ";
        if (!request.online()) return new MutationResult(updated, null, false, false, fileMessage + "No online change requested.");
        try {
            LiveZone live = readLive(updated);
            List<PlannedChange> changes = plan(request, replacement, live);
            updater.apply(updated.zone(), updated.nameserver(), directory.readKey(updated.keyFile()), changes);
            try {
                LiveZone refreshed = readLive(updated);
                return new MutationResult(updated, refreshed, true, true,
                        fileMessage + (changes.isEmpty() ? "Live DNS already matches." : "Live DNS updated."));
            } catch (Exception refreshFailure) {
                return new MutationResult(updated, null, true, true,
                        fileMessage + "Live update completed, but refresh failed: " + text(refreshFailure));
            }
        } catch (Exception onlineFailure) {
            return new MutationResult(updated, null, true, false,
                    fileMessage + "Live update failed or could not be confirmed: " + text(onlineFailure));
        }
    }

    /**
     * Computes the DNS operations for the requested record edit and live snapshot.
     *
     * @param request confirmed record edit and its selected destinations
     * @param replacement proposed record specification
     * @param live authoritative zone snapshot used to plan the mutation
     * @return changes needed to apply the selected edit
     */
    private static List<PlannedChange> plan(RecordChange request, RecordSpec replacement, LiveZone live) {
        List<PlannedChange> changes = new ArrayList<>();
        if (replacement.deletionMarker()) {
            for (DnsRecord record : live.records()) {
                if (record.nameFqdn().equalsIgnoreCase(replacement.nameFqdn())
                        && record.type().equalsIgnoreCase(replacement.type())
                        && GlobMatcher.matches(replacement.rdataPattern(), record.rdata())) {
                    changes.add(change(ChangeAction.DELETE, record, null));
                }
            }
            return List.copyOf(changes);
        }
        DnsRecord previous = request.original() == null ? null : request.original().live();
        if (previous != null) {
            DnsRecord selected = previous;
            previous = live.records().stream().filter(record -> sameRecord(record, selected)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("The selected live record changed. Refresh before applying this edit."));
        }
        long ttl = replacement.ttlPolicy() instanceof TtlPolicy.Ignore && previous != null
                ? previous.ttl() : replacement.ttlPolicy().resolveSeconds(live.defaultTtl());
        DnsRecord desired = new DnsRecord(replacement.nameFqdn(), replacement.type(), replacement.rdata(), ttl);
        if (previous != null && !sameRecord(previous, desired)) changes.add(change(ChangeAction.DELETE, previous, null));
        DnsRecord target = live.records().stream().filter(record -> sameRecord(record, desired)).findFirst().orElse(null);
        if (target == null) changes.add(change(ChangeAction.ADD, desired, ttl));
        else if (target.ttl() != ttl) changes.add(change(ChangeAction.UPDATE, desired, ttl));
        return List.copyOf(changes);
    }

    /**
     * Checks whether the two records represent the same live record data.
     *
     * @param left first record to compare
     * @param right second record to compare
     * @return true when both sides identify the same record data
     */
    private static boolean sameRecord(DnsRecord left, DnsRecord right) {
        return left.nameFqdn().equalsIgnoreCase(right.nameFqdn()) && left.type().equalsIgnoreCase(right.type())
                && Objects.equals(left.rdata(), right.rdata());
    }
    /**
     * Builds one planned DNS operation with the appropriate TTL.
     *
     * @param action DNS update action to perform
     * @param record live DNS record involved in the change
     * @param ttl time-to-live value or policy for this record
     * @return planned DNS update
     */
    private static PlannedChange change(ChangeAction action, DnsRecord record, Long ttl) {
        return new PlannedChange(action, record.nameFqdn(), record.type(), record.rdata(), ttl, "desktop record edit");
    }
    /**
     * Resolves local folder operations for the definition's source file.
     *
     * @param definition local zone definition used for this operation
     * @return operations rooted in the definition's local directory
     */
    private static LocalZoneDirectory directory(ZoneDefinition definition) {
        return new LocalZoneDirectory(definition.sourcePath().toAbsolutePath().getParent());
    }
    /**
     * Extracts a readable diagnostic from a failed file or DNS operation.
     *
     * @param failure cause of the failed operation
     * @return readable cause of failure
     */
    private static String text(Exception failure) {
        return failure.getMessage() == null ? failure.getClass().getSimpleName() : failure.getMessage();
    }
    /**
     * Records persisted intent and the outcome of an optional live DNS update.
     *
     * @param definition local zone definition used for this operation
     * @param live live zone snapshot associated with the result
     * @param onlineAttempted whether the live update was attempted
     * @param onlineApplied whether the requested DNS update succeeded
     * @param message diagnostic or progress text shown to the operator
     */
    public record MutationResult(ZoneDefinition definition, LiveZone live, boolean onlineAttempted,
                                 boolean onlineApplied, String message) {}
}
