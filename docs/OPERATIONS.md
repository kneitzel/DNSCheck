# DNSCheck · Operations and troubleshooting

[User guide](USER_GUIDE.md) · [Development](DEVELOPMENT.md) · [Specification](SPECIFICATION.md) · [Verification](VERIFICATION.md) · [Overview](README.md)

Choose the affected workflow. Check what was persisted before retrying a write.

[Install DNSCheck from a checkout](#install-dnscheck-from-a-checkout) · [Configure](#configure)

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
<!-- doc: id=api.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: API-01 API-02 API-03 -->

On unexpected response fields compare the running document, checkout and generated client. Rebuild both ends from the same revision. A 401 calls for a fresh login. A 403 after authentication needs a [rights check](USER_GUIDE.md#operators-groups-and-rights). A 404 may indicate a former owner after transfer. Do not retry mutations until you have checked the resulting state.

## Login and recovery
<!-- doc: id=access.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: ACCESS-01 ACCESS-02 ACCESS-03 ACCESS-04 ACCESS-05 -->

If the shell shows stale account data after a restart, reload it and authenticate again. Confirm the login identity before resubmitting any form. Repeated setup failure after an upgrade warrants a [schema check](#database). Cancelling pending enrollment invalidates the pending setup. It cannot remove active MFA.

## Operators, groups and rights
<!-- doc: id=rights.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: RIGHTS-01 RIGHTS-02 RIGHTS-03 RIGHTS-04 -->

If permissions seem inconsistent, compare **Account** rights against an admin’s operator details. Check the owner suffix, group names and target of every supplemental grant. Removing one source of access can leave another. CLI and desktop use the operating system’s file access and local credentials independently of these rights.

## Service catalog and transfer
<!-- doc: id=catalog.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: CATALOG-01 CATALOG-02 CATALOG-03 CATALOG-04 -->

Stop concurrent edits during a transfer. If it fails, compare both directories and the grant list before retrying. Do not assume filesystem writes and database changes can be rolled back together. Resolve a conflict at the destination explicitly. For a bulk migration follow the [backup and migration sequence](migration-scoped-ownership.md#before-you-start).

## Key files and references
<!-- doc: id=keys.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: KEY-01 KEY-02 KEY-03 KEY-04 -->

A missing key can produce a 409 with its scoped path. Compare the actual value stored in the definition with the filesystem. Check the owner suffix and spelling before editing the definition. An empty dashboard for one operator does not clear inaccessible zones. Keep credentials and key downloads out of reports.

## Drift, TTL and deletion markers
<!-- doc: id=drift.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: DRIFT-01 DRIFT-02 DRIFT-03 DRIFT-04 DRIFT-05 -->

Review both the intended data and a current transfer before authorizing a correction. For a surprise deletion, pause writers, compare pattern spelling with [the JSON format](#configure) and rerun an explicit dry-run. A plan for a zone with several live values can require a narrower pattern. Recheck authoritative data after any live operation.

## Scheduled and manual reconciliation
<!-- doc: id=runs.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: RUN-01 RUN-02 RUN-03 RUN-04 RUN-05 -->

After a timeout, obtain a new transfer before retrying. A request may have reached the server even when its response was lost. Check name resolution, key path, transfer authorization and update permission separately. Avoid overlapping scheduled and CLI writes. Restoring a definition changes the next plan and does not restore DNS automatically.

## Record management in the service
<!-- doc: id=records.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: RECORD-01 RECORD-02 RECORD-03 RECORD-04 RECORD-05 RECORD-06 RECORD-07 -->

If the table shows **TYPE261** after you chose **RESINFO**, the two labels identify the same type. Check the owner and data before retrying. When a type has no dedicated data parser, use generic data in the form `\# <byte count> <hex data>`. A listed type may still be rejected by the authoritative server.

On an error, inspect the stored definition and reload the authoritative values before repeating the action. File modification, DNS update and view refresh are distinct steps. A failed refresh alone cannot show whether either write occurred. In a dry-run check for newly pending changes before re-enabling automatic writes.

## Local zone directory
<!-- doc: id=local.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: LOCAL-01 LOCAL-02 LOCAL-03 LOCAL-04 -->

Compare the exact directory, filename stem and JSON zone before diagnosing network access. Missing or malformed keys can fail locally. Avoid copying definitions over an open editor. Preserve the previous working directory until its replacement has passed validation and an authorized dry-run.

## Unattended CLI use
<!-- doc: id=cli.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: CLI-01 CLI-02 CLI-03 -->

If an old cron job fails with status 2, replace `--zones-dir` and `--keys-dir` with a prepared local directory and remove any owner prefix. If status 1 appears, check all entries. Repair or isolate malformed input and rerun a targeted preview. A retry of the full job could affect successful entries too.

## Desktop workspace and settings
<!-- doc: id=desktop.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: DESK-01 DESK-02 DESK-03 DESK-04 -->

When a folder disappears, choose its replacement explicitly. For malformed history preserve the file before repair and inspect [the platform paths](../dnscheck-fx/README.md#run-during-development). Reconciliation cannot recover unsaved editor work. Keep layout errors separate from domain-file conflicts and failed live loads.

## Record grid and live refresh
<!-- doc: id=grid.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: GRID-01 GRID-02 GRID-03 -->

If restoration of the saved grid fails, use Retry after correcting the [settings location](../dnscheck-fx/README.md#saved-grid-setups), or reset explicitly. Initial grid loading and AXFR can both be held until resolution. On quit, a failed settings write can be retried. Discarding pending grid settings does not replace the separate decision about unsaved zone edits.

## Desktop record changes
<!-- doc: id=editor.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: EDIT-01 EDIT-02 EDIT-03 EDIT-04 EDIT-05 -->

If **Apply** leaves the dialog open, read the validation message. After changing **Type**, replace any data still formatted for the previous type. **Cancel** discards the draft. For a removal entry, an empty pattern matches all values of the specified name and type.

For a type without a dedicated parser, use generic record data in the form `\# <byte count> <hex data>`. A type such as RESINFO may appear as TYPE261 in the saved file. The editor displays its registered name when reopened. A private code such as TYPE65280 stays visible on its original record.

If a definition changed on disk, compare the new version before explicitly reloading. On a partial result preserve the message and inspect the saved JSON. When the live state is uncertain, refresh it before another attempt. Repeating the operation blindly could change a record already updated by the first request.

## Install DNSCheck from a checkout

This development line has no published release. Use the checked-out source and
the versions in its POMs. Keep an initial deployment isolated, with a test zone
that you administer. Start with **dry-run explicitly enabled**. A dry-run still
contacts the authoritative server. It affects reconciliation only. Direct
record edits have their own write path.

- [Choose a deployment](#choose-a-deployment)
- [Build the service and CLI](#build-the-service-and-cli)
- [Install the service](#install-the-service)
- [Docker install](#docker-install)
- [Rehearse recovery](#rehearse-recovery)

### Choose a deployment

| Task | Approach | Storage |
| --- | --- | --- |
| Service with web UI | Docker Compose or a Quarkus application directory | Scoped definitions, scoped keys, operator database |
| Command-line run | Shaded JAR on Java 25 | One local directory containing `.domain` files and keys |
| Desktop | [Build the app image](../dnscheck-fx/README.md#build-the-desktop-app) on the target OS | Same local format as the CLI |

The service and CLI use the [core library](../dnscheck-core/pom.xml).
Build with a full JDK 25 and Maven. The checked-in [Linux workflow](../.github/workflows/build.yml)
uses Node 26.13.0 and npm for the frontend. The service build includes
frontend assets. A test run with Quinoa disabled does not validate those assets.

### Build the service and CLI

Run from the checkout root. The following commands include the core dependency
and leave out the JavaFX desktop.

```sh
(cd dnscheck-service/src/main/frontend && npm ci && npm run generate-api && npm test)
mvn -pl dnscheck-service,dnscheck-cli -am clean package
java -jar dnscheck-cli/target/dnscheck-cli-0.0.1-SNAPSHOT.jar reconcile --help
```

The CLI currently declares `0.0.1-SNAPSHOT` in its [module POM](../dnscheck-cli/pom.xml).
The parent, core, service and desktop declare `0.1.0-SNAPSHOT`. Recheck the
actual filenames on another checkout. Expect the help to include a bare zone
name, `--directory` and `--dry-run`. Invoke the JAR with `java -jar`. The
short command `dnscheck` in the [CLI guide](cli.md) assumes a local launcher.

### Install the service

1. Preserve the **entire** `dnscheck-service/target/quarkus-app/` directory.
   The launcher uses sibling dependencies. For the [systemd example](examples/dnscheck.service),
   copy its contents into a new `/opt/dnscheck/service/`. Check that
   `/opt/dnscheck/service/quarkus-run.jar` and `/opt/dnscheck/service/lib/` exist.
   The example assumes `/usr/bin/java` selects Java 25 and a dedicated
   `dnscheck` user and group already exist.
2. Prepare `/var/lib/dnscheck/zones/admin.u/` and `/var/lib/dnscheck/keys/admin.u/`.
   Use [the definition example](examples/zones/admin.u/example.com.json)
   with a test zone, matching filename, reachable authoritative server and your
   own test key. The committed sample key is public. Confirm the service user
   can read both trees and write where administration is intended. Follow the
   [migration guide](migration-scoped-ownership.md) for existing flat files.
3. Configure the database **at build time and runtime** for the selected driver.
   For PostgreSQL use `-Dquarkus.datasource.db-kind=postgresql` when packaging
   the service with Maven. Supply an existing database, matching username
   and actual password. Store the environment file at `/etc/dnscheck/dnscheck.env`
   with access restricted to the service deployment. Replace the placeholder.

```text
QUARKUS_PROFILE=prod
QUARKUS_DATASOURCE_DB_KIND=postgresql
QUARKUS_DATASOURCE_JDBC_URL=jdbc:postgresql://localhost:5432/dnscheck
QUARKUS_DATASOURCE_USERNAME=dnscheck
QUARKUS_DATASOURCE_PASSWORD=REPLACE_BEFORE_START
QUARKUS_HIBERNATE_ORM_SCHEMA_MANAGEMENT_STRATEGY=update
DNSCHECK_ZONES_DIR=/var/lib/dnscheck/zones
DNSCHECK_KEYS_DIR=/var/lib/dnscheck/keys
DNSCHECK_DRY_RUN=true
```

4. Check [bootstrap settings](#admin-bootstrap) before starting.
   Install the example only after adapting it to your system.

```sh
sudo cp docs/examples/dnscheck.service /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl start dnscheck
sudo systemctl status dnscheck
```

5. Inspect the local service log privately. When automatic bootstrap ran,
   change the generated password on first login. Verify `GET /api/v1/health`,
   the actual database connection, visible owners, catalog validation and
   missing keys. Check a single authorized zone with an explicit dry-run.
   Confirm the resulting mode and outcome before enabling automatic service
   startup. A healthy HTTP endpoint alone says nothing about AXFR.

### Docker install

Use the repository's [Compose setup](../README.md#quick-start-docker).
The [Dockerfile](../Dockerfile) packages the CLI and service, and runs as an
unprivileged user. Ensure the container can access bind mounts. Compose
includes example database credentials, publishes port 8080, mounts both service
trees and requests PostgreSQL. Check the effective database kind in the startup
log. The Docker build currently leaves the datasource kind at its build default,
while Compose supplies a runtime override. Resolve any build-time mismatch
before using persistent data. Keep test credentials and ports isolated.

For a **local-format** CLI run with no write request, mount the directory explicitly.

```sh
docker compose run --rm -v "$PWD/checkdns:/data/local" dnscheck cli reconcile --directory /data/local --dry-run
```

### Rehearse recovery

Stop writes and scheduled runs. Take a consistent backup of both service
trees, the database, and deployment settings. Restore into an isolated location
and keep updates disabled during verification. Compare the owner and grant
inventory, definition count, scoped key references and dry-run outcomes against
the known state. A restored definition may describe an older desired state.
Review the differences before authorizing [live reconciliation](#go-live).

## Configure

This guide configures the service and its scoped storage. CLI and FX use the
[local directory format](cli.md) with `DNSCHECK_DIRECTORY` instead.

DNSCheck configuration uses Quarkus `application.properties`, environment variables, and an optional env file for systemd.

- [Paths](#paths)
- [Scoped owner folders](#scoped-owner-folders)
- [Reconciliation](#reconciliation)
- [Go live](#go-live)
- [Database](#database)
- [PostgreSQL (recommended for production)](#postgresql-recommended-for-production)
- [Other databases](#other-databases)
- [HTTP](#http)
- [Admin bootstrap](#admin-bootstrap)
- [BIND prerequisites](#bind-prerequisites)
- [Zone definition format](#zone-definition-format)
- [Key file format](#key-file-format)

### Paths

| Property | Environment variable | Default | Description |
|----------|---------------------|---------|-------------|
| `dnscheck.zones.dir` | `DNSCHECK_ZONES_DIR` | `./zones` | Zone definition JSON catalog |
| `dnscheck.keys.dir` | `DNSCHECK_KEYS_DIR` | `./keys` | BIND-format TSIG key files |

#### Scoped owner folders

Both directories use the same layout. Zone definitions and key files live under **owner folders** (`{username}.u` / `{groupname}.g`), not at the directory root. Flat root files and invalid folder names are ignored.

| Rule | Detail |
|------|--------|
| Zone file | `{ownerFolder}/{zoneName}.json`; JSON `zone` must match `{zoneName}` (`[a-zA-Z0-9.-]+`) |
| Key basename | `[a-zA-Z0-9._-]+`, must end with `.key` |
| Zone `keyFile` | Scoped path relative to the keys directory (e.g. `admin.u/example.com.key`) |

Owner folders are created on first key upload or zone create in that scope. Full layout examples and upgrade steps: [Migrating to scoped ownership](migration-scoped-ownership.md).

### Reconciliation

| Property | Environment variable | Default | Description |
|----------|---------------------|---------|-------------|
| `dnscheck.dry-run` | `DNSCHECK_DRY_RUN` | `false` | When `true`, detect drift but do not send `nsupdate` |
| `dnscheck.schedule.interval` | — | `15m` | Automatic reconciliation interval (service only) |

When the `dryRun` query parameter is omitted on manual reconcile API calls, the service uses `dnscheck.dry-run`.

### Go live

Start new deployments in dry-run mode. Review zone outcomes in the UI or via `GET /api/v1/status` before enabling live updates.

**Docker Compose:** set `DNSCHECK_DRY_RUN=false` in `docker-compose.yml` (or an override file) and restart:

```bash
docker compose up -d
```

**Bare metal / systemd:** set `DNSCHECK_DRY_RUN=false` in `/etc/dnscheck/dnscheck.env` and restart:

```bash
sudo systemctl restart dnscheck
```

Verify the effective mode in the next run. Direct record edits and explicit live reconciliations can still write when the default is dry-run.

### Database

The service stores operators, groups, and rights in a relational database. Supported engines: **H2**, **HSQL**, **PostgreSQL**, **MariaDB**.

#### PostgreSQL (recommended for production)

```properties
quarkus.datasource.db-kind=postgresql
quarkus.datasource.jdbc.url=jdbc:postgresql://localhost:5432/dnscheck
quarkus.datasource.username=dnscheck
quarkus.datasource.password=change-me
quarkus.hibernate-orm.schema-management.strategy=update
```

Environment variable equivalents use the `QUARKUS_DATASOURCE_*` prefix (see Docker Compose in the repository root).

`schema-management.strategy=update` is a best-effort Hibernate schema update for development and small deployments. Prefer Flyway/Liquibase for production when schema changes become frequent.

If you upgraded to MFA while operators already existed and login fails with `Column "MFA_ENABLED" not found`, either restart on a build that includes `@ColumnDefault("false")` on that field, or apply once:

```sql
ALTER TABLE operators ADD COLUMN mfa_enabled BOOLEAN DEFAULT FALSE NOT NULL;
```

Supplemental zone grants store `owner_folder` with `zone_name`. When migrating from a flat catalog, update grant rows as described in [Migrating to scoped ownership](migration-scoped-ownership.md#update-supplemental-zone-grants).

#### Other databases

Example JDBC URLs are documented in `dnscheck-service/src/main/resources/application.properties`.

### HTTP

| Property | Default | Description |
|----------|---------|-------------|
| `quarkus.http.port` | `8080` | Service listen port |

Public endpoints: `/api/v1/health`, `/api/v1/auth/login`, `/api/v1/auth/logout`, `/api/v1/openapi.json`. All other `/api/v1/*` routes require an authenticated session.

Zone routes are scoped: `/api/v1/zones/{owner}/{zoneName}/…` (for example `/api/v1/zones/admin.u/example.com/view`).

### Admin bootstrap

On first start when the operator table is empty:

| Case | Behavior |
|------|----------|
| Both `DNSCHECK_BOOTSTRAP_ADMIN_USERNAME` and `DNSCHECK_BOOTSTRAP_ADMIN_PASSWORD` set | Create that admin operator |
| Neither set | Create `admin` with a random password logged once at INFO |
| Only one set | Warn and create nothing |

After the first operator exists, bootstrap is skipped.

### BIND prerequisites

For each zone definition:

1. **Nameserver** — hostname or address DNSCheck uses for AXFR and `nsupdate`
2. **TSIG key file** — BIND native key syntax under an owner folder in the keys directory; referenced by scoped `keyFile` in the zone JSON
3. **BIND policy** — allow AXFR and dynamic updates for the key on that zone

DNSCheck must reach the nameserver on port 53 from its runtime environment (container bridge network by default; use host networking if required).

### Zone definition format

Example (`docs/examples/zones/admin.u/example.com.json`):

```json
{
  "zone": "example.com",
  "nameserver": "ns1.example.com",
  "keyFile": "admin.u/example.com.key",
  "records": [
    {
      "name": "mail",
      "type": "A",
      "rdata": "192.0.2.10"
    }
  ]
}
```

In zone JSON, an omitted or null `ttl` ignores TTL drift, `-1` enforces the
SOA minimum, and a non-negative integer sets an explicit TTL. A deletion marker
uses `"delete": true` and the optional glob field **`rdataPattern`**. Setting
`rdata` alone does not restrict a marker. A missing or blank pattern matches
**every value** at that name and type. Review the [planned changes](USER_GUIDE.md#drift-ttl-and-deletion-markers)
with a dry-run before applying them.

### Key file format

Supply the key configured for your zone at the path specified by `keyFile` under the keys directory. The example below illustrates the file format. Its secret is public and unsuitable for deployment.

```
key "dnscheck-key" {
    algorithm hmac-sha256;
    secret "c2VjcmV0";
};
```

The key name and algorithm must match BIND server configuration. Prefer managing keys through the UI (Account keys / group keys) after the initial filesystem layout is in place.
