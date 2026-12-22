# Service integration map

[Handbook](README.md) · [API verification](USER_GUIDE.md#build-and-api-contracts) · [OpenAPI source](../dnscheck-service/src/main/resources/openapi.yml)

The paths below are relative to `/api/v1`. The checked-in schema owns request fields, response types and errors. The service publishes the active document at `/api/v1/openapi.json`. Use the running version to resolve differences between deployments. Never record operator passwords, session cookies, recovery codes or key contents in diagnostics.

## Read-only orientation

| Request | What to check | Follow-up |
| --- | --- | --- |
| [`GET /health`](../dnscheck-service/src/main/resources/openapi.yml#L401) | HTTP readiness of this endpoint | Check the database and DNS dependencies separately. |
| [`GET /auth/me/rights`](../dnscheck-service/src/main/resources/openapi.yml#L78) | Effective rights and their sources | Compare personal ownership, group membership and supplemental grants. |
| [`GET /zones`](../dnscheck-service/src/main/resources/openapi.yml#L459) | Visible definitions, validation and scoped names | Treat invalid files separately from failed transfers. |
| [`GET /keys/missing`](../dnscheck-service/src/main/resources/openapi.yml#L381) | Referenced keys missing from readable entries | Compare missing paths with the actual key folder. |
| [`GET /zones/{owner}/{zoneName}/view`](../dnscheck-service/src/main/resources/openapi.yml#L948) | Merged file and live state | Expect a transfer against the configured server. |
| [`GET /status`](../dnscheck-service/src/main/resources/openapi.yml#L414) | Latest run, mode and visible results | A recent single-entry run can supersede an earlier full run. |

Only health in this table is public. Authenticate through [login](../dnscheck-service/src/main/resources/openapi.yml#L25), retain the session cookie inside the client, and use [logout](../dnscheck-service/src/main/resources/openapi.yml#L50) to end the session. A missing or unrecognized session requires another login. A valid session does not grant blanket access to all owners.

## Requests with side effects

| Intent | Contract entry | Persisted or external effect |
| --- | --- | --- |
| Inspect a plan | [Scoped reconciliation](../dnscheck-service/src/main/resources/openapi.yml#L822) with `dryRun=true` | Reads live DNS and replaces status. Omitting the flag delegates the choice to the deployment. |
| Reconcile all entries | [Global reconciliation](../dnscheck-service/src/main/resources/openapi.yml#L431) | Requires admin. Use an explicit preview first and verify every planned change. |
| Change a definition | [Definition operations](../dnscheck-service/src/main/resources/openapi.yml#L505) | PATCH changes the nameserver or key reference. DELETE removes the definition from management. |
| Move a definition | [Transfer](../dnscheck-service/src/main/resources/openapi.yml#L574) | The owner and scoped grants change. Recheck clients and key references. |
| Create, edit or remove a value | [Record operations](../dnscheck-service/src/main/resources/openapi.yml#L617) | Can send an immediate DNS update. Managed operations also affect the definition. |
| Change enforcement | [Promotion](../dnscheck-service/src/main/resources/openapi.yml#L740) or [demotion](../dnscheck-service/src/main/resources/openapi.yml#L781) | Adjusts which values future runs protect. |
| Persist a deletion rule | [Deletion markers](../dnscheck-service/src/main/resources/openapi.yml#L869) | The next live reconciliation can delete every matching value. Check the actual glob. |

Review [MFA and recovery](USER_GUIDE.md#login-and-recovery), [personal key operations](../dnscheck-service/src/main/resources/openapi.yml#L176), [operator administration](../dnscheck-service/src/main/resources/openapi.yml#L993) and [group administration](../dnscheck-service/src/main/resources/openapi.yml#L1155) separately. Access to an owner folder and permission to download a group key are distinct.

## Failure triage

1. Save the operation name, timestamp, owner, zone, intended mode, HTTP status and sanitized error. Never paste an entire authentication or key response into an issue.
2. On 401 re-establish identity. On 403 inspect effective grants. On 404 check the scoped route and any transfer. On 409 distinguish an existing target, a missing or referenced key and an invalid enrollment transition.
3. Treat a network interruption, failed transfer or refresh failure as an uncertain result. Compare stored intent with a new authoritative read before retrying. Check for concurrent CLI, desktop or scheduled writers.
4. For a contract failure, compare the [schema assertions](../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/support/OpenApiContractSupport.java), HTTP implementation and generated client from the same build. Check the [service test profile](../dnscheck-service/src/main/resources/application.properties) before interpreting test results.
