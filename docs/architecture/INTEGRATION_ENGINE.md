# Integration Engine — Technical Design

**Version:** 0.1 | **Status:** Draft

## Goals
Provide a controlled, discoverable, auditable interface between agents and external services. Connectors expose narrow capabilities; agents never receive raw credentials or unrestricted network access.

## Connector model
Each connector package declares:
- stable `connector_id`, version, provider, supported platforms;
- authentication mode and requested scopes;
- capability IDs, input/output JSON schemas, side-effect classification;
- rate limits, timeout, pagination, idempotency support;
- data categories accessed and retention expectations;
- health-check and revoke behavior.

A capability is an allowlisted operation, not an arbitrary URL or command. Examples: `calendar.events.list`, `calendar.events.create`, `mail.messages.search`, `mail.drafts.create`.

## Execution pipeline
1. Resolve connector and capability from the registry.
2. Validate connector status, user identity, granted scopes, schema, and policy.
3. Classify risk and determine whether approval is required.
4. Obtain short-lived credential material from the secure credential vault.
5. Apply rate limits, timeout, and idempotency key where supported.
6. Execute through the provider adapter.
7. Normalize response and redact secrets.
8. Verify side effects through a read-after-write or provider receipt when possible.
9. Append an audit event and return a typed result.

## Authentication and secrets
Prefer OAuth 2.0 authorization code with PKCE for mobile public clients. Use least-privilege scopes, secure token storage, refresh-token rotation where supported, and explicit disconnect/revoke. Never embed provider secrets in the mobile binary. Hosted credentials, if introduced, must be isolated per user and encrypted.

## Connector interfaces
Conceptual interfaces:
- `ConnectorManifest`: metadata and capabilities.
- `AuthAdapter`: connect, refresh, status, revoke.
- `CapabilityExecutor`: validate and execute one declared operation.
- `WebhookVerifier`: verify signatures, timestamps, and replay protection.
- `ConnectorHealth`: readiness and provider diagnostics.

## Transport and webhooks
Use HTTPS with TLS. Verify webhook signatures and timestamps; reject replayed event IDs; enqueue events before processing; acknowledge only after durable acceptance. Webhook content is untrusted input and cannot approve actions.

## Error taxonomy
Normalize errors: authentication_required, permission_denied, invalid_input, rate_limited, provider_unavailable, timeout, conflict, unsupported, verification_failed, unknown. Include retryability and safe user guidance.

## Android and UI automation
Prefer official APIs, Android intents/content providers and user-mediated system flows where appropriate. UI automation is provider- and policy-dependent and must be explicitly declared. Do not promise universal app control or use Accessibility as an unrestricted autonomous agent mechanism.

## Testing
Contract tests, OAuth expiry/revocation tests, scope-denial tests, webhook replay tests, rate-limit tests, idempotency tests, prompt-injection tests, and provider sandbox integration tests.