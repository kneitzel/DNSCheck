# Unattended CLI use

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=cli.task kind=task audience=user -->
<!-- relates: CLI-01 CLI-02 CLI-03 -->

**Check one local zone and interpret process status**

1. From the project root run `java -jar dnscheck-cli/target/dnscheck-cli-0.0.1-SNAPSHOT.jar reconcile example.com --directory ./checkdns --dry-run` with your prepared [local directory](local.md). The target is a bare name. Omitting it checks the entire directory.

2. Inspect every printed zone outcome and indented change. Failed entries can coexist with successful ones. Capture stderr separately if your scheduler hides it.

3. Check both exit status and outcome text. Status 0 permits detected drift in a dry-run. Status 1 reports a failure. Status 2 indicates an argument error. Omitting `--dry-run` authorizes updates. Coordinate any live job with the service scheduler.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| CLI-01 | The directory is empty or the requested bare zone is absent. | The CLI returns 1. |
| CLI-02 | An obsolete directory option is supplied. | Argument parsing returns 2. |
| CLI-03 | One local definition is invalid and another is usable. | The directory run reports both outcomes and still calls the engine for the valid entry. |

## Implementation
<!-- doc: id=cli.implementation kind=implementation audience=developer -->
<!-- relates: CLI-01 CLI-02 CLI-03 -->

[ReconcileCommand](../../dnscheck-cli/src/main/java/de/neitzel/dnscheck/cli/command/ReconcileCommand.java#L55) chooses a single entry or the directory. [LocalZoneDirectory](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectory.java#L112) emits an individual failure for invalid entries and continues with valid definitions. [ReconcileCommand](../../dnscheck-cli/src/main/java/de/neitzel/dnscheck/cli/command/ReconcileCommand.java#L73) reports outcomes on standard output and failures on standard error. An explicit directory takes precedence over `DNSCHECK_DIRECTORY` and the current directory fallback.

## Operations and recovery
<!-- doc: id=cli.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: CLI-01 CLI-02 CLI-03 -->

If an old cron job fails with status 2, replace `--zones-dir` and `--keys-dir` with a prepared local directory and remove any owner prefix. If status 1 appears, check all entries. Repair or isolate malformed input and rerun a targeted preview. A retry of the full job could affect successful entries too.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| CLI-01 | [ReconcileCommand](../../dnscheck-cli/src/main/java/de/neitzel/dnscheck/cli/command/ReconcileCommand.java#L55) | **Covered** · [ReconcileCommandTest](../../dnscheck-cli/src/test/java/de/neitzel/dnscheck/cli/ReconcileCommandTest.java#L21) · The test checks both failure modes. |
| CLI-02 | [ReconcileCommand](../../dnscheck-cli/src/main/java/de/neitzel/dnscheck/cli/command/ReconcileCommand.java#L47) | **Covered** · [ReconcileCommandTest](../../dnscheck-cli/src/test/java/de/neitzel/dnscheck/cli/ReconcileCommandTest.java#L45) · Both legacy switches are exercised. |
| CLI-03 | [LocalZoneDirectory](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectory.java#L112) | **Covered** · [LocalZoneDirectoryTest](../../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectoryTest.java#L81) · The test checks a failure, a success and a single engine call. |

The [CLI reference](../cli.md#cron) includes a system crontab entry. The command tests exercise failure paths and argument parsing. They do not prove a successful live update.
