# DNSCheck · Specification

[User guide](USER_GUIDE.md) · [Operations and troubleshooting](OPERATIONS.md) · [Development](DEVELOPMENT.md) · [Verification](VERIFICATION.md) · [Overview](README.md)

Rule IDs connect the expected behavior with the corresponding checks.

## Contents

[Architecture decisions](#architecture-decisions) · [Requirements](#functional-specification)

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

## Architecture decisions

| Decision | Reason | Consequence |
| --- | --- | --- |
| [Shared core and four Maven modules](adr/0001-three-module-maven-structure.md) | The same DNS logic serves three clients. | The service enforces operator rights. CLI and desktop use local file and key authority. |
| [JSON definitions and database accounts](adr/0002-json-zones-database-auth-split.md) | Administrators can maintain zone intent separately from identity. | Recovery needs the catalog and authentication state. |
| [Optional enforcement](adr/0003-enforcement-model.md) | A live zone can contain independently managed values. | Demoting a record stops enforcement without requiring live deletion. |
| [OpenAPI contract](adr/0004-openapi-first-api.md) | Consumers need a shared API definition. | Contract changes affect generated interfaces and client compatibility. |
| [Login MFA](adr/0005-operator-login-mfa.md) | Enrollment and recovery fit the existing session model. | A second factor applies at sign-in. Existing sessions retain their own expiry. |

## Functional specification

### Api

**Build and API contracts**

Service clients need a predictable API and operators need to identify a working deployment before using it. The published contract and the packaged application must agree.

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| API-01 | Request health without a session. | The endpoint returns success and the UP status. |
| API-02 | Read the service contract. | The status path uses session security and the login operation is public. |
| API-03 | Build a container from the four-module checkout. | The Maven model can discover the desktop module while the runtime image includes service and CLI. |

### Access

**Login and recovery**

Operators authenticate to the service before using protected resources. Enrollment, loss of a second factor and recovery must have explicit effects on access.

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| ACCESS-01 | Submit valid credentials, log out, then reuse the session. | The prior session no longer grants access to protected resources. |
| ACCESS-02 | Cancel a pending enrollment or try to cancel an active enrollment. | Pending setup is cleared. Active enrollment rejects the cancellation. |
| ACCESS-03 | Sign in with a recovery code and use it a second time. | The code works once. A second attempt is rejected. |
| ACCESS-04 | An administrator resets the operator’s active enrollment. | Password sign-in works again and enrollment status is disabled. |
| ACCESS-05 | Exactly one production bootstrap credential is provided. | The credentials resolver returns no pair. The startup path warns and skips creation. |

### Rights

**Operators, groups and rights**

A service operator can act only within the granted scope. Ownership, group membership and additional rights determine which zones and operations are available.

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| RIGHTS-01 | A collaborator holds supplemental read on one owner’s zone. | The same DNS name under a different owner remains inaccessible without another grant. |
| RIGHTS-02 | A member receives a group grant. | The effective rights summary identifies inherited access. |
| RIGHTS-03 | An operator is re-enabled after losing membership of the owning group. | Access derived only from that membership is lost. |
| RIGHTS-04 | The user interface receives a personal or group owner label. | The visible identifier and tooltip retain the correct owner kind. |

### Catalog

**Service catalog and transfer**

A catalog entry identifies the zone and its transfer settings. The service must distinguish an unreadable or inaccessible zone from a successful empty comparison.

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| CATALOG-01 | A scoped catalog contains valid JSON, broken JSON and a filename mismatch. | The listing identifies invalid entries and retains the valid one. |
| CATALOG-02 | A reader tries to change the nameserver or delete a zone definition. | Both requests are denied. |
| CATALOG-03 | A personal owner transfers the definition to a group. | The file moves and supplemental grants follow the entry. |
| CATALOG-04 | An ordinary group member attempts to transfer a group definition. | The transfer is denied and the source file remains. |

### Keys

**Key files and references**

An update uses the key assigned to the zone. Operators need to recognize a missing or unusable reference without exposing unrelated key material.

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| KEY-01 | A group member lists keys and attempts a download. | The list includes the shared key and the download is forbidden. |
| KEY-02 | An operator requests selectable keys. | Personal and member-group references are offered without download URLs. |
| KEY-03 | A key still has a catalog reference when removal is requested. | Deletion is refused and the response identifies the reference count. |
| KEY-04 | The key referenced by a zone is absent. | Both the live zone view and the scoped reconciliation report the missing path. |

### Drift

**Drift, TTL and deletion markers**

A reconciliation plan compares expected and live records. TTL policy controls corrections and deletion markers identify which live values may be removed.

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| DRIFT-01 | Expected rdata is missing from an empty live set. | The detector requests one ADD. |
| DRIFT-02 | An exact A record has TTL 3600 and the definition enforces 300. | The detector plans UPDATE with TTL 300. |
| DRIFT-03 | An exact live record has a different TTL under the ignore policy. | No TTL correction is planned. |
| DRIFT-04 | A marker omits its glob or supplies an empty one. | The matcher accepts any rdata value. |
| DRIFT-05 | Only a different value exists for the same owner and type, without a marker. | The planner adds the missing value without deleting its sibling. |

### Runs

**Scheduled and manual reconciliation**

A run gathers results per zone. The operator must be able to distinguish a dry run from an applied update and inspect individual failures.

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| RUN-01 | Drift is present and the engine is invoked in dry-run mode. | The result identifies drift and the updater is not called. |
| RUN-02 | A service request omits the dry-run parameter. | The configured default is used. |
| RUN-03 | A writer requests a scoped preview and a reader requests the same action. | The writer receives one scoped result. The reader receives 403. |
| RUN-04 | A regular operator views the latest status. | Only authorized zone outcomes are visible. |
| RUN-05 | A service starts with scheduled reconciliation enabled. | The scheduler invokes reconciliation using the configured interval and mode. |

### Records

**Record management in the service**

The service lets operators manage both enforced and ad-hoc records. Changing future enforcement and changing the live zone are distinct intentions.

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| RECORD-01 | Create an ad-hoc record in a zone with an existing definition. | The updater receives a request. The JSON is unchanged. |
| RECORD-02 | Demote a managed live record. | The definition drops the record and the merged result shows an ad-hoc value. |
| RECORD-03 | Store a deletion marker matching a live value. | The JSON retains the glob and the view marks the match for deletion. |
| RECORD-04 | The live transfer fails while requesting the zone view. | The request reports a gateway failure instead of an empty successful result. |
| RECORD-05 | A writer promotes a live ad-hoc record. | The definition stores the value and the response shows enforcement. |
| RECORD-06 | A writer deletes a managed live record. | The selected value disappears from the definition and the simulated live data. |
| RECORD-07 | A writer opens the web Add record form, submits a selection successfully and opens Edit on an existing row. | The dropdown starts at A and offers the shared zone types. Add sends the mapped value and retains the selection. Edit keeps the original row’s name and type fixed. |

### Local

**Local zone directory**

Local tools share a directory of definitions. A successful load establishes the active catalog and the base for subsequent file operations.

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| LOCAL-01 | Local definitions share a key and include TTL policies and a deletion marker. | Writing and reopening preserves the policies, normalized names and marker pattern. |
| LOCAL-02 | A local definition contains an unknown property, or the referenced key is missing. | The local catalog exposes a validation error. |
| LOCAL-03 | A replacement definition is dropped onto an existing one. | Installation requires explicit permission to replace it. |
| LOCAL-04 | A definition points outside its selected directory through an escaping path or symbolic link. | The directory rejects the external target. |

### Cli

**Unattended CLI use**

Administrators can run a comparison without an interactive service session. Automation needs predictable inputs and an observable result for the run.

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| CLI-01 | The directory is empty or the requested bare zone is absent. | The CLI returns 1. |
| CLI-02 | An obsolete directory option is supplied. | Argument parsing returns 2. |
| CLI-03 | One local definition is invalid and another is usable. | The directory run reports both outcomes and still calls the engine for the valid entry. |

### Desktop

**Desktop workspace and settings**

Desktop operators work in a selected catalog. Open tabs and configuration must stay consistent with the directory that actually loaded.

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| DESK-01 | The previous directory no longer exists on startup. | The desktop requests a chooser. |
| DESK-02 | The preferences file contains malformed JSON. | Reading and writing report errors and preserve the original bytes. |
| DESK-03 | A split view and floating tab are saved and read from the same directory. | The layout and return position round-trip. |
| DESK-04 | The theme changes while a record dialog contains edits. | The draft remains and the theme change does not trigger another transfer or save the definition. |

### Grid

**Record grid and live refresh**

The grid brings configured and live records together. A refresh must reflect the selected zone and preserve the distinction between absent data and failed retrieval.

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| GRID-01 | A zone opens before the transfer completes. | File entries appear first and a later merged view includes live information and SOA. |
| GRID-02 | The background transfer fails. | Visible file entries remain and their live status is unknown. |
| GRID-03 | Saved grid settings are unreadable on initial load. | The first query and AXFR wait for explicit recovery. |

### Editor

**Desktop record changes**

Before a change, desktop operators choose whether the definition or live data is affected. Validation and feedback must correspond to the chosen destination.

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| EDIT-01 | A file-only change is submitted. | The definition changes without an online update attempt. |
| EDIT-02 | A new record is applied online only. | File contents are unchanged and the operation uses the zone default TTL. |
| EDIT-03 | Both destinations are requested and the online operation fails. | Saved file intent survives and the result distinguishes the online failure. |
| EDIT-04 | The stored definition or intended live record changed after the editor loaded it. | A stale attempt cannot issue a broad replacement. |
| EDIT-05 | Open the desktop record dialog and apply a record or removal entry. | Type is selection-only and sorted by name. New records start at A. Details show the current type. Edit enables selection except for SOA. Apply uses the selected type, preserves numeric codes and keeps the dialog open for invalid record data. |
