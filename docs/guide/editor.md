# Desktop record changes

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=editor.task kind=task audience=user -->
<!-- relates: EDIT-01 EDIT-02 EDIT-03 EDIT-04 EDIT-05 -->

**Choose file storage and immediate online action separately**

1. Save pending zone settings. Choose **New record…** to start with **A**. For an existing row, open **Record details…**, check the file and live values, then choose **Edit**. SOA is read-only.

2. Choose **Type** from the dropdown. To add an IPv6 address alongside an existing IPv4 address, create a new **AAAA** record with the same owner and a value such as `2001:db8::2`. Editing the A row instead requests a replacement. For a **Removal entry**, check the name, type and pattern together.

3. Choose **Store entry in domain file (enforce)** to retain intent. Choose **Apply change to live DNS now** only for an immediate update. With both checked, the file is written first. With only online selected, a new value remains ad-hoc. Clearing file storage on an existing managed value can demote it.

4. Choose **Apply** and check the result for both destinations. **Save and dry-run** can still save the file. **Save and reconcile** considers the whole zone, whereas the record dialog operates on the chosen record. Review any [removal pattern](drift.md) before applying it.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| EDIT-01 | A file-only change is submitted. | The definition changes without an online update attempt. |
| EDIT-02 | A new record is applied online only. | File contents are unchanged and the operation uses the zone default TTL. |
| EDIT-03 | Both destinations are requested and the online operation fails. | Saved file intent survives and the result distinguishes the online failure. |
| EDIT-04 | The stored definition or intended live record changed after the editor loaded it. | A stale attempt cannot issue a broad replacement. |
| EDIT-05 | Open the desktop record dialog and apply a record or removal entry. | Type is selection-only and sorted by name. New records start at A. Details show the current type. Edit enables selection except for SOA. Apply uses the selected type, preserves numeric codes and keeps the dialog open for invalid record data. |

## Implementation
<!-- doc: id=editor.implementation kind=implementation audience=developer -->
<!-- relates: EDIT-01 EDIT-02 EDIT-03 EDIT-04 EDIT-05 -->

[ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L125) validates zone membership, type and data. [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) re-reads the definition, compares the expected snapshot and records file intent. For immediate changes it loads the live zone and computes targeted operations. An ignored TTL on an existing record retains its current value. An online addition can use the live default.

[RecordDialog](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/view/RecordDialog.java#L187) and the [web creation form](../../dnscheck-service/src/main/frontend/src/components/ZoneViewPanel.tsx#L31) share a [type catalog](../../dnscheck-core/src/main/resources/dns-record-types.json) based on the [IANA RR TYPE registry](https://www.iana.org/assignments/dns-parameters/dns-parameters.xhtml#dns-parameters-4) as of 2026-12-21. It omits SOA, query types and pseudo-records. Each name maps to the spelling accepted by dnsjava, including numeric codes for newer types. The dialog adds an unlisted current type only to that row’s choices. When refreshing the catalog, keep keys in alphabetical order, check each value against dnsjava and rebuild both clients.

## Operations and recovery
<!-- doc: id=editor.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: EDIT-01 EDIT-02 EDIT-03 EDIT-04 EDIT-05 -->

If **Apply** leaves the dialog open, read the validation message. After changing **Type**, replace any data still formatted for the previous type. **Cancel** discards the draft. For a removal entry, an empty pattern matches all values of the specified name and type.

For a type without a dedicated parser, use generic record data in the form `\# <byte count> <hex data>`. A type such as RESINFO may appear as TYPE261 in the saved file. The editor displays its registered name when reopened. A private code such as TYPE65280 stays visible on its original record.

If a definition changed on disk, compare the new version before explicitly reloading. On a partial result preserve the message and inspect the saved JSON. When the live state is uncertain, refresh it before another attempt. Repeating the operation blindly could change a record already updated by the first request.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| EDIT-01 | [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) | **Covered** · [RecordMutationTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L80) · The test inspects the saved definition and online-attempt flag. |
| EDIT-02 | [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L220) | **Covered** · [RecordMutationTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L98) · The test checks captured changes and file bytes. |
| EDIT-03 | [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) | **Covered** · [RecordMutationTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L158) · The test reads back the definition and checks the partial result message. |
| EDIT-04 | [ZoneFiles](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/ZoneFiles.java#L153) | **Covered** · [RecordMutationTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordMutationTest.java#L174) · A conflict is injected for each destination. |
| EDIT-05 | [RecordDialog](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/view/RecordDialog.java#L154) and [catalog](../../dnscheck-core/src/main/resources/dns-record-types.json) | **Covered** · Dialog tests cover [defaults](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordDialogTest.java#L36), [type changes](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordDialogTest.java#L64), [validation](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordDialogTest.java#L95), [removal](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordDialogTest.java#L114), [SOA](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordDialogTest.java#L137), [numeric types](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/RecordDialogTest.java#L154). They inspect results without contacting DNS. |

The tests pair actual temporary files with controlled live responses. Treat an acknowledged update followed by a failed refresh separately from a confirmed read-back.
