# DNSCheck · Verification

[User guide](USER_GUIDE.md) · [Operations and troubleshooting](OPERATIONS.md) · [Development](DEVELOPMENT.md) · [Specification](SPECIFICATION.md) · [Overview](README.md)

Rule IDs connect the expected behavior with the corresponding checks.

## Contents

[Assessments](#assessments) · [Checks by rule](#verification-by-rule)

- [Build and API contracts](#api)
- [Login and recovery](#access)
- [Operators, groups and rights](#rights)
- [Service catalog and transfer](#catalog)
- [Key files and references](#keys)
- [Drift, TTL and deletion markers](#drift)
- [Scheduled and manual reconciliation](#runs)
- [Record management in the service](#records)
- [Local zone directory](#local)
- [Unattended CLI use](#cli)
- [Desktop workspace and settings](#desktop)
- [Record grid and live refresh](#grid)
- [Desktop record changes](#editor)

## Assessments

December 2026 assessment. **Complete** covers the stated case within the scope of its evidence. **Partial** records a remaining check. The tables at the end map each rule to code and checks.

### Api

**Build and API contracts** · [Rules](SPECIFICATION.md#api) · [Code and tests](#build-and-api-contracts)

| Case | Status | Outcome | Evidence | Remaining check |
| --- | --- | --- | --- | --- |
| API-01/A | Complete | The endpoint returns success and the UP status. | [AuthApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AuthApiTest.java#L125) | — |
| API-02/A | Complete | The status path uses session security and the login operation is public. | [AuthApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AuthApiTest.java#L139) | — |
| API-03/A | Complete | The Maven model can discover the desktop module while the runtime image includes service and CLI. | [inspect-image.sh](../scripts/inspect-image.sh) | — |

### Access

**Login and recovery** · [Rules](SPECIFICATION.md#access) · [Code and tests](#login-and-recovery)

| Case | Status | Outcome | Evidence | Remaining check |
| --- | --- | --- | --- | --- |
| ACCESS-01/A | Complete | The prior session no longer grants access to protected resources. | [AuthApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AuthApiTest.java#L104) | — |
| ACCESS-02/A | Complete | Pending setup is cleared. Active enrollment rejects the cancellation. | [CancelPendingMfaApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/CancelPendingMfaApiTest.java#L120) | — |
| ACCESS-03/A | Complete | The code works once. A second attempt is rejected. | [AccountMfaApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AccountMfaApiTest.java#L203) | — |
| ACCESS-04/A | Complete | Password sign-in works again and enrollment status is disabled. | [AdminMfaResetApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AdminMfaResetApiTest.java#L154) | — |
| ACCESS-05/A | Complete | The credentials resolver returns no pair. The startup path warns and skips creation. | [check-bootstrap.sh](../scripts/check-bootstrap.sh) | — |

### Rights

**Operators, groups and rights** · [Rules](SPECIFICATION.md#rights) · [Code and tests](#operators-groups-and-rights)

| Case | Status | Outcome | Evidence | Remaining check |
| --- | --- | --- | --- | --- |
| RIGHTS-01/A | Complete | The same DNS name under a different owner remains inaccessible without another grant. | [SupplementalZoneGrantsApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/SupplementalZoneGrantsApiTest.java#L145) | — |
| RIGHTS-02/A | Complete | The effective rights summary identifies inherited access. | [ManagementApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/ManagementApiTest.java#L195) | — |
| RIGHTS-03/A | Complete | Access derived only from that membership is lost. | [AdminApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AdminApiTest.java#L257) | — |
| RIGHTS-04/A | Complete | The visible identifier and tooltip retain the correct owner kind. | [ownerFolderDisplay.test.ts](../dnscheck-service/src/main/frontend/src/ownerFolderDisplay.test.ts#L5) | — |

### Catalog

**Service catalog and transfer** · [Rules](SPECIFICATION.md#catalog) · [Code and tests](#service-catalog-and-transfer)

| Case | Status | Outcome | Evidence | Remaining check |
| --- | --- | --- | --- | --- |
| CATALOG-01/A | Complete | The listing identifies invalid entries and retains the valid one. | [ZoneCatalogIntrospectionTest.java](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/ZoneCatalogIntrospectionTest.java#L30) | — |
| CATALOG-02/A | Complete | Both requests are denied. | [ZoneCatalogMutateApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneCatalogMutateApiTest.java#L123) | — |
| CATALOG-03/A | Complete | The file moves and supplemental grants follow the entry. | [ZoneOwnershipTransferApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneOwnershipTransferApiTest.java#L112) | — |
| CATALOG-04/A | Complete | The transfer is denied and the source file remains. | [ZoneOwnershipTransferApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneOwnershipTransferApiTest.java#L159) | — |

### Keys

**Key files and references** · [Rules](SPECIFICATION.md#keys) · [Code and tests](#key-files-and-references)

| Case | Status | Outcome | Evidence | Remaining check |
| --- | --- | --- | --- | --- |
| KEY-01/A | Complete | The list includes the shared key and the download is forbidden. | [GroupKeysApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/keys/GroupKeysApiTest.java#L147) | — |
| KEY-02/A | Complete | Personal and member-group references are offered without download URLs. | [ZoneKeyPickerApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/keys/ZoneKeyPickerApiTest.java#L103) | — |
| KEY-03/A | Complete | Deletion is refused and the response identifies the reference count. | [ZoneKeyPickerApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/keys/ZoneKeyPickerApiTest.java#L209) | — |
| KEY-04/A | Complete | Both the live zone view and the scoped reconciliation report the missing path. | [ZoneKeyPickerApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/keys/ZoneKeyPickerApiTest.java#L252) | — |

### Drift

**Drift, TTL and deletion markers** · [Rules](SPECIFICATION.md#drift) · [Code and tests](#drift-ttl-and-deletion-markers)

| Case | Status | Outcome | Evidence | Remaining check |
| --- | --- | --- | --- | --- |
| DRIFT-01/A | Complete | The detector requests one ADD. | [DriftDetectorTest.java](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/drift/DriftDetectorTest.java#L35) | — |
| DRIFT-02/A | Complete | The detector plans UPDATE with TTL 300. | [DriftDetectorTest.java](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/drift/DriftDetectorTest.java#L49) | — |
| DRIFT-03/A | Complete | No TTL correction is planned. | [DriftDetectorTest.java](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/drift/DriftDetectorTest.java#L66) | — |
| DRIFT-04/A | Complete | The matcher accepts any rdata value. | [GlobMatcherTest.java](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/util/GlobMatcherTest.java#L29) | — |
| DRIFT-05/A | Complete | The planner adds the missing value without deleting its sibling. | [DriftDetectorTest.java](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/drift/DriftDetectorTest.java) | — |

### Runs

**Scheduled and manual reconciliation** · [Rules](SPECIFICATION.md#runs) · [Code and tests](#scheduled-and-manual-reconciliation)

| Case | Status | Outcome | Evidence | Remaining check |
| --- | --- | --- | --- | --- |
| RUN-01/A | Complete | The result identifies drift and the updater is not called. | [DefaultReconciliationEngineTest.java](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/reconcile/DefaultReconciliationEngineTest.java#L40) | — |
| RUN-02/A | Complete | The configured default is used. | [ReconciliationApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/ReconciliationApiTest.java#L137) | — |
| RUN-03/A | Complete | The writer receives one scoped result. The reader receives 403. | [PerZoneReconciliationApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/PerZoneReconciliationApiTest.java#L78) | — |
| RUN-04/A | Complete | Only authorized zone outcomes are visible. | [ReconciliationApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/ReconciliationApiTest.java#L167) | — |
| RUN-05/A | Complete | The scheduler invokes reconciliation using the configured interval and mode. | [ScheduledDryRunTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/reconcile/ScheduledDryRunTest.java) | — |

### Records

**Record management in the service** · [Rules](SPECIFICATION.md#records) · [Code and tests](#record-management-in-the-service)

| Case | Status | Outcome | Evidence | Remaining check |
| --- | --- | --- | --- | --- |
| RECORD-01/A | Complete | The updater receives a request. The JSON is unchanged. | [ZoneRecordApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneRecordApiTest.java#L212) | — |
| RECORD-02/A | Complete | The definition drops the record and the merged result shows an ad-hoc value. | [ZoneRecordLifecycleApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneRecordLifecycleApiTest.java#L233) | — |
| RECORD-03/A | Complete | The JSON retains the glob and the view marks the match for deletion. | [DeletionMarkerApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/DeletionMarkerApiTest.java#L130) | — |
| RECORD-04/A | Complete | The request reports a gateway failure instead of an empty successful result. | [ZoneViewApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneViewApiTest.java#L252) | — |
| RECORD-05/A | Complete | The definition stores the value and the response shows enforcement. | [ZoneRecordLifecycleApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneRecordLifecycleApiTest.java#L202) | — |
| RECORD-06/A | Complete | The selected value disappears from the definition and the simulated live data. | [ZoneRecordLifecycleApiTest.java](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneRecordLifecycleApiTest.java#L284) | — |
| RECORD-07/A | Complete | The selector test and Chromium check with simulated responses establish the initial selection, all 93 options, submitted value, retained selection and fixed type on Edit. | [recordTypes.test.ts](../dnscheck-service/src/main/frontend/src/recordTypes.test.ts#L6) | — |

### Local

**Local zone directory** · [Rules](SPECIFICATION.md#local) · [Code and tests](#local-zone-directory)

| Case | Status | Outcome | Evidence | Remaining check |
| --- | --- | --- | --- | --- |
| LOCAL-01/A | Complete | Writing and reopening preserves the policies, normalized names and marker pattern. | [LocalZoneDirectoryTest.java](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectoryTest.java#L54) | — |
| LOCAL-02/A | Complete | The local catalog exposes a validation error. | [LocalZoneDirectoryTest.java](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectoryTest.java#L101) | — |
| LOCAL-03/A | Complete | Installation requires explicit permission to replace it. | [LocalFileImportTest.java](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/LocalFileImportTest.java#L48) | — |
| LOCAL-04/A | Complete | The directory rejects the external target. | [LocalZoneDirectoryTest.java](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectoryTest.java#L122) | — |

### Cli

**Unattended CLI use** · [Rules](SPECIFICATION.md#cli) · [Code and tests](#unattended-cli-use)

| Case | Status | Outcome | Evidence | Remaining check |
| --- | --- | --- | --- | --- |
| CLI-01/A | Complete | The CLI returns 1. | [ReconcileCommandTest.java](../dnscheck-cli/src/test/java/de/neitzel/dnscheck/cli/ReconcileCommandTest.java#L21) | — |
| CLI-02/A | Complete | Argument parsing returns 2. | [ReconcileCommandTest.java](../dnscheck-cli/src/test/java/de/neitzel/dnscheck/cli/ReconcileCommandTest.java#L45) | — |
| CLI-03/A | Complete | The directory run reports both outcomes and still calls the engine for the valid entry. | [LocalZoneDirectoryTest.java](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectoryTest.java#L81) | — |

### Desktop

**Desktop workspace and settings** · [Rules](SPECIFICATION.md#desktop) · [Code and tests](#desktop-workspace-and-settings)

| Case | Status | Outcome | Evidence | Remaining check |
| --- | --- | --- | --- | --- |
| DESK-01/A | Complete | The desktop requests a chooser. | [StartupDirectoryTest.java](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/StartupDirectoryTest.java#L36) | — |
| DESK-02/A | Complete | Reading and writing report errors and preserve the original bytes. | [RecentDirectoriesTest.java](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecentDirectoriesTest.java#L105) | — |
| DESK-03/A | Complete | The layout and return position round-trip. | [FolderLayoutTest.java](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/FolderLayoutTest.java#L31) | — |
| DESK-04/A | Complete | The draft remains and the theme change does not trigger another transfer or save the definition. | [ZoneLiveViewTest.java](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/ZoneLiveViewTest.java#L426) | — |

### Grid

**Record grid and live refresh** · [Rules](SPECIFICATION.md#grid) · [Code and tests](#record-grid-and-live-refresh)

| Case | Status | Outcome | Evidence | Remaining check |
| --- | --- | --- | --- | --- |
| GRID-01/A | Complete | File entries appear first and a later merged view includes live information and SOA. | [ZoneLiveViewTest.java](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/ZoneLiveViewTest.java#L78) | — |
| GRID-02/A | Complete | Visible file entries remain and their live status is unknown. | [ZoneLiveViewTest.java](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/ZoneLiveViewTest.java#L108) | — |
| GRID-03/A | Complete | The first query and AXFR wait for explicit recovery. | [ZoneLiveViewTest.java](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/ZoneLiveViewTest.java#L267) | — |

### Editor

**Desktop record changes** · [Rules](SPECIFICATION.md#editor) · [Code and tests](#desktop-record-changes)

| Case | Status | Outcome | Evidence | Remaining check |
| --- | --- | --- | --- | --- |
| EDIT-01/A | Complete | The definition changes without an online update attempt. | [RecordMutationTest.java](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L80) | — |
| EDIT-02/A | Complete | File contents are unchanged and the operation uses the zone default TTL. | [RecordMutationTest.java](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L98) | — |
| EDIT-03/A | Complete | Saved file intent survives and the result distinguishes the online failure. | [RecordMutationTest.java](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L158) | — |
| EDIT-04/A | Complete | A stale attempt cannot issue a broad replacement. | [RecordMutationTest.java](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L174) | — |
| EDIT-05/A | Complete | Six JavaFX tests check the type list, defaults, changes, numeric values, SOA and rejected input without a DNS server. | [RecordDialogTest.java](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordDialogTest.java#L36) | — |

## Verification by rule

### Build and API contracts

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| API-01 | [ReconciliationResourceImpl](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/ReconciliationResourceImpl.java#L38) | **Covered** · [AuthApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AuthApiTest.java#L125), [ReconciliationApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/ReconciliationApiTest.java#L80) · The service tests check both the value and response schema. |
| API-02 | [AuthResourceImpl](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/AuthResourceImpl.java), [dnscheck-service/src/main/resources/openapi.yml](../dnscheck-service/src/main/resources/openapi.yml) | **Covered** · [AuthApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AuthApiTest.java#L139) · The test checks the session scheme name and both path entries. |
| API-03 | [Dockerfile](../Dockerfile) | **Complete** · [DockerReactorTest](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/build/DockerReactorTest.java) · [Image inspection](../scripts/inspect-image.sh) (3637878, Docker on Linux ARM64, Temurin 25) · Reactor and packaging passed. The non-root process could read both non-empty JARs and execute the entrypoint. |

The response checks exercise the local service. Frontend unit tests and generated-client compilation are separate checks. An isolated deployment still needs HTTP, database, reverse-proxy and browser verification.

### Login and recovery

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| ACCESS-01 | [AuthResourceImpl](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/AuthResourceImpl.java#L112), [SessionService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/SessionService.java#L83) | **Covered** · [AuthApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AuthApiTest.java#L104) · The API test expects logout success followed by 401. |
| ACCESS-02 | [OperatorMfaService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorMfaService.java#L125) | **Covered** · [CancelPendingMfaApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/CancelPendingMfaApiTest.java#L120), [CancelPendingMfaApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/CancelPendingMfaApiTest.java#L180) · The test reads the resulting status in both cases. |
| ACCESS-03 | [OperatorMfaService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorMfaService.java#L141) | **Covered** · [AccountMfaApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AccountMfaApiTest.java#L203), [AccountMfaApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AccountMfaApiTest.java#L230) · Separate requests use the same enrolled operator. |
| ACCESS-04 | [OperatorMfaService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorMfaService.java#L168) | **Covered** · [AdminMfaResetApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AdminMfaResetApiTest.java#L154), [AdminMfaResetApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AdminMfaResetApiTest.java#L190) · The test checks a fresh sign-in and the account status. |
| ACCESS-05 | [OperatorBootstrap](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorBootstrap.java#L57) | **Complete** · [OperatorBootstrapTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/OperatorBootstrapTest.java#L67) · [Production bootstrap](../scripts/check-bootstrap.sh) (3637878, Linux ARM64, Temurin 25, production profile, isolated H2, scheduling off) · Username alone and password alone each produced one incomplete-bootstrap warning, zero operators and no generated password. Both settings created just the fixture operator. |

These checks cover API transitions and one-time recovery. They exclude delivery and storage of recovery material, browser session-expiry navigation and multiple service instances.

### Operators, groups and rights

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| RIGHTS-01 | [OperatorRightsService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorRightsService.java#L95) | **Covered** · [SupplementalZoneGrantsApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/SupplementalZoneGrantsApiTest.java#L145) · The fixture compares two scoped entries. |
| RIGHTS-02 | [RightsSummaryService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/RightsSummaryService.java) | **Covered** · [ManagementApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/ManagementApiTest.java#L195), [ManagementApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/ManagementApiTest.java#L258) · The assertions examine inherited and direct grant sources. |
| RIGHTS-03 | [OperatorRightsService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorRightsService.java#L260) | **Covered** · [AdminApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AdminApiTest.java#L257), [AdminApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AdminApiTest.java#L322) · The test observes a denied request after membership removal. |
| RIGHTS-04 | [dnscheck-service/src/main/frontend/src/ownerFolderDisplay.ts](../dnscheck-service/src/main/frontend/src/ownerFolderDisplay.ts) | **Covered** · [dnscheck-service/src/main/frontend/src/ownerFolderDisplay.test.ts](../dnscheck-service/src/main/frontend/src/ownerFolderDisplay.test.ts#L5) · The frontend tests distinguish user, group and malformed inputs. |

The controls and service checks have different granularity. Confirm the effective API response when diagnosing an absent control.

### Service catalog and transfer

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| CATALOG-01 | [ZoneCatalog](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneCatalog.java#L114) | **Covered** · [ZoneCatalogIntrospectionTest](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/ZoneCatalogIntrospectionTest.java#L30) · Assertions inspect the valid owner and both errors. |
| CATALOG-02 | [ZoneCatalogService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneCatalogService.java#L109), [ZoneCatalogService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneCatalogService.java#L133) | **Covered** · [ZoneCatalogMutateApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneCatalogMutateApiTest.java#L123), [ZoneCatalogMutateApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneCatalogMutateApiTest.java#L156) · The API returns 403 for each request. |
| CATALOG-03 | [ZoneCatalogService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneCatalogService.java#L159), [ZoneDefinitionMutator](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneDefinitionMutator.java#L137) | **Covered** · [ZoneOwnershipTransferApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneOwnershipTransferApiTest.java#L112), [ZoneOwnershipTransferApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneOwnershipTransferApiTest.java#L178) · The tests inspect both paths and renewed access. |
| CATALOG-04 | [OperatorRightsService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorRightsService.java#L134) | **Covered** · [ZoneOwnershipTransferApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneOwnershipTransferApiTest.java#L159) · The test checks 403 and file existence. |

The transfer tests exercise service files and permissions. Include interrupted moves and key availability in deployment rehearsal.

### Key files and references

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| KEY-01 | [GroupKeyService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/keys/GroupKeyService.java) | **Covered** · [GroupKeysApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/keys/GroupKeysApiTest.java#L147) · The test checks list visibility and a 403 response. |
| KEY-02 | [KeysResourceImpl](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/KeysResourceImpl.java) | **Covered** · [ZoneKeyPickerApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/keys/ZoneKeyPickerApiTest.java#L103) · The test checks displayed labels and scoped paths. |
| KEY-03 | [ZoneKeyReferenceScanner](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/key/ZoneKeyReferenceScanner.java), [KeyUsageService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/keys/KeyUsageService.java) | **Covered** · [ZoneKeyPickerApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/keys/ZoneKeyPickerApiTest.java#L209) · The fixture uses one outstanding reference. |
| KEY-04 | [MissingKeyFileExceptionMapper](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/MissingKeyFileExceptionMapper.java) | **Covered** · [ZoneKeyPickerApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/keys/ZoneKeyPickerApiTest.java#L252) · The two API calls return 409 with the same scoped path. |

These checks validate HTTP and filesystem behavior. A successful upload alone does not establish that the server accepts transfers or updates.

### Drift, TTL and deletion markers

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| DRIFT-01 | [DriftDetector](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/drift/DriftDetector.java#L55) | **Covered** · [DriftDetectorTest](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/drift/DriftDetectorTest.java#L35) · The assertion checks action and size. |
| DRIFT-02 | [DriftDetector](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/drift/DriftDetector.java#L74) | **Covered** · [DriftDetectorTest](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/drift/DriftDetectorTest.java#L49) · Both the action and replacement TTL are checked. |
| DRIFT-03 | [TtlPolicy](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/model/TtlPolicy.java), [DriftDetector](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/drift/DriftDetector.java#L74) | **Covered** · [DriftDetectorTest](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/drift/DriftDetectorTest.java#L66) · The plan is empty. |
| DRIFT-04 | [GlobMatcher](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/util/GlobMatcher.java#L23) | **Covered** · [GlobMatcherTest](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/util/GlobMatcherTest.java#L29) · The test checks null and empty patterns. |
| DRIFT-05 | [DriftDetector](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/drift/DriftDetector.java#L55) | **Complete** · [DriftDetectorTest](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/drift/DriftDetectorTest.java#L35), [ZoneViewMergerTest](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zoneview/ZoneViewMergerTest.java#L33) · [leavesUnmarkedSiblingIntact](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/drift/DriftDetectorTest.java) (3637878, macOS ARM64, OpenJDK 25.0.5.1) · With just .11 live, the complete plan contained only ADD mail.example.com. A 192.0.2.10. With both addresses present the plan was empty. |

The planner and merger are separate. A test proving that a status is visible does not establish a safe update plan. Dynamic update acceptance depends on the authoritative server.

### Scheduled and manual reconciliation

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| RUN-01 | [DefaultReconciliationEngine](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/reconcile/DefaultReconciliationEngine.java#L198) | **Covered** · [DefaultReconciliationEngineTest](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/reconcile/DefaultReconciliationEngineTest.java#L40) · The engine test checks the scoped result and updater interactions. |
| RUN-02 | [ReconciliationResourceImpl](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/ReconciliationResourceImpl.java#L63) | **Covered** · [ReconciliationApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/ReconciliationApiTest.java#L137) · The test profile explicitly supplies true. |
| RUN-03 | [ReconciliationService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/reconcile/ReconciliationService.java#L102) | **Covered** · [PerZoneReconciliationApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/PerZoneReconciliationApiTest.java#L78), [PerZoneReconciliationApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/PerZoneReconciliationApiTest.java#L97) · The tests check the scoped name and mode as well as denial. |
| RUN-04 | [ReconciliationService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/reconcile/ReconciliationService.java#L140) | **Covered** · [ReconciliationApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/ReconciliationApiTest.java#L167), [ReconciliationApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/ReconciliationApiTest.java#L184) · Assertions check included and excluded entries. |
| RUN-05 | [ReconciliationService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/reconcile/ReconciliationService.java#L68) | **Complete** · [ScheduledDryRunTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/reconcile/ScheduledDryRunTest.java) (3637878, macOS ARM64, OpenJDK 25.0.5.1) · Three consecutive scheduler entries at a four-second period (±1.25 s) each reported drift in both test zones with no writes to the simulated DNS clients. |

A preview reaches the server for reads. The engine fixture uses an injected client. The service test profile disables scheduling, so actual recurrence and execution duration require a separate check.

### Record management in the service

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| RECORD-01 | [ZoneRecordService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneRecordService.java#L107) | **Covered** · [ZoneRecordApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneRecordApiTest.java#L212) · The service fixture compares file contents and verifies the updater call. |
| RECORD-02 | [ZoneRecordLifecycle](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneRecordLifecycle.java#L108) | **Covered** · [ZoneRecordLifecycleApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneRecordLifecycleApiTest.java#L233) · The fixture checks the returned status and definition. |
| RECORD-03 | [ZoneDeletionMarkerService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneDeletionMarkerService.java) | **Covered** · [DeletionMarkerApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/DeletionMarkerApiTest.java#L130) · The test compares the response and JSON fields. |
| RECORD-04 | [ZoneViewService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneViewService.java) | **Covered** · [ZoneViewApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneViewApiTest.java#L252) · The API test induces a transfer failure and inspects the response. |
| RECORD-05 | [ZoneRecordService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneRecordService.java#L127) | **Covered** · [ZoneRecordLifecycleApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneRecordLifecycleApiTest.java#L202) · The test checks the response status and persisted name. |
| RECORD-06 | [ZoneRecordService](../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneRecordService.java#L172) | **Covered** · [ZoneRecordLifecycleApiTest](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneRecordLifecycleApiTest.java#L284) · The fixture checks the resulting file and mocked record collection. |
| RECORD-07 | [RecordTypeSelect](../dnscheck-service/src/main/frontend/src/components/ZoneViewPanel.tsx#L31), [catalog](../dnscheck-core/src/main/resources/dns-record-types.json) and [request](../dnscheck-service/src/main/frontend/src/App.tsx#L194) | [Component test](../dnscheck-service/src/main/frontend/src/recordTypes.test.ts#L6) checks representative options and numeric selection. A separate Chromium check on `c558aad` compared all 93 options and inspected the submitted code, retained selection and fixed type in Edit using simulated responses. |

The API fixtures inspect the saved JSON, request results and mocked DNS operations. A real authoritative zone was outside this review.

### Local zone directory

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| LOCAL-01 | [LocalZoneDirectory](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectory.java#L96) | **Covered** · [LocalZoneDirectoryTest](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectoryTest.java#L54) · The test re-reads both the resulting values and the catalog count. |
| LOCAL-02 | [ZoneDefinitionStore](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneDefinitionStore.java#L78), [LocalZoneDirectory](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectory.java#L54) | **Covered** · [LocalZoneDirectoryTest](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectoryTest.java#L101) · Unknown fields at both record and zone level are covered. |
| LOCAL-03 | [LocalFileImport](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/LocalFileImport.java#L146) | **Covered** · [LocalFileImportTest](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/LocalFileImportTest.java#L48) · The test attempts installation without permission before accepting replacement. |
| LOCAL-04 | [LocalZoneDirectory](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectory.java#L180) | **Covered** · [LocalZoneDirectoryTest](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectoryTest.java#L122) · The test covers key and zone references. |

The local clients bypass the service account database, group membership and session checks. The filesystem and server permissions determine actual access.

### Unattended CLI use

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| CLI-01 | [ReconcileCommand](../dnscheck-cli/src/main/java/de/neitzel/dnscheck/cli/command/ReconcileCommand.java#L55) | **Covered** · [ReconcileCommandTest](../dnscheck-cli/src/test/java/de/neitzel/dnscheck/cli/ReconcileCommandTest.java#L21) · The test checks both failure modes. |
| CLI-02 | [ReconcileCommand](../dnscheck-cli/src/main/java/de/neitzel/dnscheck/cli/command/ReconcileCommand.java#L47) | **Covered** · [ReconcileCommandTest](../dnscheck-cli/src/test/java/de/neitzel/dnscheck/cli/ReconcileCommandTest.java#L45) · Both legacy switches are exercised. |
| CLI-03 | [LocalZoneDirectory](../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectory.java#L112) | **Covered** · [LocalZoneDirectoryTest](../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectoryTest.java#L81) · The test checks a failure, a success and a single engine call. |

The [CLI reference](cli.md#cron) includes a system crontab entry. The command tests exercise failure paths and argument parsing. They do not prove a successful live update.

### Desktop workspace and settings

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| DESK-01 | [DnsCheckFxApp](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/DnsCheckFxApp.java), [RecentDirectories](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/RecentDirectories.java) | **Covered** · [StartupDirectoryTest](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/StartupDirectoryTest.java#L36) · The startup test removes a previously usable path. |
| DESK-02 | [RecentDirectories](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/RecentDirectories.java) | **Covered** · [RecentDirectoriesTest](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecentDirectoriesTest.java#L105) · The test checks the unchanged malformed file. |
| DESK-03 | [FolderLayout](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/FolderLayout.java) | **Covered** · [FolderLayoutTest](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/FolderLayoutTest.java#L31) · The restored layout equals the saved data. |
| DESK-04 | [DnsThemes](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/DnsThemes.java) | **Covered** · [ZoneLiveViewTest](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/ZoneLiveViewTest.java#L426) · The test checks draft state, transfer count and disk content. |

The tests cover model and JavaFX behavior. Recheck desktop launchers, OS-level file dialogs, detached windows and localization on each target platform.

### Record grid and live refresh

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| GRID-01 | [ZoneEditor](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/model/ZoneEditor.java), [ZoneFiles](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L112) | **Covered** · [ZoneLiveViewTest](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/ZoneLiveViewTest.java#L78) · The fixture holds the live response before completing it. |
| GRID-02 | [ZoneController](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/view/ZoneController.java) | **Covered** · [ZoneLiveViewTest](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/ZoneLiveViewTest.java#L108) · The test checks the unavailable label and clean editor state. |
| GRID-03 | [ZoneRecordGrid](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/view/ZoneRecordGrid.java) | **Covered** · [ZoneLiveViewTest](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/ZoneLiveViewTest.java#L267) · The test compares initial and post-reset loading. |

The fixtures inject live results and errors. The test scope excludes actual server reachability and a multi-monitor window manager.

### Desktop record changes

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| EDIT-01 | [ZoneFiles](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) | **Covered** · [RecordMutationTest](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L80) · The test inspects the saved definition and online-attempt flag. |
| EDIT-02 | [ZoneFiles](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L220) | **Covered** · [RecordMutationTest](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L98) · The test checks captured changes and file bytes. |
| EDIT-03 | [ZoneFiles](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) | **Covered** · [RecordMutationTest](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L158) · The test reads back the definition and checks the partial result message. |
| EDIT-04 | [ZoneFiles](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) | **Covered** · [RecordMutationTest](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L174) · A conflict is injected for each destination. |
| EDIT-05 | [RecordDialog](../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/view/RecordDialog.java#L154) and [catalog](../dnscheck-core/src/main/resources/dns-record-types.json) | **Covered** · Dialog tests cover [defaults](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordDialogTest.java#L36), [type changes](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordDialogTest.java#L64), [validation](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordDialogTest.java#L95), [removal](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordDialogTest.java#L114), [SOA](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordDialogTest.java#L137), [numeric types](../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordDialogTest.java#L154). They inspect results without contacting DNS. |

The tests pair actual temporary files with controlled live responses. Treat an acknowledged update followed by a failed refresh separately from a confirmed read-back.
