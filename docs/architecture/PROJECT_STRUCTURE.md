# Proposed Repository Structure

```text
FreeUse-Mobile/
├── android/
│   ├── app/
│   ├── core/
│   │   ├── model/
│   │   ├── database/
│   │   ├── security/
│   │   └── common/
│   ├── feature/
│   │   ├── tasks/
│   │   ├── approvals/
│   │   ├── agents/
│   │   └── settings/
│   └── integration/
│       └── android-platform/
├── core/
│   ├── contracts/
│   ├── orchestration/
│   ├── policy/
│   ├── agents/
│   └── providers/
├── connectors/
├── backend/
│   ├── api/
│   └── workers/
├── docs/
│   ├── requirements/
│   ├── architecture/
│   ├── api/
│   └── roadmap/
├── tests/
│   ├── contract/
│   ├── integration/
│   └── security/
└── scripts/
```

## Module boundaries
- Android UI depends on feature/domain interfaces, not provider SDKs.
- Domain models and contracts do not depend on Android framework classes.
- Provider adapters implement a stable model-provider interface.
- Connectors expose declared capabilities and never expose raw credentials to agents.
- Policy checks execute outside model-generated reasoning.
- Backend is optional for local-only workflows; no cloud dependency is assumed for local task storage.

## Implementation note
This is a target layout, not a claim that these modules have been implemented. Create modules incrementally with Gradle and build validation rather than generating empty modules prematurely.