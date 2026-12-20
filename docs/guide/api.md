# Build and API contracts

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=api.task kind=task audience=user -->
<!-- relates: API-01 API-02 API-03 -->

**Check the connection before automating a workflow**

1. Follow the [installation guide](../install.md). Check `GET /api/v1/health` and fetch `GET /api/v1/openapi.json`. A health response does not test a transfer, database restore or update.

2. Open the published schema for the running build and the [integration map](../service-map.md). Use operations from that contract and an authenticated session for protected paths. The resources for a specific zone include the owner folder before the zone name.

3. Check `GET /api/v1/status` after login. A newly started process can report `never_run`. Request a dry-run for one test entry and check its scoped name and mode. Log out when done.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| API-01 | Request health without a session. | The endpoint returns success and the UP status. |
| API-02 | Read the service contract. | The status path uses session security and the login operation is public. |
| API-03 | Build a container from the four-module checkout. | The Maven model can discover the desktop module while the runtime image includes service and CLI. |

## Implementation
<!-- doc: id=api.implementation kind=implementation audience=developer -->
<!-- relates: API-01 API-02 API-03 -->

The [checked-in contract](../../dnscheck-service/src/main/resources/openapi.yml) drives Java server interfaces and the TypeScript client. [ReconciliationResourceImpl](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/ReconciliationResourceImpl.java#L38) handles health and status through the generated interface. The [frontend build](../../dnscheck-service/src/main/frontend/package.json) runs code generation before compilation. The [container build](../../Dockerfile) selects CLI and service with their core dependency.

## Operations and recovery
<!-- doc: id=api.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: API-01 API-02 API-03 -->

On unexpected response fields compare the running document, checkout and generated client. Rebuild both ends from the same revision. A 401 calls for a fresh login. A 403 after authentication needs a [rights check](rights.md). A 404 may indicate a former owner after transfer. Do not retry mutations until you have checked the resulting state.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| API-01 | [ReconciliationResourceImpl](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/ReconciliationResourceImpl.java#L38) | **Covered** · [AuthApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AuthApiTest.java#L125), [ReconciliationApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/ReconciliationApiTest.java#L80) · The service tests check both the value and response schema. |
| API-02 | [AuthResourceImpl](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/AuthResourceImpl.java), [dnscheck-service/src/main/resources/openapi.yml](../../dnscheck-service/src/main/resources/openapi.yml) | **Covered** · [AuthApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AuthApiTest.java#L139) · The test checks the session scheme name and both path entries. |
| API-03 | [Dockerfile](../../Dockerfile) | **Complete** · [DockerReactorTest](../../dnscheck-core/src/test/java/de/neitzel/dnscheck/core/build/DockerReactorTest.java) · [Image inspection](../../scripts/inspect-image.sh) (3637878, Docker on Linux ARM64, Temurin 25) · Reactor and packaging passed. The non-root process could read both non-empty JARs and execute the entrypoint. |

The response checks exercise the local service. Frontend unit tests and generated-client compilation are separate checks. An isolated deployment still needs HTTP, database, reverse-proxy and browser verification.
