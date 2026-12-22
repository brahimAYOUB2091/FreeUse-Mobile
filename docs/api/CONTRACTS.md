# Core Contracts

**Version:** 0.1 | **Status:** Draft

This document defines logical JSON contracts. Wire format and generated schema tooling will be finalized during implementation. All contracts are versioned.

## Task
```json
{
  "schema_version": "1.0",
  "task_id": "uuid",
  "workspace_id": "uuid",
  "user_goal": "string",
  "status": "created",
  "priority": "normal",
  "created_at": "RFC3339",
  "deadline": null,
  "plan_id": null
}
```

## Plan
```json
{
  "schema_version": "1.0",
  "plan_id": "uuid",
  "task_id": "uuid",
  "steps": [{
    "step_id": "uuid",
    "agent_id": "document",
    "capability_id": "document.create",
    "depends_on": [],
    "input": {},
    "risk_tier": "R1",
    "approval_required": false
  }]
}
```

## Tool invocation
```json
{
  "schema_version": "1.0",
  "invocation_id": "uuid",
  "task_id": "uuid",
  "step_id": "uuid",
  "connector_id": "local.documents",
  "capability_id": "document.create",
  "idempotency_key": "opaque-key",
  "arguments": {}
}
```

## Approval
Approval must bind to invocation intent:
```json
{
  "approval_id": "uuid",
  "invocation_id": "uuid",
  "action_digest": "sha256",
  "decision": "approved",
  "expires_at": "RFC3339"
}
```

## Event
Events are append-only records with event_id, task_id, step_id (optional), event_type, timestamp, actor, safe_payload, and correlation_id.

## API conventions
- JSON over HTTPS; WSS only for live event streaming.
- Prefix routes with `/v1`.
- Use RFC3339 UTC timestamps and UUID identifiers.
- Return structured error codes and correlation IDs.
- Validate all input and output schemas.
- Use idempotency keys for retryable writes.
- Never put secrets in URLs or error messages.
- Do not expose internal provider credentials to clients.

## Initial endpoints (proposal)
- `POST /v1/tasks`
- `GET /v1/tasks/{task_id}`
- `POST /v1/tasks/{task_id}/plan`
- `POST /v1/tasks/{task_id}/approvals`
- `POST /v1/tasks/{task_id}/cancel`
- `GET /v1/tasks/{task_id}/events`
- `GET /v1/connectors`
- `POST /v1/connectors/{connector_id}/authorize`
- `DELETE /v1/connectors/{connector_id}/authorization`

These endpoints are a proposal, not a deployed API.