package de.neitzel.dnscheck.fx.model;

import de.neitzel.dnscheck.core.zone.LocalZoneDirectory;
import lombok.Getter;
import lombok.Setter;

/** One local .domain file, including its validation error if it cannot be used. */
@Getter
@Setter
public class CatalogEntryModel {

    /** Creates an instance of {@code CatalogEntryModel}. */
    public CatalogEntryModel() {}

    /** Zone identifier displayed in the catalog. */
    private String zone = "";
    /** Configured server providing authoritative DNS data. */
    private String nameserver = "";
    /** Name of the local TSIG key file for this zone. */
    private String keyFile = "";
    /** Whether the underlying definition passed local validation. */
    private boolean valid;
    /** Catalog diagnostic when the definition could not be opened. */
    private String error = "";

    /**
     * Converts a local directory entry into its desktop catalog representation.
     *
     * @param entry local catalog row for the selected zone
     * @return desktop representation of the catalog entry
     */
    public static CatalogEntryModel from(LocalZoneDirectory.Entry entry) {
        CatalogEntryModel model = new CatalogEntryModel();
        model.setZone(entry.zone());
        model.setNameserver(entry.nameserver());
        model.setKeyFile(entry.keyFile());
        model.setValid(entry.valid());
        model.setError(entry.error() == null ? "" : entry.error());
        return model;
    }

    /**
     * Provides the catalog reference used to identify the selected zone.
     *
     * @return zone identifier used by the catalog
     */
    public String getCatalogRef() {
        return zone;
    }

    @Override
    public String toString() {
        return zone;
    }
}
