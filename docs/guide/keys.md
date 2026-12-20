# Key files and references

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=keys.task kind=task audience=user -->
<!-- relates: KEY-01 KEY-02 KEY-03 KEY-04 -->

**Replace a missing or obsolete key reference**

1. Inspect the scoped path in the missing-keys panel. Determine which readable definitions use it. Use **Account → Keys** for your own folder or **Admin → Groups → Keys** for group administration. Group members may select a shared key without downloading its contents.

2. Check the matching key on the authoritative server. Restore the intended file or upload a separately named replacement, then change references deliberately. Preserve the previous working configuration until verification succeeds.

3. Load the live zone and run a per-zone dry-run. Verify each other entry sharing that key. Remove an obsolete key only after checking that no remaining definition references it.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| KEY-01 | A group member lists keys and attempts a download. | The list includes the shared key and the download is forbidden. |
| KEY-02 | An operator requests selectable keys. | Personal and member-group references are offered without download URLs. |
| KEY-03 | A key still has a catalog reference when removal is requested. | Deletion is refused and the response identifies the reference count. |
| KEY-04 | The key referenced by a zone is absent. | Both the live zone view and the scoped reconciliation report the missing path. |

## Implementation
<!-- doc: id=keys.implementation kind=implementation audience=developer -->
<!-- relates: KEY-01 KEY-02 KEY-03 KEY-04 -->

[ScopedKeyFileStore](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/key/ScopedKeyFileStore.java) manages scoped files and [ZoneKeyReferenceScanner](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/key/ZoneKeyReferenceScanner.java) traces use by definitions. [KeyUsageService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/keys/KeyUsageService.java) filters missing-key information. Selecting an available key and reading its secret are different operations. Service key paths and local filenames follow [different conventions](local.md).

## Operations and recovery
<!-- doc: id=keys.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: KEY-01 KEY-02 KEY-03 KEY-04 -->

A missing key can produce a 409 with its scoped path. Compare the actual value stored in the definition with the filesystem. Check the owner suffix and spelling before editing the definition. An empty dashboard for one operator does not clear inaccessible zones. Keep credentials and key downloads out of reports.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| KEY-01 | [GroupKeyService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/keys/GroupKeyService.java) | **Covered** · [GroupKeysApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/keys/GroupKeysApiTest.java#L147) · The test checks list visibility and a 403 response. |
| KEY-02 | [KeysResourceImpl](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/KeysResourceImpl.java) | **Covered** · [ZoneKeyPickerApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/keys/ZoneKeyPickerApiTest.java#L103) · The test checks displayed labels and scoped paths. |
| KEY-03 | [ZoneKeyReferenceScanner](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/key/ZoneKeyReferenceScanner.java), [KeyUsageService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/keys/KeyUsageService.java) | **Covered** · [ZoneKeyPickerApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/keys/ZoneKeyPickerApiTest.java#L209) · The fixture uses one outstanding reference. |
| KEY-04 | [MissingKeyFileExceptionMapper](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/MissingKeyFileExceptionMapper.java) | **Covered** · [ZoneKeyPickerApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/keys/ZoneKeyPickerApiTest.java#L252) · The two API calls return 409 with the same scoped path. |

These checks validate HTTP and filesystem behavior. A successful upload alone does not establish that the server accepts transfers or updates.
