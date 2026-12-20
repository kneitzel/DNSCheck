# Login and recovery

[Handbook](../README.md) · [Rules](#functional-specification) · [Checks](#verification-by-rule)

## Procedure
<!-- doc: id=access.task kind=task audience=user -->
<!-- relates: ACCESS-01 ACCESS-02 ACCESS-03 ACCESS-04 ACCESS-05 -->

**Enroll a second factor and prepare for lost access**

1. Start with the [bootstrap settings](../configure.md#admin-bootstrap). When the operator table is empty, specifying only one credential leaves bootstrap incomplete. On first login change the generated password. Keep bootstrap log output private.

2. Under **Account**, start MFA enrollment, set up the authenticator and retain the displayed recovery codes separately. Confirm with a valid code. Pending enrollment can be cancelled if setup was interrupted.

3. Verify a fresh login. A recovery code is single-use. If the second factor and recovery codes are unavailable, ask an administrator for MFA reset after identity verification, then enroll again.

## Functional specification

| ID | Precondition and action | Observable result |
| --- | --- | --- |
| ACCESS-01 | Submit valid credentials, log out, then reuse the session. | The prior session no longer grants access to protected resources. |
| ACCESS-02 | Cancel a pending enrollment or try to cancel an active enrollment. | Pending setup is cleared. Active enrollment rejects the cancellation. |
| ACCESS-03 | Sign in with a recovery code and use it a second time. | The code works once. A second attempt is rejected. |
| ACCESS-04 | An administrator resets the operator’s active enrollment. | Password sign-in works again and enrollment status is disabled. |
| ACCESS-05 | Exactly one production bootstrap credential is provided. | The credentials resolver returns no pair. The startup path warns and skips creation. |

## Implementation
<!-- doc: id=access.implementation kind=implementation audience=developer -->
<!-- relates: ACCESS-01 ACCESS-02 ACCESS-03 ACCESS-04 ACCESS-05 -->

[OperatorBootstrap](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorBootstrap.java#L57) checks existing operators. [OperatorMfaService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorMfaService.java#L71) separates pending setup, confirmation, cancellation and reset. [OperatorAuthService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorAuthService.java#L76) authenticates the operator before [AuthResourceImpl](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/AuthResourceImpl.java#L94) issues an HTTP-only cookie. Its requested lifetime is eight hours. [SessionService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/SessionService.java#L71) stores and looks up sessions in process memory. A restart loses this state.

## Operations and recovery
<!-- doc: id=access.troubleshooting kind=troubleshooting audience=operator -->
<!-- relates: ACCESS-01 ACCESS-02 ACCESS-03 ACCESS-04 ACCESS-05 -->

If the shell shows stale account data after a restart, reload it and authenticate again. Confirm the login identity before resubmitting any form. Repeated setup failure after an upgrade warrants a [schema check](../configure.md#database). Cancelling pending enrollment invalidates the pending setup. It cannot remove active MFA.

## Verification by rule

| Rule | Implementation | Evidence and limits |
| --- | --- | --- |
| ACCESS-01 | [AuthResourceImpl](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/api/AuthResourceImpl.java#L112), [SessionService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/SessionService.java#L83) | **Covered** · [AuthApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AuthApiTest.java#L104) · The API test expects logout success followed by 401. |
| ACCESS-02 | [OperatorMfaService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorMfaService.java#L125) | **Covered** · [CancelPendingMfaApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/CancelPendingMfaApiTest.java#L120), [CancelPendingMfaApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/CancelPendingMfaApiTest.java#L180) · The test reads the resulting status in both cases. |
| ACCESS-03 | [OperatorMfaService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorMfaService.java#L141) | **Covered** · [AccountMfaApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AccountMfaApiTest.java#L203), [AccountMfaApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AccountMfaApiTest.java#L230) · Separate requests use the same enrolled operator. |
| ACCESS-04 | [OperatorMfaService](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorMfaService.java#L168) | **Covered** · [AdminMfaResetApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AdminMfaResetApiTest.java#L154), [AdminMfaResetApiTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/AdminMfaResetApiTest.java#L190) · The test checks a fresh sign-in and the account status. |
| ACCESS-05 | [OperatorBootstrap](../../dnscheck-service/src/main/java/de/neitzel/dnscheck/service/auth/OperatorBootstrap.java#L57) | **Complete** · [OperatorBootstrapTest](../../dnscheck-service/src/test/java/de/neitzel/dnscheck/service/auth/OperatorBootstrapTest.java#L67) · [Production bootstrap](../../scripts/check-bootstrap.sh) (3637878, Linux ARM64, Temurin 25, production profile, isolated H2, scheduling off) · Username alone and password alone each produced one incomplete-bootstrap warning, zero operators and no generated password. Both settings created just the fixture operator. |

These checks cover API transitions and one-time recovery. They exclude delivery and storage of recovery material, browser session-expiry navigation and multiple service instances.
