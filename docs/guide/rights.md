# Operators, groups and rights

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=rights.task kind=task audience=user -->
<!-- relates: RIGHTS-01 RIGHTS-02 RIGHTS-03 RIGHTS-04 -->

**Explain why one operator can read a zone and another cannot**

1. Write down the exact owner and zone, for example `team.g/example.com`. Compare your effective rights with the operator and group details. A grant on `alice.u/example.com` names another catalog entry.

2. Check direct grants, group membership and ownership before adding a supplemental right. A zone writer can edit records, change the definition, delete it and reconcile that entry. A reader can inspect it.

3. Use a separate test account to verify access to one intended entry and denial on a same-named entry under a different owner. After removing membership, sign in again and repeat both checks.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| RIGHTS-01 | A collaborator holds supplemental read on one owner’s zone. | The same DNS name under a different owner remains inaccessible without another grant. |
| RIGHTS-02 | A member receives a group grant. | The effective rights summary identifies inherited access. |
| RIGHTS-03 | An operator is re-enabled after losing membership of the owning group. | Access derived only from that membership is lost. |
| RIGHTS-04 | The user interface receives a personal or group owner label. | The visible identifier and tooltip retain the correct owner kind. |

## Implementation
<!-- doc: id=rights.implementation kind=implementation audience=developer -->
<!-- relates: RIGHTS-01 RIGHTS-02 RIGHTS-03 RIGHTS-04 -->

[OperatorRightsService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorRightsService.java#L75) combines the admin right, derived ownership and supplemental rights. Personal ownership and membership in the owning group grant access without a stored per-zone grant. [RightsSummaryService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/RightsSummaryService.java) explains the sources. [OperatorRightsService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorRightsService.java#L115) additionally checks the target namespace for creation. The React catalog uses a shared [management flag](../../dnscheck-service/src/main/frontend/src/App.tsx#L106-L123) for several controls. The service evaluates each request separately.

## Operations and recovery
<!-- doc: id=rights.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: RIGHTS-01 RIGHTS-02 RIGHTS-03 RIGHTS-04 -->

If permissions seem inconsistent, compare **Account** rights against an admin’s operator details. Check the owner suffix, group names and target of every supplemental grant. Removing one source of access can leave another. CLI and desktop use the operating system’s file access and local credentials independently of these rights.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| RIGHTS-01 | [OperatorRightsService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorRightsService.java#L95) | **Covered** · [SupplementalZoneGrantsApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/SupplementalZoneGrantsApiTest.java#L145) · The fixture compares two scoped entries. |
| RIGHTS-02 | [RightsSummaryService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/RightsSummaryService.java) | **Covered** · [ManagementApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/ManagementApiTest.java#L195), [ManagementApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/ManagementApiTest.java#L258) · The assertions examine inherited and direct grant sources. |
| RIGHTS-03 | [OperatorRightsService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorRightsService.java#L260) | **Covered** · [AdminApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AdminApiTest.java#L257), [AdminApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AdminApiTest.java#L322) · The test observes a denied request after membership removal. |
| RIGHTS-04 | [dnscheck-service/src/main/frontend/src/ownerFolderDisplay.ts](../../dnscheck-service/src/main/frontend/src/ownerFolderDisplay.ts) | **Covered** · [dnscheck-service/src/main/frontend/src/ownerFolderDisplay.test.ts](../../dnscheck-service/src/main/frontend/src/ownerFolderDisplay.test.ts#L5) · The frontend tests distinguish user, group and malformed inputs. |

The controls and service checks have different granularity. Confirm the effective API response when diagnosing an absent control.
