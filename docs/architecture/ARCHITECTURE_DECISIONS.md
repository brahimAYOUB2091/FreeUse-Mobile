# FreeUse-Mobile — Architecture Decision Records

**Version:** 0.1 — Initial decisions

## ADR-001: Hybrid local/cloud operation
**Status:** Accepted  
**Decision:** Use a hybrid model. Keep core task state and suitable functions local; allow cloud AI and services when configured and authorized.  
**Reason:** Balance offline usefulness, capability, and user choice.

## ADR-002: Multiple AI providers
**Status:** Accepted  
**Decision:** Use provider adapters and a model router supporting multiple providers.  
**Reason:** Avoid hard dependency on one vendor and enable user choice and fallback. Provider-specific capabilities and data handling must be explicit.

## ADR-003: Local-first user data
**Status:** Accepted  
**Decision:** Store user operational data locally by default; make synchronization optional.  
**Reason:** Privacy, offline access, and user control.

## ADR-004: Open-source core with optional paid services
**Status:** Accepted  
**Decision:** Design for an open-source project with optional paid hosted services or premium capabilities.  
**Reason:** Keep self-hosting/local use possible while allowing sustainable hosted offerings.

## ADR-005: Final license
**Status:** Deferred  
**Decision:** Do not select a project-wide license yet. Evaluate MIT and Apache-2.0 alongside dependency licenses, contribution provenance, trademarks, and any hosted-service strategy.  
**Reason:** A license choice should follow an explicit legal and dependency audit.

## ADR-006: Android first
**Status:** Accepted  
**Decision:** Implement Android first while keeping core contracts platform-independent.  
**Reason:** Establish a usable mobile product before expanding to iOS and other clients.

## ADR-007: Integration strategy
**Status:** Accepted  
**Decision:** Prefer official APIs, OAuth, webhooks, MCP, and native platform APIs; use UI automation only where technically and policy-permitted.  
**Reason:** Reliability, security, and platform compliance.

## ADR-008: Agent orchestration
**Status:** Accepted  
**Decision:** Use a central orchestrator with specialized agents and an external permission/approval gate.  
**Reason:** Centralized task state and safety policy, with modular domain capabilities.

## Change process
Future decisions should be added as numbered ADRs with context, options, decision, consequences, and status. Superseded decisions should remain in history and link to their replacement.