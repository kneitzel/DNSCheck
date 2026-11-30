package de.neitzel.dnscheck.fx.model;

import lombok.Getter;
import lombok.Setter;
import java.util.ArrayList;
import java.util.List;

/** The selected local directory and its displayed entries. */
@Getter
@Setter
public class CatalogSession {

    /** Creates an instance of {@code CatalogSession}. */
    public CatalogSession() {}

    /** Local folder selected for catalog operations. */
    private String directory = "";
    /** Zone entries from the last completed directory scan. */
    private List<CatalogEntryModel> entries = new ArrayList<>();
    /** Entry currently selected in the catalog. */
    private CatalogEntryModel selected;
    /** Latest status of the catalog operation. */
    private String outcome = "";
}
