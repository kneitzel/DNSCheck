# DNSCheck · Development

[User guide](USER_GUIDE.md) · [Operations and troubleshooting](OPERATIONS.md) · [Specification](SPECIFICATION.md) · [Verification](VERIFICATION.md) · [Overview](README.md)

Each chapter follows one workflow into the responsible components. Use the verification tables to find the tests for a rule.

## Contents

1. [Build and API contracts](#build-and-api-contracts)
2. [Login and recovery](#login-and-recovery)
3. [Operators, groups and rights](#operators-groups-and-rights)
4. [Service catalog and transfer](#service-catalog-and-transfer)
5. [Key files and references](#key-files-and-references)
6. [Drift, TTL and deletion markers](#drift-ttl-and-deletion-markers)
7. [Scheduled and manual reconciliation](#scheduled-and-manual-reconciliation)
8. [Record management in the service](#record-management-in-the-service)
9. [Local zone directory](#local-zone-directory)
10. [Unattended CLI use](#unattended-cli-use)
11. [Desktop workspace and settings](#desktop-workspace-and-settings)
12. [Record grid and live refresh](#record-grid-and-live-refresh)
13. [Desktop record changes](#desktop-record-changes)

## Build and API contracts
<!-- doc: id=api.implementation kind=implementation audience=developer -->
<!-- relates: API-01 API-02 API-03 -->

The [checked-in contract](../dnscheck-service/src/main/resources/openapi.yml) drives Java server interfaces and the TypeScript client. [ReconciliationResourceImpl](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/ReconciliationResourceImpl.java#L38) handles health and status through the generated interface. The [frontend build](../dnscheck-service/src/main/frontend/package.json) runs code generation before compilation. The [container build](../Dockerfile) selects CLI and service with their core dependency.

## Login and recovery
<!-- doc: id=access.implementation kind=implementation audience=developer -->
<!-- relates: ACCESS-01 ACCESS-02 ACCESS-03 ACCESS-04 ACCESS-05 -->

[OperatorBootstrap](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorBootstrap.java#L57) checks existing operators. [OperatorMfaService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorMfaService.java#L71) separates pending setup, confirmation, cancellation and reset. [OperatorAuthService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorAuthService.java#L76) authenticates the operator before [AuthResourceImpl](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/AuthResourceImpl.java#L94) issues an HTTP-only cookie. Its requested lifetime is eight hours. [SessionService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/SessionService.java#L71) stores and looks up sessions in process memory. A restart loses this state.

## Operators, groups and rights
<!-- doc: id=rights.implementation kind=implementation audience=developer -->
<!-- relates: RIGHTS-01 RIGHTS-02 RIGHTS-03 RIGHTS-04 -->

[OperatorRightsService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorRightsService.java#L75) combines the admin right, derived ownership and supplemental rights. Personal ownership and membership in the owning group grant access without a stored per-zone grant. [RightsSummaryService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/RightsSummaryService.java) explains the sources. [OperatorRightsService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorRightsService.java#L115) additionally checks the target namespace for creation. The React catalog uses a shared [management flag](../dnscheck-service/src/main/frontend/src/App.tsx#L106-L123) for several controls. The service evaluates each request separately.

## Service catalog and transfer
<!-- doc: id=catalog.implementation kind=implementation audience=developer -->
<!-- relates: CATALOG-01 CATALOG-02 CATALOG-03 CATALOG-04 -->

[ZoneCatalog](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneCatalog.java#L114) inspects each scoped file, including validation failures. [ZoneCatalog](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneCatalog.java#L59) skips invalid entries during bulk loading. [ZoneDefinitionMutator](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneDefinitionMutator.java#L137) relocates the definition and retains its key reference. [ZoneCatalogService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneCatalogService.java#L159) updates supplemental grants. Deleting the definition removes management of that entry without deleting the live DNS zone.

## Key files and references
<!-- doc: id=keys.implementation kind=implementation audience=developer -->
<!-- relates: KEY-01 KEY-02 KEY-03 KEY-04 -->

[ScopedKeyFileStore](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/key/ScopedKeyFileStore.java) manages scoped files and [ZoneKeyReferenceScanner](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/key/ZoneKeyReferenceScanner.java) traces use by definitions. [KeyUsageService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/keys/KeyUsageService.java) filters missing-key information. Selecting an available key and reading its secret are different operations. Service key paths and local filenames follow [different conventions](USER_GUIDE.md#local-zone-directory).

## Drift, TTL and deletion markers
<!-- doc: id=drift.implementation kind=implementation audience=developer -->
<!-- relates: DRIFT-01 DRIFT-02 DRIFT-03 DRIFT-04 DRIFT-05 -->

[ZoneDefinitionStore](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneDefinitionStore.java#L150) normalizes file entries. [DriftDetector](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/drift/DriftDetector.java#L55) searches for exact data and compares only enforced TTLs. [DriftDetector](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/drift/DriftDetector.java#L99) plans separate deletions. [ZoneViewMerger](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zoneview/ZoneViewMerger.java#L36) prepares explanatory statuses for the service. [NsupdateClient](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/dns/NsupdateClient.java#L62) constructs one signed dnsjava dynamic update for the planned changes in a zone. TTL replacement removes and re-adds the same value.

## Scheduled and manual reconciliation
<!-- doc: id=runs.implementation kind=implementation audience=developer -->
<!-- relates: RUN-01 RUN-02 RUN-03 RUN-04 RUN-05 -->

[ReconciliationService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/reconcile/ReconciliationService.java#L68) schedules the configured default. [ReconciliationService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/reconcile/ReconciliationService.java#L80) checks global administration and [ReconciliationService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/reconcile/ReconciliationService.java#L102) checks scoped write access. [DefaultReconciliationEngine](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/reconcile/DefaultReconciliationEngine.java#L198) requests AXFR and computes changes before the dry-run branch. Only a nonempty live plan reaches the updater. The service keeps its latest result in process memory and filters outcomes by effective read rights.

## Record management in the service
<!-- doc: id=records.implementation kind=implementation audience=developer -->
<!-- relates: RECORD-01 RECORD-02 RECORD-03 RECORD-04 RECORD-05 RECORD-06 RECORD-07 -->

[ZoneRecordService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneRecordService.java#L224) checks write access, loads the definition, runs the requested lifecycle action, sends nonempty changes and refreshes the view. [ZoneRecordLifecycle](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneRecordLifecycle.java#L108) demotes an entry. [ZoneRecordLifecycle](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneRecordLifecycle.java#L136) builds an explicit deletion. [ZoneDeletionMarkerService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneDeletionMarkerService.java) manages continuing intent independently. The [operator reference](USER_GUIDE.md#record-actions) lists the controls.

[RecordTypeSelect](../dnscheck-service/src/main/frontend/src/components/ZoneViewPanel.tsx#L31) renders the shared [catalog](../dnscheck-core/src/main/resources/dns-record-types.json) in file order. The option text is the type mnemonic. Its value is the spelling accepted by dnsjava, such as `TYPE261` for RESINFO. [Creation](../dnscheck-service/src/main/frontend/src/App.tsx#L186) submits that value and clears name, data and TTL on success. [Modification](../dnscheck-service/src/main/frontend/src/App.tsx#L319) takes the identity from the chosen row. The API still accepts a string for the type.

## Local zone directory
<!-- doc: id=local.implementation kind=implementation audience=developer -->
<!-- relates: LOCAL-01 LOCAL-02 LOCAL-03 LOCAL-04 -->

[LocalZoneDirectory](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectory.java#L54) discovers definitions directly below the selected directory and [LocalZoneDirectory](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectory.java#L180) constrains file resolution. [ZoneDefinitionStore](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneDefinitionStore.java#L78) uses strict local JSON parsing. [LocalFileImport](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/LocalFileImport.java#L146) prepares an import and distinguishes a replacement from a new file.

## Unattended CLI use
<!-- doc: id=cli.implementation kind=implementation audience=developer -->
<!-- relates: CLI-01 CLI-02 CLI-03 -->

[ReconcileCommand](../dnscheck-cli/src/main/java/de/neitzel/dnscheck/cli/command/ReconcileCommand.java#L55) chooses a single entry or the directory. [LocalZoneDirectory](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectory.java#L112) emits an individual failure for invalid entries and continues with valid definitions. [ReconcileCommand](../dnscheck-cli/src/main/java/de/neitzel/dnscheck/cli/command/ReconcileCommand.java#L73) reports outcomes on standard output and failures on standard error. An explicit directory takes precedence over `DNSCHECK_DIRECTORY` and the current directory fallback.

## Desktop workspace and settings
<!-- doc: id=desktop.implementation kind=implementation audience=developer -->
<!-- relates: DESK-01 DESK-02 DESK-03 DESK-04 -->

[RecentDirectories](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/RecentDirectories.java) records previously opened folders in the native user configuration. [FolderLayout](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/FolderLayout.java) saves per-folder docking state in `.dnscheck-layout.json`. [DnsThemes](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/DnsThemes.java) manages appearance. Neither file is a zone definition. The separate [record grid setup](USER_GUIDE.md#record-grid-and-live-refresh) can affect every folder.

## Record grid and live refresh
<!-- doc: id=grid.implementation kind=implementation audience=developer -->
<!-- relates: GRID-01 GRID-02 GRID-03 -->

[ZoneRecordGrid](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/view/ZoneRecordGrid.java) supplies stable keys and grouping behavior to the [FXML grid](../dnscheck-fx/src/main/resources/de/neitzel/dnscheck/fx/view/Zone.fxml). [ZoneEditor](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/model/ZoneEditor.java) keeps file intent distinct from merged rows. [ZoneFiles](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L112) includes SOA in the desktop transfer. File, live and removal indicators explain row provenance alongside the status text.

## Desktop record changes
<!-- doc: id=editor.implementation kind=implementation audience=developer -->
<!-- relates: EDIT-01 EDIT-02 EDIT-03 EDIT-04 EDIT-05 -->

[ZoneFiles](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L125) validates zone membership, type and data. [ZoneFiles](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) re-reads the definition, compares the expected snapshot and records file intent. For immediate changes it loads the live zone and computes targeted operations. An ignored TTL on an existing record retains its current value. An online addition can use the live default.

[RecordDialog](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/view/RecordDialog.java#L187) and the [web creation form](../dnscheck-service/src/main/frontend/src/components/ZoneViewPanel.tsx#L31) share a [type catalog](../dnscheck-core/src/main/resources/dns-record-types.json) based on the [IANA RR TYPE registry](https://www.iana.org/assignments/dns-parameters/dns-parameters.xhtml#dns-parameters-4) as of 2026-12-21. It omits SOA, query types and pseudo-records. Each name maps to the spelling accepted by dnsjava, including numeric codes for newer types. The dialog adds an unlisted current type only to that row’s choices. When refreshing the catalog, keep keys in alphabetical order, check each value against dnsjava and rebuild both clients.
