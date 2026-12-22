# Technical Foundation Roadmap

**Version:** 0.1

## Phase 0 — Repository and engineering controls
- [x] Product requirements and architecture baseline.
- [x] Integration, security, memory, and contract design.
- [ ] Add license decision after dependency/provenance review.
- [ ] Add CI, code owners, issue templates, security policy, contribution guide.
- [ ] Define versioning and release process.

## Phase 1 — Android application shell
- Kotlin + Gradle + Jetpack Compose.
- Navigation, theme, app configuration, and accessible Arabic/English UI.
- Room database and migrations.
- Task list/detail/create screens.
- Unit and UI test setup.

## Phase 2 — Task engine MVP
- Typed task/plan/step models.
- Local task repository.
- State machine and event log.
- Planner interface with mock provider first.
- Approval policy and cancellation.
- Local reminders using platform-appropriate scheduling.

## Phase 3 — AI provider and agent runtime
- Provider interface and one initial provider adapter.
- Model routing configuration.
- Structured output validation.
- Orchestrator and one useful agent.
- Verification and safe failure handling.

## Phase 4 — Connector framework
- Connector manifest and capability registry.
- OAuth PKCE lifecycle.
- Credential vault and revocation.
- Connector sandbox tests and audit.

## Phase 5 — First end-to-end workflows
Prioritize local reminders and document generation before external email send or publishing. Add one connector only after its permission, security, and verification tests pass.

## Definition of done
A feature is done only when its requirements, tests, failure behavior, permission behavior, documentation, and user-visible status are complete. External side effects require verification or an explicit “unverified” status.