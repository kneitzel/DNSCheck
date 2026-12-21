# Desktop record changes

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=editor.task kind=task audience=user -->
<!-- relates: EDIT-01 EDIT-02 EDIT-03 EDIT-04 EDIT-05 -->

**Choose file storage and immediate online action separately**

1. Save pending zone settings before editing records. Select an exact value, open **Record details…** and choose **Edit**. For a new value choose **New record…**. Choose **Type** from the dropdown. New records start with **A**. When changing a type, update the value to match it. Check the owner and sibling values.

2. Choose **Store entry in domain file (enforce)** to retain intent. Choose **Apply change to live DNS now** only for an immediate update. With both checked, the file is written first. With only online selected, a new value remains ad-hoc. Clearing file storage on an existing managed value can demote it.

3. Check the result for both destinations. **Save and dry-run** can still save the file. **Save and reconcile** considers the whole zone, whereas the record dialog operates on the chosen record. Review any [removal pattern](drift.md) before applying it.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| EDIT-01 | A file-only change is submitted. | The definition changes without an online update attempt. |
| EDIT-02 | A new record is applied online only. | File contents are unchanged and the operation uses the zone default TTL. |
| EDIT-03 | Both destinations are requested and the online operation fails. | Saved file intent survives and the result distinguishes the online failure. |
| EDIT-04 | The stored definition or intended live record changed after the editor loaded it. | A stale attempt cannot issue a broad replacement. |
| EDIT-05 | Create a record or edit a record or removal entry. | Type is a dropdown of zone record types. New records start with A. Existing records retain their type until changed. SOA stays read-only. |

## Implementation
<!-- doc: id=editor.implementation kind=implementation audience=developer -->
<!-- relates: EDIT-01 EDIT-02 EDIT-03 EDIT-04 EDIT-05 -->

[ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L125) validates zone membership, type and data. [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) re-reads the definition, compares the expected snapshot and records file intent. For immediate changes it loads the live zone and computes targeted operations. An ignored TTL on an existing record retains its current value. An online addition can use the live default.

[RecordDialog](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/view/RecordDialog.java#L187) and the [web creation form](../../dnscheck-service/src/main/frontend/src/components/ZoneViewPanel.tsx#L31) share a [type catalog](../../dnscheck-core/src/main/resources/dns-record-types.json) based on the [IANA RR TYPE registry](https://www.iana.org/assignments/dns-parameters/dns-parameters.xhtml#dns-parameters-4) as of 2026-12-21. It omits SOA, query types and pseudo-records. Each name maps to the spelling accepted by dnsjava, including numeric codes for newer types. Refresh the catalog when assignments or library support change.

## Operations and recovery
<!-- doc: id=editor.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: EDIT-01 EDIT-02 EDIT-03 EDIT-04 EDIT-05 -->

For a type without a dedicated parser, use generic record data in the form `\# <byte count> <hex data>`. A type such as RESINFO may appear as TYPE261 in the saved file. The editor displays its registered name when reopened.

If a definition changed on disk, compare the new version before explicitly reloading. On a partial result preserve the message and inspect the saved JSON. When the live state is uncertain, refresh it before another attempt. Repeating the operation blindly could change a record already updated by the first request.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| EDIT-01 | [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) | **Covered** · [RecordMutationTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L80) · The test inspects the saved definition and online-attempt flag. |
| EDIT-02 | [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L220) | **Covered** · [RecordMutationTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L98) · The test checks captured changes and file bytes. |
| EDIT-03 | [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) | **Covered** · [RecordMutationTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L158) · The test reads back the definition and checks the partial result message. |
| EDIT-04 | [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) | **Covered** · [RecordMutationTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L174) · A conflict is injected for each destination. |
| EDIT-05 | [RecordDialog](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/view/RecordDialog.java#L154) and [RecordTypeSelect](../../dnscheck-service/src/main/frontend/src/components/ZoneViewPanel.tsx#L31) | [Dialog tests](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordDialogTest.java#L36) check selection, submission, numeric types and SOA. The [web test](../../dnscheck-service/src/main/frontend/src/recordTypes.test.ts#L6) checks rendered options. |

The tests pair actual temporary files with controlled live responses. Treat an acknowledged update followed by a failed refresh separately from a confirmed read-back.
