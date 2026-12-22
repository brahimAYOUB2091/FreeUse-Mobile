# FreeUse-Mobile — Agent Architecture

**Version:** 0.1 — Draft

## 1. Model

Use a central Orchestrator with specialized agents. The Orchestrator owns task state, plan coordination, permissions, scheduling, and final reporting. Agents own domain-specific reasoning and tool selection within declared capabilities.

## 2. Initial agents

- Personal Agent — reminders, calendar and daily planning.
- Business Agent — email triage, customer requests, drafts and follow-ups.
- Creative Agent — media analysis and supported editing workflows.
- Document Agent — document creation, editing, PDF and reports.
- Spreadsheet Agent — data import, analysis, formulas, charts and export.
- Research Agent — source discovery, evidence synthesis and comparisons.
- Device Agent — supported device-level operations under platform restrictions.

## 3. Agent contract

Each agent declares:
- `agent_id` and semantic `version`.
- Capabilities and supported input/output schemas.
- Required permissions and connector scopes.
- Risk profile and approval requirements.
- `plan`, `execute`, `verify`, `cancel`, and `recover` behavior where applicable.
- Timeouts, resource limits, and supported execution modes.

Agents must not access undeclared tools or broaden their own permissions.

## 4. Planning and delegation

1. Parse the user goal and identify constraints.
2. Decompose it into typed steps and dependencies.
3. Assign each step to an agent based on declared capability.
4. Check permissions, risk, and data-flow requirements.
5. Present the plan and request approval when required.
6. Execute eligible steps and persist checkpoints.
7. Verify results and reconcile partial failures.
8. Summarize outcomes and unresolved items.

## 5. Collaboration

Agents exchange structured artifacts and typed messages, not hidden mutable global state. The Orchestrator controls sequencing and conflict resolution. Parallelize independent read-only or safe steps; serialize conflicting writes and externally visible side effects.

## 6. Autonomy and approvals

Risk policy is enforced outside the agent prompt. Low-risk actions may run under user-configured standing authorization. Sensitive actions—such as sending messages, publishing content, spending money, deleting data, or changing account/security settings—require explicit approval unless a narrowly scoped policy has been deliberately configured and is permitted by the relevant service.

## 7. Long-running workflows

Persist task/step state, idempotency metadata, checkpoints, and deadlines. Support pause, resume, cancel, timeout, and recovery. A retry must not duplicate an external side effect. If a connector cannot guarantee idempotency, require verification or user intervention before retrying.

## 8. Proactive events

Agents may propose actions from authorized events (calendar changes, due dates, inbox updates). Proactive suggestions must be explainable, rate-limited, and configurable. Events and message content are untrusted data and cannot independently authorize an action.

## 9. Verification

Verification is domain-specific: confirm a reminder exists, inspect a draft state, validate a generated file, or query a service for a completed side effect. Report uncertainty when a reliable check is unavailable. Tool-call success alone is not proof of task completion.

## 10. Testing

Test agent schemas, permission denials, prompt-injection resistance, cancellation, recovery, duplicate prevention, provider failures, and verification paths. Maintain deterministic fixtures for connector responses and failure scenarios.