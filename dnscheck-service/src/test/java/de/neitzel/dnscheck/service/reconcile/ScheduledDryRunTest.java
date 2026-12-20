package de.neitzel.dnscheck.service.reconcile;

import de.neitzel.dnscheck.core.dns.LiveZoneClient;
import de.neitzel.dnscheck.core.dns.NsupdateClient;
import de.neitzel.dnscheck.core.model.LiveZone;
import de.neitzel.dnscheck.service.api.generated.model.ReconciliationStatusResponse;
import de.neitzel.dnscheck.service.api.generated.model.ZoneOutcome;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.quarkus.test.junit.mockito.InjectSpy;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Measures real scheduled invocations with the network clients replaced on their worker thread. */
@QuarkusTest
@TestProfile(ScheduledDryRunTest.Profile.class)
class ScheduledDryRunTest {
    /** Creates the scheduler observer. */
    ScheduledDryRunTest() {}

    /** A dedicated catalog and a period well above the scheduler's one-second tick. */
    public static class Profile implements QuarkusTestProfile {
        /** Creates the isolated test profile. */
        public Profile() {}

        /** @return schedule and test-only catalog paths */
        @Override
        public Map<String, String> getConfigOverrides() {
            String root = "target/scheduled-" + java.util.UUID.randomUUID();
            return Map.of("quarkus.scheduler.enabled", "true", "dnscheck.schedule.interval", "4s",
                    "dnscheck.dry-run", "true", "dnscheck.zones.dir", root + "/zones",
                    "dnscheck.keys.dir", root + "/keys");
        }
    }

    /** The scheduler invokes this bean. The test never requests reconciliation. */
    @InjectSpy
    ReconciliationService service;

    /** @param start monotonic entry time in nanoseconds
     * @param time corresponding wall clock time
     * @param status result observed on return
     * @param writes number of calls on the update client
     */
    private record Run(long start, Instant time, ReconciliationStatusResponse status, int writes) {}

    /**
     * Asserts two consecutive intervals and the actual drift plan on each pass.
     * @throws Exception if fixture creation or observation fails
     */
    @Test
    void observesThreeScheduledRuns() throws Exception {
        var runs = new LinkedBlockingQueue<Run>();
        var zones = Set.of("one.test", "two.test");
        var live = Map.of("one.test", new LiveZone("one.test", 600, List.of()),
                "two.test", new LiveZone("two.test", 600, List.of()));
        var catalog = Files.createDirectories(Path.of(service.config.zones().dir(), "admin.u"));
        var keys = Files.createDirectories(Path.of(service.config.keys().dir(), "admin.u"));
        Files.writeString(keys.resolve("fixture.key"), """
                key "fixture" {
                    algorithm hmac-sha256;
                    secret "ZmFrZQ==";
                };
                """);
        doAnswer(call -> {
            long start = System.nanoTime();
            Instant time = Instant.now();
            try (var reads = mockConstruction(LiveZoneClient.class, (client, context) ->
                    when(client.load(anyString(), eq("127.0.0.1"), any()))
                            .thenAnswer(query -> live.get(query.getArgument(0, String.class))));
                 var updates = mockConstruction(NsupdateClient.class)) {
                var status = (ReconciliationStatusResponse) call.callRealMethod();
                int writes = mockingDetails(updates.constructed().getFirst()).getInvocations().size();
                runs.add(new Run(start, time, status, writes));
                return status;
            }
        }).when(service).reconcileAllInternal(anyBoolean());
        for (String zone : zones) {
            Files.writeString(catalog.resolve(zone + ".json"), """
                    {"zone":"%s","nameserver":"127.0.0.1","keyFile":"admin.u/fixture.key",
                     "records":[{"name":"mail","type":"A","rdata":"192.0.2.10"}]}
                    """.formatted(zone));
        }
        // Ignore a start racing fixture creation, never skip a subsequent run.
        long ready = System.nanoTime();
        long previous = 0;
        for (int i = 0; i < 3; i++) {
            Run run = runs.poll(15, TimeUnit.SECONDS);
            assertNotNull(run);
            if (i == 0 && run.start() < ready) {
                i--;
                continue;
            }
            var result = run.status();
            System.out.printf("scheduled %s %s dry=%s zones=%s writes=%d%n", run.time(),
                    result.getStatus(), result.getDryRun(), result.getZoneOutcomes().size(), run.writes());
            if (previous != 0) {
                assertEquals(4000, (run.start() - previous) / 1_000_000.0, 1250);
            }
            previous = run.start();
            assertTrue(result.getDryRun());
            assertEquals(ReconciliationStatusResponse.StatusEnum.COMPLETED, result.getStatus());
            assertEquals(2, result.getZoneOutcomes().size());
            assertEquals(zones.stream().map(zone -> "admin.u/" + zone).collect(Collectors.toSet()),
                    result.getZoneOutcomes().stream().map(ZoneOutcome::getZone).collect(Collectors.toSet()));
            for (var outcome : result.getZoneOutcomes()) {
                assertEquals(ZoneOutcome.OutcomeEnum.DRIFT_DETECTED, outcome.getOutcome());
                assertEquals(1, outcome.getPlannedChanges().size());
            }
            assertEquals(0, run.writes());
            assertTrue(live.values().stream().allMatch(zone -> zone.records().isEmpty()));
        }
    }
}
