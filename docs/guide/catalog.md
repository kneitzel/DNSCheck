# Service catalog and transfer

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=catalog.task kind=task audience=user -->
<!-- relates: CATALOG-01 CATALOG-02 CATALOG-03 CATALOG-04 -->

**Move one definition between owners**

1. Use the catalog to check the source owner, zone, nameserver and exact key path. Compare the [scoped layout](../migration-scoped-ownership.md) and check that the destination does not already contain this zone.

2. A personal owner or admin can transfer a personal definition. Only an admin can transfer a group definition. Check the chosen destination before confirming the transfer.

3. Inspect the new entry, grants, key reference and any clients using its former URL. Run a dry-run with the new owner. Confirm the old path is gone. Moving the definition leaves the key file in its existing namespace.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| CATALOG-01 | A scoped catalog contains valid JSON, broken JSON and a filename mismatch. | The listing identifies invalid entries and retains the valid one. |
| CATALOG-02 | A reader tries to change the nameserver or delete a zone definition. | Both requests are denied. |
| CATALOG-03 | A personal owner transfers the definition to a group. | The file moves and supplemental grants follow the entry. |
| CATALOG-04 | An ordinary group member attempts to transfer a group definition. | The transfer is denied and the source file remains. |

## Implementation
<!-- doc: id=catalog.implementation kind=implementation audience=developer -->
<!-- relates: CATALOG-01 CATALOG-02 CATALOG-03 CATALOG-04 -->

[ZoneCatalog](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneCatalog.java#L114) inspects each scoped file, including validation failures. [ZoneCatalog](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneCatalog.java#L59) skips invalid entries during bulk loading. [ZoneDefinitionMutator](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneDefinitionMutator.java#L137) relocates the definition and retains its key reference. [ZoneCatalogService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneCatalogService.java#L159) updates supplemental grants. Deleting the definition removes management of that entry without deleting the live DNS zone.

## Operations and recovery
<!-- doc: id=catalog.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: CATALOG-01 CATALOG-02 CATALOG-03 CATALOG-04 -->

Stop concurrent edits during a transfer. If it fails, compare both directories and the grant list before retrying. Do not assume filesystem writes and database changes can be rolled back together. Resolve a conflict at the destination explicitly. For a bulk migration follow the [backup and migration sequence](../migration-scoped-ownership.md#before-you-start).

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| CATALOG-01 | [ZoneCatalog](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneCatalog.java#L114) | **Covered** · [ZoneCatalogIntrospectionTest](../../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/zone/ZoneCatalogIntrospectionTest.java#L30) · Assertions inspect the valid owner and both errors. |
| CATALOG-02 | [ZoneCatalogService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneCatalogService.java#L109), [ZoneCatalogService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneCatalogService.java#L133) | **Covered** · [ZoneCatalogMutateApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneCatalogMutateApiTest.java#L123), [ZoneCatalogMutateApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneCatalogMutateApiTest.java#L156) · The API returns 403 for each request. |
| CATALOG-03 | [ZoneCatalogService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/zone/ZoneCatalogService.java#L159), [ZoneDefinitionMutator](../../dnscheck-core/src/main/java/de/neitzel/dnscheck/core/zone/ZoneDefinitionMutator.java#L137) | **Covered** · [ZoneOwnershipTransferApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneOwnershipTransferApiTest.java#L112), [ZoneOwnershipTransferApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneOwnershipTransferApiTest.java#L178) · The tests inspect both paths and renewed access. |
| CATALOG-04 | [OperatorRightsService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorRightsService.java#L134) | **Covered** · [ZoneOwnershipTransferApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/zone/ZoneOwnershipTransferApiTest.java#L159) · The test checks 403 and file existence. |

The transfer tests exercise service files and permissions. Include interrupted moves and key availability in deployment rehearsal.
