# DNSCheck · User guide

[Operations and troubleshooting](OPERATIONS.md) · [Development](DEVELOPMENT.md) · [Specification](SPECIFICATION.md) · [Verification](VERIFICATION.md) · [Overview](README.md)

Follow the workflow or choose a specific task. Use the operations manual for recovery steps.

[Operator guide](#operator-guide)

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
<!-- doc: id=api.task kind=task audience=user -->
<!-- relates: API-01 API-02 API-03 -->

**Check the connection before automating a workflow**

1. Follow the [installation guide](OPERATIONS.md#install-dnscheck-from-a-checkout). Check `GET /api/v1/health` and fetch `GET /api/v1/openapi.json`. A health response does not test a transfer, database restore or update.

2. Open the published schema for the running build and the [integration map](service-map.md). Use operations from that contract and an authenticated session for protected paths. The resources for a specific zone include the owner folder before the zone name.

3. Check `GET /api/v1/status` after login. A newly started process can report `never_run`. Request a dry-run for one test entry and check its scoped name and mode. Log out when done.

## Login and recovery
<!-- doc: id=access.task kind=task audience=user -->
<!-- relates: ACCESS-01 ACCESS-02 ACCESS-03 ACCESS-04 ACCESS-05 -->

**Enroll a second factor and prepare for lost access**

1. Start with the [bootstrap settings](OPERATIONS.md#admin-bootstrap). When the operator table is empty, specifying only one credential leaves bootstrap incomplete. On first login change the generated password. Keep bootstrap log output private.

2. Under **Account**, start MFA enrollment, set up the authenticator and retain the displayed recovery codes separately. Confirm with a valid code. Pending enrollment can be cancelled if setup was interrupted.

3. Verify a fresh login. A recovery code is single-use. If the second factor and recovery codes are unavailable, ask an administrator for MFA reset after identity verification, then enroll again.

## Operators, groups and rights
<!-- doc: id=rights.task kind=task audience=user -->
<!-- relates: RIGHTS-01 RIGHTS-02 RIGHTS-03 RIGHTS-04 -->

**Explain why one operator can read a zone and another cannot**

1. Write down the exact owner and zone, for example `team.g/example.com`. Compare your effective rights with the operator and group details. A grant on `alice.u/example.com` names another catalog entry.

2. Check direct grants, group membership and ownership before adding a supplemental right. A zone writer can edit records, change the definition, delete it and reconcile that entry. A reader can inspect it.

3. Use a separate test account to verify access to one intended entry and denial on a same-named entry under a different owner. After removing membership, sign in again and repeat both checks.

## Service catalog and transfer
<!-- doc: id=catalog.task kind=task audience=user -->
<!-- relates: CATALOG-01 CATALOG-02 CATALOG-03 CATALOG-04 -->

**Move one definition between owners**

1. Use the catalog to check the source owner, zone, nameserver and exact key path. Compare the [scoped layout](migration-scoped-ownership.md) and check that the destination does not already contain this zone.

2. A personal owner or admin can transfer a personal definition. Only an admin can transfer a group definition. Check the chosen destination before confirming the transfer.

3. Inspect the new entry, grants, key reference and any clients using its former URL. Run a dry-run with the new owner. Confirm the old path is gone. Moving the definition leaves the key file in its existing namespace.

## Key files and references
<!-- doc: id=keys.task kind=task audience=user -->
<!-- relates: KEY-01 KEY-02 KEY-03 KEY-04 -->

**Replace a missing or obsolete key reference**

1. Inspect the scoped path in the missing-keys panel. Determine which readable definitions use it. Use **Account → Keys** for your own folder or **Admin → Groups → Keys** for group administration. Group members may select a shared key without downloading its contents.

2. Check the matching key on the authoritative server. Restore the intended file or upload a separately named replacement, then change references deliberately. Preserve the previous working configuration until verification succeeds.

3. Load the live zone and run a per-zone dry-run. Verify each other entry sharing that key. Remove an obsolete key only after checking that no remaining definition references it.

## Drift, TTL and deletion markers
<!-- doc: id=drift.task kind=task audience=user -->
<!-- relates: DRIFT-01 DRIFT-02 DRIFT-03 DRIFT-04 DRIFT-05 -->

**Predict a reconciliation plan before accepting it**

1. Compare the full owner name, type and rdata. Suppose the definition expects `www A 192.0.2.10` but the live zone contains only `www A 192.0.2.11`. The planner requests an **add** for `.10`. It has no reason to remove `.11` solely because that other value exists. A view can still label the record as drifted.

2. Compare TTLs for exact matches. In definition JSON, omit `ttl` or use null to ignore differences. Use `-1` to enforce the live SOA minimum and a non-negative number for a fixed number of seconds. Ignored TTL still needs a value for an addition, so the planner falls back to the SOA minimum.

3. Inspect each deletion marker separately. For `"delete": true` the field `rdataPattern` is the glob. `*` matches any sequence and `?` a single character. An absent or blank pattern matches **all** rdata for that name and type. Check for overlap with managed records before permitting any update.

## Scheduled and manual reconciliation
<!-- doc: id=runs.task kind=task audience=user -->
<!-- relates: RUN-01 RUN-02 RUN-03 RUN-04 RUN-05 -->

**Read outcomes and confirm the scope of a dry-run**

1. Check the effective deployment settings. The service interval is 15 minutes by default. The checked-in service properties set dry-run to false, while the example Compose file requests true. The global dashboard action explicitly requests dry-run.

2. For one authorized entry, open its zone view and choose a dry-run. Check the owner, zone, `dryRun` and the list of planned changes. Use `POST /api/v1/zones/{owner}/{zoneName}/reconcile?dryRun=true` in authenticated automation. Only an admin may request `POST /api/v1/reconcile?dryRun=true` for the full scope.

3. Distinguish unchanged success, drift detected during preview, updates sent and failure. Check all expected entries, including invalid catalog rows skipped by bulk loading. A later per-zone or scheduled run can replace the last status.

## Record management in the service
<!-- doc: id=records.task kind=task audience=user -->
<!-- relates: RECORD-01 RECORD-02 RECORD-03 RECORD-04 RECORD-05 RECORD-06 RECORD-07 -->

**Choose between promotion, demotion, deletion and a continuing rule**

1. Select the owner and zone. Refresh the zone view and compare **enforced**, **ad-hoc**, **missing**, **drifted** and **marked for deletion**. Verify the exact data when several records have the same name and type.

2. Promote a live record to keep its value in the definition. Demote a managed record to stop protecting it while retaining live data. A direct delete instead requests removal from DNS. A deletion marker retains a rule for future runs.

3. With write access, enter **Name** and choose **Type**. The first selection is **A**. For example, choose **AAAA** and enter `2001:db8::2` in **Rdata** for an IPv6 address. Choose whether to **Enforce in zone definition**. **Add record** requests a live change even when reconciliation defaults to dry-run.

4. Verify the refreshed row. The form keeps the selected type for the next addition. **Edit** changes data or TTL for the existing name and type. To add a second type at that name, use **Add record** again.

## Local zone directory
<!-- doc: id=local.task kind=task audience=user -->
<!-- relates: LOCAL-01 LOCAL-02 LOCAL-03 LOCAL-04 -->

**Prepare the shared CLI and desktop input**

1. Start with a separate directory. For `example.com` the JSON file must be `example.com.domain`. Set `keyFile` to a filename such as `example.key` in that same folder. See [the complete example](cli.md). Subdirectories are outside this catalog.

2. For a copy from service storage resolve name collisions before flattening owner folders. Change the extension and the key reference. Check for unknown JSON properties and verify that each key is readable. Separate folders are appropriate for duplicate zone names or incompatible credentials.

3. In the desktop, import a test definition and its key through the sidebars or drop the files. Inspect any validation error before replacing an existing entry. An imported definition can await its key.

## Unattended CLI use
<!-- doc: id=cli.task kind=task audience=user -->
<!-- relates: CLI-01 CLI-02 CLI-03 -->

**Check one local zone and interpret process status**

1. From the project root run `java -jar dnscheck-cli/target/dnscheck-cli-0.0.1-SNAPSHOT.jar reconcile example.com --directory ./checkdns --dry-run` with your prepared [local directory](#local-zone-directory). The target is a bare name. Omitting it checks the entire directory.

2. Inspect every printed zone outcome and indented change. Failed entries can coexist with successful ones. Capture stderr separately if your scheduler hides it.

3. Check both exit status and outcome text. Status 0 permits detected drift in a dry-run. Status 1 reports a failure. Status 2 indicates an argument error. Omitting `--dry-run` authorizes updates. Coordinate any live job with the service scheduler.

## Desktop workspace and settings
<!-- doc: id=desktop.task kind=task audience=user -->
<!-- relates: DESK-01 DESK-02 DESK-03 DESK-04 -->

**Restore a working session without losing pending edits**

1. Open a [local directory](#local-zone-directory) with **File → Open…**. The Zones sidebar identifies invalid entries and the Keys sidebar shows key filenames. Open two valid zones in tabs, split the view and keep one editor visible. Opening visible tabs can start a live transfer.

2. Use **File → Reload** to refresh clean tabs. If a modified file conflicts with a pending edit, compare both versions before choosing **Reload from disk**. When leaving a changed tab, save, discard or cancel the transition.

3. On the next start check the restored folder, its tabs, language and theme. Switching themes should preserve your drafts. The most recent folder may be unavailable on another machine.

## Record grid and live refresh
<!-- doc: id=grid.task kind=task audience=user -->
<!-- relates: GRID-01 GRID-02 GRID-03 -->

**Distinguish a hidden row from missing DNS data**

1. Expand the Type group and check page count and active filters. Groups are page-local. A saved filter can hide every record in another zone. Use **Clear filters** before concluding a name is missing.

2. The grid refresh runs the local query. **Refresh live DNS** requests AXFR. A failed transfer leaves file entries visible with an unavailable live state. SOA is displayed read-only.

3. Open **Grid setup → Reload saved setup** to use a newer arrangement saved by a different tab. **Reset expansion** only resets disclosure choices. **Reset setup** restores defaults. These are separate from reloading a zone file.

## Desktop record changes
<!-- doc: id=editor.task kind=task audience=user -->
<!-- relates: EDIT-01 EDIT-02 EDIT-03 EDIT-04 EDIT-05 -->

**Choose file storage and immediate online action separately**

1. Save pending zone settings. Choose **New record…** to start with **A**. For an existing row, open **Record details…**, check the file and live values, then choose **Edit**. SOA is read-only.

2. Choose **Type** from the dropdown. To add an IPv6 address alongside an existing IPv4 address, create a new **AAAA** record with the same owner and a value such as `2001:db8::2`. Editing the A row instead requests a replacement. For a **Removal entry**, check the name, type and pattern together.

3. Choose **Store entry in domain file (enforce)** to retain intent. Choose **Apply change to live DNS now** only for an immediate update. With both checked, the file is written first. With only online selected, a new value remains ad-hoc. Clearing file storage on an existing managed value can demote it.

4. Choose **Apply** and check the result for both destinations. **Save and dry-run** can still save the file. **Save and reconcile** considers the whole zone, whereas the record dialog operates on the chosen record. Review any [removal pattern](#drift-ttl-and-deletion-markers) before applying it.

## Operator guide

This guide describes day-to-day use of the DNSCheck web UI. Terms match [CONTEXT.md](../CONTEXT.md).

- [Login and logout](#login-and-logout)
- [Reconciliation dashboard](#reconciliation-dashboard)
- [Zone catalog](#zone-catalog)
- [Personal and group keys](#personal-and-group-keys)
- [Zone view](#zone-view)
- [Record actions](#record-actions)
- [Per-zone reconcile](#per-zone-reconcile)
- [Admin panel](#admin-panel)
- [Operators](#operators)
- [Groups](#groups)
- [Global grants](#global-grants)
- [Zone grants (supplemental)](#zone-grants-supplemental)
- [Rights summary](#rights-summary)
- [API access](#api-access)

### Login and logout

1. Open the service URL (default `http://localhost:8080`).
2. Enter your operator username and password.
3. Supply the additional code when multi-factor authentication is active. Click **Login**. See [enrollment and recovery](#login-and-recovery).

On first deployment, use the `admin` account. The initial password is printed in service logs when auto-bootstrap runs.

Click **Logout** to end your session.

### Reconciliation dashboard

After login, the dashboard shows the latest **reconciliation run** status:

- Overall run state (`never_run`, in progress, completed)
- Per-zone **zone outcomes** you are allowed to read (`success`, `reconciled`, `failed`, `drift detected` in dry-run)
- **Missing keys** panel — scoped key paths referenced by readable catalog entries that are not present on disk (admins see all entries)

Operators without global admin see only zones where they hold `read` or `write` zone rights (derived from ownership/membership or supplemental grants).

The global **Dry-run reconcile** button requests a full preview. The API requires an administrator for global runs. A manual run for one zone can replace the dashboard status. Compare the returned entries with the catalog.

### Zone catalog

The catalog lists zone definitions discovered under scoped **owner folders** in the zone catalog directory (`{username}.u` / `{groupname}.g`). Each row shows owner folder, zone name, and validation state.

| Action | Required right |
|--------|----------------|
| View catalog | Any authenticated operator (entries filtered by effective rights) |
| Create zone | `zone-create` global right; target owner must be your `{username}.u` or a member `{groupname}.g` |
| Edit zone (nameserver, key file) | `write` on this entry |
| Delete zone definition | `write` on this entry |
| Transfer ownership | Personal zone: owner or admin; group zone: admin only |

The table describes API enforcement. The React catalog uses a shared management flag to show create, edit and delete controls. A supplemental writer may have API permission without seeing the catalog controls.

To create a zone, choose the owner folder, zone name, nameserver, and a TSIG key (picker or upload). The zone JSON is stored as `{owner}/{zoneName}.json` with a scoped `keyFile` path (for example `admin.u/example.com.key`).

Filename rules (also in [Configure](OPERATIONS.md#configure)):

- Owner folders: `{username}.u` or `{groupname}.g`
- Zone names / JSON stems: `[a-zA-Z0-9.-]+`; JSON `zone` must match the filename stem
- Key basenames: `[a-zA-Z0-9._-]+` ending in `.key`
- Flat files and non-owner folders at the catalog or keys root are ignored

### Personal and group keys

- **Account → Keys** — CRUD on your `{username}.u/` key folder (upload, edit BIND text, replace, download, delete).
- **Admin → Groups → Keys** — admins manage `{groupname}.g/` keys; group members can list keys but cannot download them.
- Deleting a key fails if any zone catalog entry still references that scoped path; the error includes how many entries reference it.

### Zone view

Select a zone from the catalog to open the **zone view** — a merged picture of live DNS and managed records. If the referenced key file is missing, the view returns an error until you restore the key or update the zone's `keyFile`.

The records table shows **Name**, **Type**, **Status**, **Rdata**, and **TTL**. Expected values for drifted or missing records appear as a Status chip tooltip and again in the Edit dialog. Use horizontal scroll if rdata is unusually long.

Each record shows a **record status**:

| Status | Meaning |
|--------|---------|
| **enforced** | In the zone definition and matches live DNS |
| **ad-hoc** | Live only; not reconciled |
| **drifted** | In the zone definition but live DNS differs |
| **missing** | In the zone definition but absent from live DNS |
| **marked for deletion** | Deletion marker matches this live record |

#### Record actions

With **write** on the catalog entry, the Add record form is shown and each row has an overflow menu (⋮) for mutations. Operators with **read** only see the table and Refresh.

Choose **Type** before filling in **Rdata**. The first selection is **A**. The form keeps the last type after a successful add. Check it before adding another record. A registered name can appear as a numeric code in the table, for example **RESINFO** as **TYPE261**. See the [record procedure](#record-management-in-the-service).

| Action | Effect |
|--------|--------|
| **Add record** | Add a record to live DNS; optionally enforce (add to zone definition) |
| **Edit** | Keep the name and type fixed and change rdata or TTL. For enforced/drifted records, updates the zone definition and live DNS. For ad-hoc records, updates live DNS only. |
| **Promote** | Add an ad-hoc live record to the zone definition (enforcement) |
| **Demote** | Remove from zone definition; record stays in live DNS as ad-hoc |
| **Delete record** | Remove from live DNS via `nsupdate`; removed from zone definition if present |
| **Deletion marker** | Add a managed deletion rule (name, type, optional rdata glob) |

Write access is required for all mutating actions. Treat direct edits as live operations even when the scheduled reconciliation defaults to dry-run. See [recovery after a failed edit](OPERATIONS.md#record-management-in-the-service).

#### Per-zone reconcile

Operators with `write` on a catalog entry can trigger reconciliation for that entry:

- **Dry run** — report drift without applying changes
- **Live** — apply `nsupdate` for that entry

When the dry-run toggle is omitted on API calls, the service uses the deployment default (`dnscheck.dry-run`). A missing key file fails the request with a hard error.

### Admin panel

Visible only to operators with the **`admin`** global right (group detail keys list is also available to members of that group).

#### Operators

- List, create, enable/disable operators
- Disabled operators cannot log in

#### Groups

- Create groups and add/remove members
- Grants assigned to a group apply to all members
- Group keys section for shared TSIG files under `{groupname}.g/`

#### Global grants

| Kind | Effect |
|------|--------|
| `admin` | Full administration and all zones |
| `zone-create` | Create definitions in the operator’s own or member-group folders |

#### Zone grants (supplemental)

Supplemental grants are keyed by **owner folder and zone name** (not DNS zone name alone).

| Kind | Effect |
|------|--------|
| `read` | View zone view and reconciliation outcomes for that catalog entry |
| `write` | Edit or delete this definition, manage records, per-zone reconcile |

Grants can target an operator or a group. Derived rights from ownership and membership do not require a grant row.

### Rights summary

```
Global admin           → everything (except other operators' personal keys)
Global zone-create     → create zones in allowed owner folders
Personal/group ownership → read+write on that owner folder's zones
Supplemental zone read/write → extra access to a specific (owner, zone)
```

An operator can hold multiple grants. Zone rights are per catalog entry `(ownerFolder, zoneName)`.

### API access

The [integration map](service-map.md) links individual operations to the contract and lists their effects. Automation can use the REST API with the same session cookie established by `POST /api/v1/auth/login`. The OpenAPI description is at `/api/v1/openapi.json`. Zone paths use `/api/v1/zones/{owner}/{zoneName}/…`.

For command-line reconciliation without the service, see [CLI](cli.md). For upgrading from a flat on-disk layout, see [Migration](migration-scoped-ownership.md).
