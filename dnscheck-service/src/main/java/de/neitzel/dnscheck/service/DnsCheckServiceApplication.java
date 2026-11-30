package de.neitzel.dnscheck.service;

import io.quarkus.runtime.Quarkus;
import io.quarkus.runtime.annotations.QuarkusMain;

/**
 * Starts the DNSCheck service, including operator sessions and scheduled reconciliation.
 */
@QuarkusMain
public class DnsCheckServiceApplication {

    /** Creates an instance of {@code DnsCheckServiceApplication}. */
    public DnsCheckServiceApplication() {}

    /**
     * Launches the Quarkus runtime.
     *
     * @param args Command-line arguments forwarded to Quarkus.
     */
    public static void main(String[] args) {
        Quarkus.run(args);
    }
}
