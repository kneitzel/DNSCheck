# Local zone directory

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=local.task kind=task audience=user -->
<!-- relates: LOCAL-01 LOCAL-02 LOCAL-03 LOCAL-04 -->

**Prepare the shared CLI and desktop input**

1. Start with a separate directory. For `example.com` the JSON file must be `example.com.domain`. Set `keyFile` to a filename such as `example.key` in that same folder. See [the complete example](../cli.md). Subdirectories are outside this catalog.

2. For a copy from service storage resolve name collisions before flattening owner folders. Change the extension and the key reference. Check for unknown JSON properties and verify that each key is readable. Separate folders are appropriate for duplicate zone names or incompatible credentials.

3. In the desktop, import a test definition and its key through the sidebars or drop the files. Inspect any validation error before replacing an existing entry. An imported definition can await its key.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| LOCAL-01 | Local definitions share a key and include TTL policies and a deletion marker. | Writing and reopening preserves the policies, normalized names and marker pattern. |
| LOCAL-02 | A local definition contains an unknown property, or the referenced key is missing. | The local catalog exposes a validation error. |
| LOCAL-03 | A replacement definition is dropped onto an existing one. | Installation requires explicit permission to replace it. |
| LOCAL-04 | A definition points outside its selected directory through an escaping path or symbolic link. | The directory rejects the external target. |

## Implementation
<!-- doc: id=local.implementation kind=implementation audience=developer -->
<!-- relates: LOCAL-01 LOCAL-02 LOCAL-03 LOCAL-04 -->

[LocalZoneDirectory](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectory.java#L54) discovers definitions directly below the selected directory and [LocalZoneDirectory](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectory.java#L180) constrains file resolution. [ZoneDefinitionStore](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneDefinitionStore.java#L78) uses strict local JSON parsing. [LocalFileImport](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/LocalFileImport.java#L146) prepares an import and distinguishes a replacement from a new file.

## Operations and recovery
<!-- doc: id=local.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: LOCAL-01 LOCAL-02 LOCAL-03 LOCAL-04 -->

Compare the exact directory, filename stem and JSON zone before diagnosing network access. Missing or malformed keys can fail locally. Avoid copying definitions over an open editor. Preserve the previous working directory until its replacement has passed validation and an authorized dry-run.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| LOCAL-01 | [LocalZoneDirectory](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectory.java#L96) | **Covered** · [LocalZoneDirectoryTest](../../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectoryTest.java#L54) · The test re-reads both the resulting values and the catalog count. |
| LOCAL-02 | [ZoneDefinitionStore](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneDefinitionStore.java#L78), [LocalZoneDirectory](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectory.java#L54) | **Covered** · [LocalZoneDirectoryTest](../../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectoryTest.java#L101) · Unknown fields at both record and zone level are covered. |
| LOCAL-03 | [LocalFileImport](../../dnscheck-fx/src/main/java/de/neitzel/dnscheck/fx/LocalFileImport.java#L146) | **Covered** · [LocalFileImportTest](../../dnscheck-fx/src/test/java/de/neitzel/dnscheck/fx/LocalFileImportTest.java#L48) · The test attempts installation without permission before accepting replacement. |
| LOCAL-04 | [LocalZoneDirectory](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectory.java#L180) | **Covered** · [LocalZoneDirectoryTest](../../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/LocalZoneDirectoryTest.java#L122) · The test covers key and zone references. |

The local clients bypass the service account database, group membership and session checks. The filesystem and server permissions determine actual access.
