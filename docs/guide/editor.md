# Desktop record changes

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=editor.task kind=task audience=user -->
<!-- relates: EDIT-01 EDIT-02 EDIT-03 EDIT-04 -->

**Choose file storage and immediate online action separately**

1. Save pending zone settings before editing records. Select an exact value, open **Record details…** and choose **Edit**. For a new value choose **New record…**. Check the owner, type and sibling values.

2. Choose **Store entry in domain file (enforce)** to retain intent. Choose **Apply change to live DNS now** only for an immediate update. With both checked, the file is written first. With only online selected, a new value remains ad-hoc. Clearing file storage on an existing managed value can demote it.

3. Check the result for both destinations. **Save and dry-run** can still save the file. **Save and reconcile** considers the whole zone, whereas the record dialog operates on the chosen record. Review any [removal pattern](drift.md) before applying it.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| EDIT-01 | A file-only change is submitted. | The definition changes without an online update attempt. |
| EDIT-02 | A new record is applied online only. | File contents are unchanged and the operation uses the zone default TTL. |
| EDIT-03 | Both destinations are requested and the online operation fails. | Saved file intent survives and the result distinguishes the online failure. |
| EDIT-04 | The stored definition or intended live record changed after the editor loaded it. | A stale attempt cannot issue a broad replacement. |

## Implementation
<!-- doc: id=editor.implementation kind=implementation audience=developer -->
<!-- relates: EDIT-01 EDIT-02 EDIT-03 EDIT-04 -->

[ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L125) validates zone membership, type and data. [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) re-reads the definition, compares the expected snapshot and records file intent. For immediate changes it loads the live zone and computes targeted operations. An ignored TTL on an existing record retains its current value. An online addition can use the live default.

## Operations and recovery
<!-- doc: id=editor.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: EDIT-01 EDIT-02 EDIT-03 EDIT-04 -->

If a definition changed on disk, compare the new version before explicitly reloading. On a partial result preserve the message and inspect the saved JSON. When the live state is uncertain, refresh it before another attempt. Repeating the operation blindly could change a record already updated by the first request.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| EDIT-01 | [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) | **Covered** · [RecordMutationTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L80) · The test inspects the saved definition and online-attempt flag. |
| EDIT-02 | [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L220) | **Covered** · [RecordMutationTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L98) · The test checks captured changes and file bytes. |
| EDIT-03 | [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) | **Covered** · [RecordMutationTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L158) · The test reads back the definition and checks the partial result message. |
| EDIT-04 | [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) | **Covered** · [RecordMutationTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L174) · A conflict is injected for each destination. |

The tests pair actual temporary files with controlled live responses. Treat an acknowledged update followed by a failed refresh separately from a confirmed read-back.
