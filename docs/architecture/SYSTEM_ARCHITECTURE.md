# FreeUse-Mobile — System Architecture

**Version:** 0.1 — Draft

## 1. Architecture goals

Deliver a modular agent platform with Android as the first client, local-first data, hybrid local/cloud execution, provider-neutral AI, explicit authorization, recoverable workflows, and versioned contracts for future clients.

## 2. Logical components

### Android client
- Kotlin and Jetpack Compose UI.
- Room/SQLite for local tasks, preferences, and execution metadata.
- Android Keystore for locally held credentials and encryption keys.
- WorkManager and suitable platform APIs for deferrable background work and reminders.
- Permission and approval UI; task timeline; artifact viewer.

### AI Core
- Intent Parser: converts user requests into structured intents.
- Context Builder: gathers only relevant, permitted context.
- Planner: creates a typed, dependency-aware plan.
- Orchestrator: assigns steps to specialized agents.
- Model Router: selects configured AI providers and handles fallback.
- Tool Registry: exposes declared connector capabilities and schemas.
- Execution Manager: runs, checkpoints, pauses, resumes, and cancels tasks.
- Result Verifier: checks outputs and external side effects.

### Agent layer
Personal, Business, Creative, Document, Spreadsheet, Research, and Device agents. Each agent implements a versioned contract described in AGENT_ARCHITECTURE.md.

### Integration Engine
Connector registry, capability discovery, authentication, secret handling, permission scopes, rate limiting, webhook intake, health checks, and revocation. Prefer official APIs, OAuth, webhooks, MCP, and native Android APIs. UI automation is a constrained fallback, not a universal guarantee.

### Optional cloud services
Model/API gateway, synchronization, webhook relay, and hosted orchestration may be added as opt-in services. Local task viewing and local functions must not depend on cloud availability.

## 3. Deployment modes

- **Local:** Android app, local database, local scheduling, and optional local model adapter.
- **Hybrid:** local state and suitable local operations with selected remote model or connector calls.
- **Cloud-assisted:** optional hosted services with explicit data-flow disclosure and user authorization.

## 4. Task lifecycle

`created → understood → planned → awaiting_approval → scheduled → running → verifying → completed`

Other terminal or control states: `failed`, `cancelled`, `paused`. Not every task uses every state. State transitions must be validated and persisted.

## 5. Execution reliability

- Give each task and step stable identifiers.
- Use idempotency keys for retryable side effects where supported.
- Persist checkpoints and execution events.
- Retry only classified transient failures and respect provider rate limits.
- Recover interrupted workflows without silently repeating non-idempotent actions.
- Distinguish attempted, accepted, completed, and verified outcomes.

## 6. Contracts and communication

Use versioned, typed contracts for tasks, plans, agent capabilities, tool calls, approvals, events, and artifacts. Use HTTPS for request/response and WSS only where live updates are needed. Validate schemas at trust boundaries. Keep platform-independent business logic separate from Android UI and OS adapters.

## 7. Security boundaries

External content is untrusted input. It cannot change system policy, authorize tools, or approve actions. Tool calls must pass capability, identity, scope, risk, and approval checks. Redact secrets from logs. Protect local data and transport. Record auditable execution events without unnecessarily storing sensitive payloads.

## 8. Android constraints

Background execution timing is subject to Android power and scheduling constraints; do not promise exact execution times where the OS cannot guarantee them. Use supported APIs and disclose limitations. Do not rely on Accessibility as an unrestricted autonomous control interface; comply with platform and distribution policies.

## 9. Observability

Record structured task/step events, duration, provider/connector status, approval decisions, verification result, and safe error categories. Provide user-visible history and diagnostic export with secret redaction.

## 10. Initial technology direction

Android: Kotlin, Jetpack Compose, Room, Keystore, WorkManager. AI core and optional services: language/runtime to be finalized after prototype and deployment evaluation. Provider adapters must isolate vendor-specific APIs. This document is a logical baseline, not a final infrastructure commitment.