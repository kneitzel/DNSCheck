# Record management in the service

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=records.task kind=task audience=user -->
<!-- relates: RECORD-01 RECORD-02 RECORD-03 RECORD-04 RECORD-05 RECORD-06 -->

**Choose between promotion, demotion, deletion and a continuing rule**

1. Select the owner and zone. Refresh the zone view and compare **enforced**, **ad-hoc**, **missing**, **drifted** and **marked for deletion**. Verify the exact data when several records have the same name and type.

2. Promote a live record to keep its value in the definition. Demote a managed record to stop protecting it while retaining live data. A direct delete instead requests removal from DNS. A deletion marker retains a rule for future runs.

3. When adding a record, choose whether to enforce it. A direct edit can contact the updater immediately, regardless of the reconciliation default. Read the resulting zone view and compare the file with a fresh transfer.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| RECORD-01 | Create an ad-hoc record in a zone with an existing definition. | The updater receives a request. The JSON is unchanged. |
| RECORD-02 | Demote a managed live record. | The definition drops the record and the merged result shows an ad-hoc value. |
| RECORD-03 | Store a deletion marker matching a live value. | The JSON retains the glob and the view marks the match for deletion. |
| RECORD-04 | The live transfer fails while requesting the zone view. | The request reports a gateway failure instead of an empty successful result. |
| RECORD-05 | A writer promotes a live ad-hoc record. | The definition stores the value and the response shows enforcement. |
| RECORD-06 | A writer deletes a managed live record. | The selected value disappears from the definition and the simulated live data. |

## Implementation
<!-- doc: id=records.implementation kind=implementation audience=developer -->
<!-- relates: RECORD-01 RECORD-02 RECORD-03 RECORD-04 RECORD-05 RECORD-06 -->

[ZoneRecordService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneRecordService.java#L224) checks write access, loads the definition, runs the requested lifecycle action, sends nonempty changes and refreshes the view. [ZoneRecordLifecycle](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneRecordLifecycle.java#L108) demotes an entry. [ZoneRecordLifecycle](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneRecordLifecycle.java#L136) builds an explicit deletion. [ZoneDeletionMarkerService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneDeletionMarkerService.java) manages continuing intent independently. The [operator reference](../operator-guide.md#record-actions) lists the controls.

## Operations and recovery
<!-- doc: id=records.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: RECORD-01 RECORD-02 RECORD-03 RECORD-04 RECORD-05 RECORD-06 -->

On an error, inspect the stored definition and reload the authoritative values before repeating the action. File modification, DNS update and view refresh are distinct steps. A failed refresh alone cannot show whether either write occurred. In a dry-run check for newly pending changes before re-enabling automatic writes.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| RECORD-01 | [ZoneRecordService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneRecordService.java#L107) | **Covered** · [ZoneRecordApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneRecordApiTest.java#L212) · The service fixture compares file contents and verifies the updater call. |
| RECORD-02 | [ZoneRecordLifecycle](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneRecordLifecycle.java#L108) | **Covered** · [ZoneRecordLifecycleApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneRecordLifecycleApiTest.java#L233) · The fixture checks the returned status and definition. |
| RECORD-03 | [ZoneDeletionMarkerService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneDeletionMarkerService.java) | **Covered** · [DeletionMarkerApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/DeletionMarkerApiTest.java#L130) · The test compares the response and JSON fields. |
| RECORD-04 | [ZoneViewService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneViewService.java) | **Covered** · [ZoneViewApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneViewApiTest.java#L252) · The API test induces a transfer failure and inspects the response. |
| RECORD-05 | [ZoneRecordService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneRecordService.java#L127) | **Covered** · [ZoneRecordLifecycleApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneRecordLifecycleApiTest.java#L202) · The test checks the response status and persisted name. |
| RECORD-06 | [ZoneRecordService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneRecordService.java#L172) | **Covered** · [ZoneRecordLifecycleApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneRecordLifecycleApiTest.java#L284) · The fixture checks the resulting file and mocked record collection. |

The API fixtures inspect the saved JSON, request results and mocked DNS operations. A real authoritative zone was outside this review.
