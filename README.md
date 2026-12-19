# DNSCheck

**[Product handbook](docs/README.md)** · [Source installation](docs/install.md) · [Service operations](docs/operator-guide.md) · [Direct CLI](docs/cli.md) · [Desktop](dnscheck-fx/README.md)

The service manages scoped definitions and operator access. The CLI and FX
desktop use local files and keys directly. This checkout is in development.
There is no published release. **Start reconciliation with an explicit dry-run.**
The example Compose file sets this flag. The bare service and the CLI default
to applying changes. Direct record mutations are separate operations.

## AI disclosure

The original project disclosure records AI-assisted development with Cursor and human direction and review. The product documentation also uses Codex.

## Toolset

- [Cursor](https://cursor.com/)
- [Matt Pocock Skills](https://github.com/mattpocock/skills)

## License

This project is licensed under the [MIT License](LICENSE). Earlier versions were published under the Unlicense.

Project notices:

- The software is provided **as is**, with **no warranty** of any kind.
- The authors accept **no liability** for damages arising from use of this software.
- No representation is made that this work is **original** or **free of third-party intellectual property claims** (including patents, trademarks, or copyright).
- **You are responsible** for ensuring your use complies with applicable law in your jurisdiction.

---

DNSCheck verifies live DNS against zone definition JSON files and reconciles drift via BIND `nsupdate`. It ships as a **Quarkus service** (web UI, REST API, scheduled reconciliation), a **CLI** for ad-hoc or cron-based runs, and a **JavaFX desktop** application for local directories of definitions and colocated keys.

See [CONTEXT.md](CONTEXT.md) for domain terminology.

## Prerequisites

- **JDK 25** and Maven for local builds or Docker Compose
- **BIND** authoritative nameserver with TSIG configured for AXFR and dynamic updates
- Network access from DNSCheck to each zone's nameserver (TCP/UDP port 53)
- Zone definition JSON files and TSIG key files on disk

## Quick start (Docker)

1. Copy example zone and key files into scoped owner folders:

   ```bash
   mkdir -p zones/admin.u keys/admin.u
   cp docs/examples/zones/admin.u/example.com.json zones/admin.u/
   cp docs/examples/keys/admin.u/example.com.key keys/admin.u/
   ```

   Edit `zones/admin.u/example.com.json` and `keys/admin.u/example.com.key` for your environment (nameserver hostname, TSIG secret). The zone `keyFile` must be a scoped path such as `admin.u/example.com.key`.

2. Use this example in an isolated test environment. Replace the sample credentials and check the [database and mount settings](docs/install.md#docker-install). Start the service and PostgreSQL:

   ```bash
   docker compose up --build
   ```

3. Read the generated admin password from the container logs on first start:

   ```bash
   docker compose logs dnscheck | grep "generated password"
   ```

4. Open the UI at `http://localhost:8080` and log in as `admin`.

5. Change the bootstrap password and review reconciliation outcomes. Confirm that the reported mode is dry-run. When ready to apply live changes, see [Go live](docs/configure.md#go-live) in the configuration guide.

## Documentation

| Guide | Audience |
|-------|----------|
| [Install](docs/install.md) | Infrastructure operators — source build, systemd and Compose |
| [Configure](docs/configure.md) | Infrastructure operators — properties, env vars, database, scoped layout |
| [Migrating to scoped ownership](docs/migration-scoped-ownership.md) | Operators upgrading from flat `zones/` / `keys/` layouts |
| [Operator guide](docs/operator-guide.md) | DNS operators — web UI workflows |
| [CLI](docs/cli.md) | Automation — `dnscheck reconcile ZONE --directory PATH`, cron, Docker |
| [Desktop](dnscheck-fx/README.md) | JavaFX — edit zone definitions and reconcile one catalog entry |

API contract: `GET /api/v1/openapi.json` (Swagger UI available in dev profile only).

## Components

| Artifact | Purpose |
|----------|---------|
| `dnscheck-core` | Zone parsing, AXFR, drift detection and DNS updates |
| `dnscheck-service` | Long-running service: UI, API, scheduler, operator auth |
| `dnscheck-cli` | One-shot or cron reconciliation without the service |
| `dnscheck-fx` | JavaFX desktop application for the zone catalog |
| Docker image | Single image; default runs the service, `cli` entrypoint runs the CLI |

## Typical deployment

- Run the **service** as the always-on control plane (Docker Compose or systemd).
- Use the **CLI** on the same host or a jump box for ad-hoc or supplementary cron jobs against a local directory of `.domain` definitions and colocated keys (see [CLI](docs/cli.md)).
- Avoid running the service scheduler and a CLI cron on the same interval without reason — both may update the same live zones.
