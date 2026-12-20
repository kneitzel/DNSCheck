# Scheduled and manual reconciliation

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=runs.task kind=task audience=user -->
<!-- relates: RUN-01 RUN-02 RUN-03 RUN-04 RUN-05 -->

**Read outcomes and confirm the scope of a dry-run**

1. Check the effective deployment settings. The service interval is 15 minutes by default. The checked-in service properties set dry-run to false, while the example Compose file requests true. The global dashboard action explicitly requests dry-run.

2. For one authorized entry, open its zone view and choose a dry-run. Check the owner, zone, `dryRun` and the list of planned changes. Use `POST /api/v1/zones/{owner}/{zoneName}/reconcile?dryRun=true` in authenticated automation. Only an admin may request `POST /api/v1/reconcile?dryRun=true` for the full scope.

3. Distinguish unchanged success, drift detected during preview, updates sent and failure. Check all expected entries, including invalid catalog rows skipped by bulk loading. A later per-zone or scheduled run can replace the last status.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| RUN-01 | Drift is present and the engine is invoked in dry-run mode. | The result identifies drift and the updater is not called. |
| RUN-02 | A service request omits the dry-run parameter. | The configured default is used. |
| RUN-03 | A writer requests a scoped preview and a reader requests the same action. | The writer receives one scoped result. The reader receives 403. |
| RUN-04 | A regular operator views the latest status. | Only authorized zone outcomes are visible. |
| RUN-05 | A service starts with scheduled reconciliation enabled. | The scheduler invokes reconciliation using the configured interval and mode. |

## Implementation
<!-- doc: id=runs.implementation kind=implementation audience=developer -->
<!-- relates: RUN-01 RUN-02 RUN-03 RUN-04 RUN-05 -->

[ReconciliationService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/reconcile/ReconciliationService.java#L68) schedules the configured default. [ReconciliationService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/reconcile/ReconciliationService.java#L80) checks global administration and [ReconciliationService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/reconcile/ReconciliationService.java#L102) checks scoped write access. [DefaultReconciliationEngine](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/reconcile/DefaultReconciliationEngine.java#L198) requests AXFR and computes changes before the dry-run branch. Only a nonempty live plan reaches the updater. The service keeps its latest result in process memory and filters outcomes by effective read rights.

## Operations and recovery
<!-- doc: id=runs.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: RUN-01 RUN-02 RUN-03 RUN-04 RUN-05 -->

After a timeout, obtain a new transfer before retrying. A request may have reached the server even when its response was lost. Check name resolution, key path, transfer authorization and update permission separately. Avoid overlapping scheduled and CLI writes. Restoring a definition changes the next plan and does not restore DNS automatically.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| RUN-01 | [DefaultReconciliationEngine](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/reconcile/DefaultReconciliationEngine.java#L198) | **Covered** · [DefaultReconciliationEngineTest](../../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/reconcile/DefaultReconciliationEngineTest.java#L40) · The engine test checks the scoped result and updater interactions. |
| RUN-02 | [ReconciliationResourceImpl](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/ReconciliationResourceImpl.java#L63) | **Covered** · [ReconciliationApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/ReconciliationApiTest.java#L137) · The test profile explicitly supplies true. |
| RUN-03 | [ReconciliationService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/reconcile/ReconciliationService.java#L102) | **Covered** · [PerZoneReconciliationApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/PerZoneReconciliationApiTest.java#L78), [PerZoneReconciliationApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/PerZoneReconciliationApiTest.java#L97) · The tests check the scoped name and mode as well as denial. |
| RUN-04 | [ReconciliationService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/reconcile/ReconciliationService.java#L140) | **Covered** · [ReconciliationApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/ReconciliationApiTest.java#L167), [ReconciliationApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/ReconciliationApiTest.java#L184) · Assertions check included and excluded entries. |
| RUN-05 | [ReconciliationService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/reconcile/ReconciliationService.java#L68) | **Complete** · [ScheduledDryRunTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/reconcile/ScheduledDryRunTest.java) (3637878, macOS ARM64, OpenJDK 25.0.5.1) · Three consecutive scheduler entries at a four-second period (±1.25 s) each reported drift in both test zones with no writes to the simulated DNS clients. |

A preview reaches the server for reads. The engine fixture uses an injected client. The service test profile disables scheduling, so actual recurrence and execution duration require a separate check.
