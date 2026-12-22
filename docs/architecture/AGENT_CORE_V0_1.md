# Agent Core v0.1

## Scope
Agent Core v0.1 adds a provider-neutral, deterministic intent-to-plan pipeline in the Android app. It deliberately does not claim to perform external actions.

## Pipeline
1. Validate and parse user text into a ParsedIntent.
2. Resolve a capability category using RuleBasedIntentParser.
3. Build an ExecutionPlan with an agent, capability, input, risk tier, and approval requirement.
4. Emit lifecycle events through AgentEventSink.
5. Execute only when a matching CapabilityExecutor is explicitly registered.
6. Require an ApprovalStore decision for approval-gated steps.
7. Stop if an executor is missing, execution fails, or the result is not verified.

## Initial routing
- task.organize -> personal / R0 / no approval
- document.create -> document / R1 / no approval
- research.search -> research / R1 / no approval
- personal.schedule -> personal / R2 / approval required
- communication.send -> business / R3 / approval required

The parser is a local heuristic baseline, not an LLM. Confidence is a routing hint and must not be treated as certainty.

## Safety
- No default executor is registered.
- No email, calendar, web, file, or device action is sent.
- Approval defaults to false.
- Missing executors produce an explicit no-action result.
- A production approval must be bound to an immutable action digest and expire.
- External content must be treated as untrusted input.

## Next
Add persistent plans/events/approvals, a human-readable plan review UI, a real provider adapter behind IntentParser, capability-specific executors with narrow permissions, and tests for routing, approval bypass prevention, cancellation, and verification.
