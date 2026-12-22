# Memory Architecture

**Version:** 0.1 | **Status:** Draft

## Purpose
Maintain useful, user-controlled context for task continuity without turning all conversation or connected data into permanent memory.

## Memory classes
- **Preferences:** stable user-approved choices.
- **Profile context:** user-provided facts needed for recurring workflows.
- **Project context:** goals, decisions, artifacts, and status scoped to a workspace.
- **Task state:** operational state, checkpoints, and dependencies; not semantic memory.
- **Ephemeral context:** short-lived context with expiry.

Sensitive data should be excluded by default unless the user explicitly requests a supported use and the product's privacy rules permit it.

## Record model
Each memory record includes: id, type, content, source/provenance, workspace_id, created_at, updated_at, expires_at (optional), confidence (where inferred), user_confirmation state, sensitivity label, and deletion status. Inferred memories must be distinguishable from user-confirmed facts.

## Storage and retrieval
Use local encrypted storage by default. Index only records eligible for retrieval. Retrieve by workspace, recency, relevance, and sensitivity policy. Keep source references so the user can inspect why a memory was used. Do not use memory from one workspace in another unless explicitly shared.

## Lifecycle
Capture candidate → validate policy → request confirmation when needed → store → retrieve for relevant task → allow inspect/edit → expire or delete. Memory must never independently authorize external actions.

## User controls
Users can view, correct, export, delete individual records, clear a workspace, or disable memory. Deletion must cover indexes, caches, and optional synchronized copies according to a documented retention policy. Explain limits when backups or external processors retain data temporarily.

## Sync
Synchronization is opt-in. Define conflict handling, end-to-end encryption feasibility, device identity, and remote deletion semantics before launch. Cloud sync must not silently enable cloud model processing.

## Safety and quality
Minimize collection, avoid sensitive inference, preserve provenance, handle contradictory facts by recency and confirmation rather than silently overwriting, and test cross-workspace isolation and deletion propagation.