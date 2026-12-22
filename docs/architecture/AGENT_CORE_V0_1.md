# Agent Core v0.1

## Scope
Agent Core v0.1 adds a deterministic, local intent-to-plan pipeline wired into the Android task creation flow. It does not yet use an LLM and does not perform external actions.

## Pipeline
1. The user adds a task in the Android task inbox.
2. TaskRepository creates a local task and returns its ID.
3. RuleBasedIntentParser classifies the text into a capability category.
4. DefaultAgentPlanner creates a plan with an agent, capability, input, risk tier, and approval requirement.
5. TaskViewModel exposes the latest plan to TaskScreen.
6. AgentOrchestrator can execute only if a matching CapabilityExecutor is explicitly registered.
7. Approval-gated steps require an ApprovalStore decision.
8. Missing executors, failed steps, and unverified results stop the run.

## Initial routing
- task.organize -> personal / R0 / no approval
- document.create -> document / R1 / no approval
- research.search -> research / R1 / no approval
- personal.schedule -> personal / R2 / approval required
- communication.send -> business / R3 / approval required

The parser uses basic English and Arabic keyword matching. Its confidence value is a routing hint, not a calibrated probability.

## Safety defaults
- The Android ViewModel registers an empty executor map.
- No email, calendar, web, file, or device action is sent.
- DefaultApprovalStore always returns false.
- Missing executors produce an explicit no-action result.
- A production approval must bind to an immutable action digest and expire.
- External content must be treated as untrusted input.

## Tests added
- Email request routes to communication.send.
- Arabic reminder routes to personal.schedule.
- PDF report routes to document.create.
- Blank input is rejected.
- Communication is R3 and approval-gated.
- Local task organization is R0.

## Known limitations
- Plans are currently in-memory previews; plans and events are not persisted yet.
- The event sink is currently a no-op.
- There is no LLM provider, capability implementation, or actual task execution.
- The test suite has been added but was not run in an Android/Gradle environment in this session.

## Next
Persist plans/events/approvals in Room, add a plan review and explicit approval UI, implement lifecycle-safe execution and cancellation, then add provider adapters and narrowly scoped capabilities with end-to-end tests.
