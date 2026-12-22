# Security Architecture

**Version:** 0.1 | **Status:** Draft

## Security objectives
Protect user data and credentials; prevent unauthorized actions; constrain agents and connectors; make sensitive operations reviewable; and preserve user ability to stop, revoke, export, and delete.

## Trust boundaries
1. User interface and user approvals.
2. Orchestrator and policy engine.
3. Agent reasoning runtime.
4. Tool/connector execution boundary.
5. External services and content.
6. Local storage and optional cloud services.

External content, including email, web pages, documents, images, and tool output, is untrusted. It is data, never policy or authorization.

## Authorization
Every tool invocation must pass identity, connector status, capability allowlist, scope, input schema, risk classification, and approval-policy checks. Agents cannot self-approve or modify policy. Approval records bind to a specific action, parameters, target, and expiry; material changes invalidate approval.

## Risk tiers
- **R0 read-only/local:** low impact, within granted access.
- **R1 reversible local writes:** user-configured standing permission may be allowed.
- **R2 external communication or publication:** approval by default.
- **R3 financial, destructive, security/account changes:** explicit confirmation and stronger verification; deny by default until specifically supported.

Risk tiers are policy defaults, not a substitute for service terms or law.

## Secrets and data
Use Android Keystore-backed encryption for local secrets. Keep tokens out of source, analytics, crash reports, and logs. Redact authorization headers, refresh tokens, passwords, and sensitive payload fields. Encrypt network traffic; validate certificates using platform defaults and safe configuration. Cloud storage, if enabled, must use tenant isolation and encryption in transit/at rest.

## Prompt-injection defense
- Separate trusted instructions from untrusted content.
- Tool output cannot request or grant new permissions.
- Treat retrieved instructions as quoted data.
- Use typed tool schemas and strict allowlists.
- Require policy checks outside the model.
- Verify target, recipient, amount, and content before sensitive side effects.

## Audit and user controls
Record actor, task/step IDs, capability, approval reference, timestamp, outcome, and verification status. Avoid storing full sensitive content unless necessary and disclosed. Provide pause/cancel, connector revoke, memory controls, export, and deletion.

## Incident response
Provide a kill switch to stop queued and cancellable work; invalidate affected credentials; preserve minimal security audit evidence; and communicate failures without exposing secrets.

## Secure development
Threat-model new connectors and high-risk capabilities. Pin dependencies, scan vulnerabilities and secrets, review permissions, use signed releases where feasible, and test authorization bypass, replay, injection, data leakage, and recovery. Report security issues through a documented private channel before public disclosure.