# DNSCheck · Product handbook

[User guide](USER_GUIDE.md) · [Operations and troubleshooting](OPERATIONS.md) · [Development](DEVELOPMENT.md) · [Specification](SPECIFICATION.md) · [Verification](VERIFICATION.md)

**Development snapshot · 21 December 2026 · Source revision `c558aad`**

DNSCheck compares expected records with an authoritative zone transfer. It can report drift or apply a planned set of changes. Choose the correct catalog before working with credentials or data. The [glossary](../CONTEXT.md) defines a managed record, a zone catalog entry and a deletion marker.

## Choose a path

| You need to | Start here | Check before writing |
| --- | --- | --- |
| Review many zones with an operator account | [Web UI](USER_GUIDE.md#operator-guide) or authenticated [API](USER_GUIDE.md#build-and-api-contracts) | Owner folder, grants and actual run mode |
| Automate checks from local files | [CLI](cli.md) | Working directory, key filename and explicit `--dry-run` |
| Inspect or edit a zone locally | [Desktop reference](../dnscheck-fx/README.md) | File storage and immediate online action are separate choices |
| Move an existing service catalog | [Migration](migration-scoped-ownership.md) | Preserve the database, definitions and keys together |

## Procedures and specifications

1. **Build and API contracts** · [Check the connection before automating a workflow](USER_GUIDE.md#build-and-api-contracts)
2. **Login and recovery** · [Enroll a second factor and prepare for lost access](USER_GUIDE.md#login-and-recovery)
3. **Operators, groups and rights** · [Explain why one operator can read a zone and another cannot](USER_GUIDE.md#operators-groups-and-rights)
4. **Service catalog and transfer** · [Move one definition between owners](USER_GUIDE.md#service-catalog-and-transfer)
5. **Key files and references** · [Replace a missing or obsolete key reference](USER_GUIDE.md#key-files-and-references)
6. **Drift, TTL and deletion markers** · [Predict a reconciliation plan before accepting it](USER_GUIDE.md#drift-ttl-and-deletion-markers)
7. **Scheduled and manual reconciliation** · [Read outcomes and confirm the scope of a dry-run](USER_GUIDE.md#scheduled-and-manual-reconciliation)
8. **Record management in the service** · [Choose between promotion, demotion, deletion and a continuing rule](USER_GUIDE.md#record-management-in-the-service)
9. **Local zone directory** · [Prepare the shared CLI and desktop input](USER_GUIDE.md#local-zone-directory)
10. **Unattended CLI use** · [Check one local zone and interpret process status](USER_GUIDE.md#unattended-cli-use)
11. **Desktop workspace and settings** · [Restore a working session without losing pending edits](USER_GUIDE.md#desktop-workspace-and-settings)
12. **Record grid and live refresh** · [Distinguish a hidden row from missing DNS data](USER_GUIDE.md#record-grid-and-live-refresh)
13. **Desktop record changes** · [Choose file storage and immediate online action separately](USER_GUIDE.md#desktop-record-changes)

## Choosing a record type

The [desktop record dialog](USER_GUIDE.md#desktop-record-changes) lets you choose a type for a new record or change it on an editable row. The [web Add record form](USER_GUIDE.md#record-management-in-the-service) offers the same choices. Web Edit keeps the selected record’s name and type fixed.

## Example walkthrough

For an authorized test entry `team.g/example.com`, assume `www A 192.0.2.10` is stored with TTL 300. A fresh transfer shows that value with TTL 3600 and a second, ad-hoc address. Identify the exact owner and select the scoped dry-run. Expect a TTL change for the managed value. The existence of another address does not itself call for a deletion. Examine any deletion markers separately.

A direct record edit and a full reconciliation have different scope. Check the actual target and mode before either operation. After an authorized change obtain a fresh transfer, verify the expected data and run another preview. If the second address disappears unexpectedly, check marker patterns and concurrent writers before changing the definition again.

## Data flow

```mermaid
flowchart TD
    Web[React or API client] --> Service[Quarkus service]
    Service --> DB[(Operators, groups, rights and MFA)]
    Service --> Scoped[Owner-scoped JSON and keys]
    Clock[Scheduler] --> Scoped
    CLI[CLI] --> Local[Local .domain files and keys]
    FX[JavaFX desktop] --> Local
    Scoped --> Engine[Core reconciliation]
    Local --> Engine
    Engine --> Read[AXFR]
    Read --> Plan[Compare expected and live records]
    Plan --> Preview[Dry-run outcome]
    Plan --> Update[Authorized dynamic update]
```

This diagram shows reconciliation. Direct [service edits](USER_GUIDE.md#record-management-in-the-service) and [desktop edits](USER_GUIDE.md#desktop-record-changes) have distinct write paths. Service sessions and the latest run status are process-local. Operator accounts, grants and MFA state are database records. Back up files and database together and rehearse a [restore](OPERATIONS.md#rehearse-recovery).

## Technical references

- [Build and install](OPERATIONS.md#install-dnscheck-from-a-checkout) · [Settings and BIND prerequisites](OPERATIONS.md#configure) · [Service integration map](service-map.md) · [Checked-in API contract](../dnscheck-service/src/main/resources/openapi.yml)
- [Module boundaries](adr/0001-three-module-maven-structure.md) · [Storage separation](adr/0002-json-zones-database-auth-split.md) · [Optional enforcement](adr/0003-enforcement-model.md)
- [Contract generation](adr/0004-openapi-first-api.md) · [MFA decision](adr/0005-operator-login-mfa.md)

The **Functional specification** tables describe the inspected checkout. Follow the same identifiers in **Verification by rule** to compare implementation and test assertions. A test double can establish which request the client issued. It cannot establish how an actual server, datastore or packaged system responds. Validate production-specific policy using an isolated test zone before allowing changes.

The [CLI reference](cli.md) covers automation. The [service map](service-map.md) and [ownership migration](migration-scoped-ownership.md) document deployment-specific interfaces and upgrades separately.
