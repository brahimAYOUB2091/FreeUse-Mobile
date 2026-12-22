# Android MVP baseline

## Scope
This increment establishes an Android application module, Compose entry point, task status vocabulary, and Room persistence primitives. It is a foundation, not a complete agent runtime.

## Toolchain
- Android Gradle Plugin 8.7.3
- Kotlin 2.0.21
- JDK 17
- compile/target SDK 35; min SDK 26
- Jetpack Compose BOM 2024.12.01
- Room 2.6.1 with KSP

## Current code
- MainActivity: minimal Compose shell.
- TaskStatus: canonical task lifecycle enum.
- TaskEntity, TaskDao, TaskConverters, FreeUseDatabase: local persistence model.
- TaskRepository: repository boundary.

## Next increments
1. Add database/application dependency wiring and ViewModel.
2. Add task creation/list UI and repository tests.
3. Add approval records and append-only execution events.
4. Add a WorkManager worker with idempotency and cancellation.
5. Add provider-neutral AI interfaces and a fake provider for tests.
6. Add CI build and unit tests.

## Known limitations
- No Gradle wrapper is committed yet; generate it using Android Studio or gradle wrapper.
- No device automation or accessibility service is included.
- No network, cloud sync, AI provider, or external integration is enabled in this increment.
- This increment has not been built in an Android SDK environment in this session.
