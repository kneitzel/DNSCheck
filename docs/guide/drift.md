# Drift, TTL and deletion markers

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=drift.task kind=task audience=user -->
<!-- relates: DRIFT-01 DRIFT-02 DRIFT-03 DRIFT-04 DRIFT-05 -->

**Predict a reconciliation plan before accepting it**

1. Compare the full owner name, type and rdata. Suppose the definition expects `www A 192.0.2.10` but the live zone contains only `www A 192.0.2.11`. The planner requests an **add** for `.10`. It has no reason to remove `.11` solely because that other value exists. A view can still label the record as drifted.

2. Compare TTLs for exact matches. In definition JSON, omit `ttl` or use null to ignore differences. Use `-1` to enforce the live SOA minimum and a non-negative number for a fixed number of seconds. Ignored TTL still needs a value for an addition, so the planner falls back to the SOA minimum.

3. Inspect each deletion marker separately. For `"delete": true` the field `rdataPattern` is the glob. `*` matches any sequence and `?` a single character. An absent or blank pattern matches **all** rdata for that name and type. Check for overlap with managed records before permitting any update.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| DRIFT-01 | Expected rdata is missing from an empty live set. | The detector requests one ADD. |
| DRIFT-02 | An exact A record has TTL 3600 and the definition enforces 300. | The detector plans UPDATE with TTL 300. |
| DRIFT-03 | An exact live record has a different TTL under the ignore policy. | No TTL correction is planned. |
| DRIFT-04 | A marker omits its glob or supplies an empty one. | The matcher accepts any rdata value. |
| DRIFT-05 | Only a different value exists for the same owner and type, without a marker. | The planner adds the missing value without deleting its sibling. |

## Implementation
<!-- doc: id=drift.implementation kind=implementation audience=developer -->
<!-- relates: DRIFT-01 DRIFT-02 DRIFT-03 DRIFT-04 DRIFT-05 -->

[ZoneDefinitionStore](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneDefinitionStore.java#L150) normalizes file entries. [DriftDetector](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/drift/DriftDetector.java#L55) searches for exact data and compares only enforced TTLs. [DriftDetector](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/drift/DriftDetector.java#L99) plans separate deletions. [ZoneViewMerger](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zoneview/ZoneViewMerger.java#L36) prepares explanatory statuses for the service. [NsupdateClient](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/dns/NsupdateClient.java#L62) constructs one signed dnsjava dynamic update for the planned changes in a zone. TTL replacement removes and re-adds the same value.

## Operations and recovery
<!-- doc: id=drift.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: DRIFT-01 DRIFT-02 DRIFT-03 DRIFT-04 DRIFT-05 -->

Review both the intended data and a current transfer before authorizing a correction. For a surprise deletion, pause writers, compare pattern spelling with [the JSON format](../configure.md) and rerun an explicit dry-run. A plan for a zone with several live values can require a narrower pattern. Recheck authoritative data after any live operation.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| DRIFT-01 | [DriftDetector](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/drift/DriftDetector.java#L55) | **Covered** · [DriftDetectorTest](../../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/drift/DriftDetectorTest.java#L35) · The assertion checks action and size. |
| DRIFT-02 | [DriftDetector](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/drift/DriftDetector.java#L74) | **Covered** · [DriftDetectorTest](../../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/drift/DriftDetectorTest.java#L49) · Both the action and replacement TTL are checked. |
| DRIFT-03 | [TtlPolicy](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/model/TtlPolicy.java), [DriftDetector](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/drift/DriftDetector.java#L74) | **Covered** · [DriftDetectorTest](../../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/drift/DriftDetectorTest.java#L66) · The plan is empty. |
| DRIFT-04 | [GlobMatcher](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/util/GlobMatcher.java#L23) | **Covered** · [GlobMatcherTest](../../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/util/GlobMatcherTest.java#L29) · The test checks null and empty patterns. |
| DRIFT-05 | [DriftDetector](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/drift/DriftDetector.java#L55) | **Complete** · [DriftDetectorTest](../../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/drift/DriftDetectorTest.java#L35), [ZoneViewMergerTest](../../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zoneview/ZoneViewMergerTest.java#L33) · [leavesUnmarkedSiblingIntact](../../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/drift/DriftDetectorTest.java) (3637878, macOS ARM64, OpenJDK 25.0.5.1) · With just .11 live, the complete plan contained only ADD mail.example.com. A 192.0.2.10. With both addresses present the plan was empty. |

The planner and merger are separate. A test proving that a status is visible does not establish a safe update plan. Dynamic update acceptance depends on the authoritative server.
