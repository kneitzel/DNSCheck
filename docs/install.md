# Install DNSCheck from a checkout

This development line has no published release. Use the checked-out source and
the versions in its POMs. Keep an initial deployment isolated, with a test zone
that you administer. Start with **dry-run explicitly enabled**. A dry-run still
contacts the authoritative server. It affects reconciliation only. Direct
record edits have their own write path.

## Choose a deployment

| Task | Approach | Storage |
| --- | --- | --- |
| Service with web UI | Docker Compose or a Quarkus application directory | Scoped definitions, scoped keys, operator database |
| Command-line run | Shaded JAR on Java 25 | One local directory containing `.domain` files and keys |
| Desktop | [Build the app image](../dnscheck-fx/README.md#build-the-desktop-app) on the target OS | Same local format as the CLI |

The service and CLI use the [core library](../dnscheck-core/pom.xml).
Build with a full JDK 25 and Maven. The checked-in [Linux workflow](../.github/workflows/build.yml)
uses Node 26.13.0 and npm for the frontend. The service build includes
frontend assets. A test run with Quinoa disabled does not validate those assets.

## Build the service and CLI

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

## Install the service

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

4. Check [bootstrap settings](configure.md#admin-bootstrap) before starting.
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

## Docker install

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

## Rehearse recovery

Stop writes and scheduled runs. Take a consistent backup of both service
trees, the database, and deployment settings. Restore into an isolated location
and keep updates disabled during verification. Compare the owner and grant
inventory, definition count, scoped key references and dry-run outcomes against
the known state. A restored definition may describe an older desired state.
Review the differences before authorizing [live reconciliation](configure.md#go-live).
