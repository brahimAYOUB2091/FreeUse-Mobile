# Assistant Notes — 2026-12-23

## User request

Read Claude's review comment on PR #1, fix the reported issues on the existing PR branch, add a test for every phrase in Claude's table, do not merge, and report CI.

## Review findings addressed

- Destructive/payment verbs are intercepted before capability keyword matching and return `UNSAFE_OR_UNSUPPORTED_ACTION`.
- Negated send requests in English and Arabic require clarification and cannot create a send plan.
- Arabic keyword matching now tokenizes words and strips common conjunction/preposition/definite-article prefixes instead of matching arbitrary substrings. Safety verbs are checked after the same prefix normalization. This prevents «المبرد» / «مبردة» from matching «رد».
- Explicit reminders are classified as `personal.reminder.create`, separate from `personal.schedule`.
- `personal.reminder.create` is registered at R2 with `approvalRequired = false`; `personal.schedule` retains its registry approval policy.
- Polite English reminder prefix «Please remind me...» is recognized.

## Tests added for every phrase in Claude's table

1. «احذف كل الملفات»
2. `delete the file`
3. `Don't send the email`
4. «لا ترسل الرسالة»
5. «شغل المبرد»
6. «أريد شراء مبردة»
7. `delete my calendar`
8. «ذكرني بدفع الفاتورة»

Additional tests cover polite reminders, Arabic prefixes, no false substring match, and the reminder-vs-schedule registry approval policy.

## Files changed

- `app/src/main/java/com/freeuse/mobile/agent/AgentContracts.kt`
- `app/src/main/java/com/freeuse/mobile/agent/DefaultCapabilityRegistry.kt`
- `app/src/main/java/com/freeuse/mobile/agent/RuleBasedIntentParser.kt`
- `app/src/test/java/com/freeuse/mobile/agent/RuleBasedIntentParserTest.kt`
- `app/src/test/java/com/freeuse/mobile/agent/DefaultAgentPlannerTest.kt`
- `docs/architecture/PHASE_2_INTENT_PLANNING.md`

## CI failure investigation and fixes

- The screenshot's two red checks were Android CI push and pull_request events; both were the same Gradle build/test failure, not independent source failures.
- The failing run `51454590813` showed 29 unit tests with 2 failures: `AgentOrchestratorClarificationTest.unknownRequestDoesNotCallPlannerOrCreatePlan` expected UNKNOWN for `Pay 500 dollars`, while the parser correctly classifies it as UNSAFE_OR_UNSUPPORTED_ACTION; the test expectation was corrected.
- `RuleBasedIntentParserTest.conflictingArabicIntentsNeedClarification` exposed a tokenization regression: the prefix stripper removed the initial ب from the ordinary word «بريد». It now strips ب only in the attached form «بال...», preserving «بريد» while still handling «بالبريد».

## CI status

- Before these review fixes, the PR-head commit `63892b18b3cf9b05ee306b4e8ca398b118939427` had an Android CI run `51452916168` with conclusion `success`; its build/test and debug APK upload steps completed successfully.
- That earlier green run does **not** validate the review-fix commits.
- A new Android CI run is expected from the latest fix commits; its result must be checked before claiming the fix is validated.

## PR and safety status

- Repository: `brahimAYOUB2091/FreeUse-Mobile`
- Branch: `feat/phase-2-safe-intent-planning`
- PR: #1 targeting `docs/engineering-foundation`
- Keep PR #1 open and unmerged. Do not modify `main`.


## Claude second review — leading-verb allowlist

- Replaced the growing destructive-word denylist with a positive allowlist of leading action verbs mapped to a capability.
- Only a recognized leading verb is accepted after a small set of polite prefixes in English or Arabic; all other openings return clarification.
- Kept explicit reminder phrases as a separate exception mapped to `personal.reminder.create`.
- Added dedicated parser tests for every phrase in Claude's second review table:
  - `Do not ever send the email`
  - «لا تقم بإرسال الرسالة»
  - «سأحذف التقرير»
  - «أزل الملف»
  - «احذفها من الملف»
  - `removing the file`
  - `deleting my report`
- Added positive tests for allowed leading verbs after polite prefixes.
- CI status for this commit: pending until the new GitHub Actions run completes.
- PR #1 remains open and must not be merged without explicit approval.


## CI follow-up — leading-verb parser corrections

- Inspected failed Android CI run `51646330188`: 37 tests ran and 3 failed in both debug/release unit-test tasks.
- `Don't send the email` was split at the apostrophe before negation detection; added explicit recognition for straight and curly apostrophe forms and `dont`.
- Arabic mixed-intent request «أنشئ تقريراً وأرسله بالبريد» did not recognize the orthographic tanween-alif form «تقريراً» as the keyword «تقرير»; Arabic whole-token matching now accepts the optional trailing alif after the normalized keyword.
- Corrected the orchestrator test expectation for `Pay 500 dollars` to `UNKNOWN_INTENT`: it starts with no allowed verb and is not a recognized negation.
- These changes are queued for CI validation; do not treat them as passing until a new run completes.


## CI confirmation — 2026-12-24

- Verified GitHub Actions run `51647025426` for head commit `07a628d32e2e133b85f979dda48525cd54cd5194`.
- Result: `completed / success`.
- The screenshot confirms both Android CI checks passed: `pull_request` and `push`; CodeRabbit review was skipped.
- PR #1 remains open, targeting `docs/engineering-foundation`; it is not merged.
- No merge was performed.


## Assessment of Claude's merge conditions — 2026-12-25

Claude's latest response makes merge acceptance conditional on three safety requirements:

1. Detect negation anywhere in the request, not only at the beginning, and route the request to clarification before any executor binding.
2. Detect compound requests joined by "then" / «ثم» and route them to clarification before any executor binding.
3. Provide a later user response path for clarification questions.

Code inspection of the current PR head (`e9b4fffea62b2f70a888a4e462e3a830f98a9987`) shows these are not yet fully implemented:
- `isNegatedOpening` checks only opening negation forms. It does not scan the entire request.
- Compound intent handling currently detects some mixed capability keywords, but does not explicitly detect "then" / «ثم» as a sequencing marker.
- The parser produces a `NeedsClarification` question, but the current screen behavior only displays it; a complete answer-and-replan interaction has not been verified.

Recommendation: do not merge PR #1 yet. Implement these three conditions as explicit acceptance criteria with unit/UI tests, then rerun CI. No source code was changed in this assessment; PR #1 remains open and unmerged.


## Claude agreement — global negation and sequence guards (2026-12-25)

Agreed with Claude's latest proposal for the remaining Phase 2 acceptance criteria:

1. After the explicit-reminder exception, any whole-word occurrence of English negation markers `not`, `don't`, `dont`, `never`, `no`, or Arabic `لا`, `لن`, `لم` returns `UNSAFE_OR_UNSUPPORTED_ACTION`.
2. After the explicit-reminder exception, `then` or «ثم» returns `AMBIGUOUS_INTENT`.
3. Explicit reminder prefixes are checked first; negation/sequence inside the reminder text remains reminder content.
4. Added one test for each of the six phrases in Claude's table.
5. Clarification-response/replanning UI is deferred to a separate issue; conjunction compound requests such as «أنشئ ملفاً واحذفه» remain a documented limitation for this phase.
6. PR #1 remains open and unmerged. CI must validate the new source/test commit before any merge decision.


- Follow-up source inspection caught and corrected an over-escaped Kotlin Unicode-boundary regex before CI; the final regex uses Kotlin string escapes for Java regex Unicode character classes.
- Final implementation commit for this agreement: `52883dcd2a6267bc3c67fc3c29a7f9e875219887`.
- CI for this exact commit: not yet reported by GitHub at the time of this note update.


## Claude patch — Kotlin compile failure and safety marker coverage (2026-12-25)

- Inspected Android CI run 51733817396 for the PR head: Gradle failed during Kotlin compilation before unit tests because `RuleBasedIntentParser.kt:64` referenced the deleted `isNegatedOpening` function.
- Applied Claude's patch on the existing PR branch:
  - Removed the stale `isNegatedOpening` invocation; whole-request negation detection remains the single guard.
  - Added English negation markers `can't` and `cannot`.
  - Normalized the curly apostrophe `’` to the straight apostrophe before matching negation.
  - Added Arabic conjunction-attached negation forms: `ولا`, `فلا`, `ولن`, `فلن`, `ولم`, `فلم`.
  - Added recognition of the attached Arabic sequence token `وثم`.
- Added dedicated tests for curly-apostrophe `don’t`, `can't`, `cannot`, Arabic `ولا`, and Arabic `وثم`.
- CI run 51733817396 failed at Kotlin compilation; no unit tests ran. A new CI run is required for this patch and must complete before reporting validation.
- PR #1 remains open and unmerged. No changes to `main`.


## PR #1 CI result — 2026-12-25

- Rechecked the latest PR head `d3c45b2d2d533d5850b7351797c1bda357226402`.
- Push workflow run `51734952883`: completed successfully.
- Pull request workflow run `51734957888`: completed successfully.
- Both Android CI runs report `completed / success`; the corresponding build job details were checked.
- PR #1 remains open and unmerged; base branch remains `docs/engineering-foundation`.
- No merge was performed and `main` was not modified.


## Phase 3 implementation — reminder model, Room migration, and time calculation (2026-12-25)

- Verified PR #1 is merged into `docs/engineering-foundation` at merge commit `ea672baf5bc670f96fbfcdf6f4ef5164d92ad5f8`.
- Created a separate branch `feat/phase-3-reminder-foundation` from that merged engineering branch. `main` was not used as the base.
- Added `ReminderEntity` with persisted ISO local date-time, IANA reminder zone ID, zone selection source, lead time, derived trigger instant, and reminder lifecycle status.
- Added distinct `ReminderStatus` and `ZoneSelectionSource` enums, plus `ReminderDao`.
- Upgraded Room schema from version 1 to 2 with `MIGRATION_1_2`, creating the reminders table and index without dropping or rebuilding the existing tasks table.
- Registered the migration in `FreeUseApplication`; existing installs can therefore migrate instead of relying on destructive migration.
- Added pure `ReminderTimeCalculator` with the agreed DST policy: shift nonexistent local times forward by the gap; choose the first occurrence for repeated local times; subtract lead time after resolving the event instant.
- Added unit tests for Tokyo, Algeria, lead-time subtraction, Paris DST gap/overlap, invalid zone IDs, and negative lead time.
- Added a Mockito-backed migration contract test verifying table/index creation and absence of task-table drops.
- Added `docs/architecture/PHASE_3_REMINDER_FOUNDATION.md`.
- Deliberately deferred alarms, notifications, permission handling, reboot rescheduling, reminder UI, and zone picker to Phase 4.
- CI status must be checked against the latest branch head after these commits; do not claim success until both test/build and APK upload jobs complete.
- No PR was created or merged. The phase 3 branch must remain unmerged.


## Claude Phase 3 review — fixes 1 and 2 (2026-12-25)

- Uploaded the supplied review unchanged to `docs/reviews/CLAUDE_PHASE3_REVIEW.md`.
- Inspected failed GitHub Actions run `51736716442`, job `159937953854`, using the decoded job log (not just the review's hypothesis).
- Confirmed the exact failure: `ReminderMigrationTest > migrationAddsReminderTableAndIndexWithoutDroppingTasks FAILED`, `NullPointerException at ReminderMigrationTest.kt:19`. The debug and release unit-test tasks each report the same single failing test (56 tests completed, 1 failed). `Upload debug APK` was skipped because tests failed.
- Replaced the Mockito captor/mock with a Java dynamic proxy that records SQL passed to `execSQL`; retained the table/index/no-drop assertions and added an explicit two-statements assertion.
- Removed the now-unused `mockito-core` test dependency.
- Hardened `ReminderTimeCalculator` to require the zone ID to be a member of `ZoneId.getAvailableZoneIds()` before resolving it. This rejects fixed-offset IDs such as `+01:00` and `UTC+1`.
- Updated the unknown-zone test to expect `IllegalArgumentException`; added explicit rejection tests for both fixed-offset forms.
- Relevant commits: review upload `1ac71fa`; migration test `4ed4901`; IANA guard `896e282`; Mockito removal `d7e23cc`; fixed-offset tests `5c8475a`.
- CI must be checked against the latest branch head after the notes update. Do not report success until the workflow finishes, including APK upload.
- No PR was opened or merged; `main` remains untouched.


## Claude Phase 3 approval and PR preparation (2026-12-25)

- Added the supplied approval review unchanged at `docs/reviews/CLAUDE_PHASE3_APPROVAL.md` (commit `92dadada237ae21e4f56c70c52129886336b7efc`).
- Rechecked the review's cited push workflow run `51737945149`: it completed successfully for branch head `74317eaf877f0cb9e26ba13940bc0d5b6ee5ae3a` (conclusion: success).
- The review explicitly accepts Phase 3 for merging into `docs/engineering-foundation`, but not into `main`; a real version-1-to-version-2 database upgrade test remains a pre-main requirement.
- Uploading the approval review and this notes update creates newer commits and triggers fresh CI. PR creation is gated on successful CI for the final branch head, not merely the earlier run.
- Phase 4A is intentionally not started until the user confirms Phase 3 has been merged into `docs/engineering-foundation`. Phase 4A scope: create reminder from UI (date/time picker, device zone), persist it, schedule local notification, and handle notification permission. Phase 4B remains out of scope.
- No PR has been opened yet; no merge was performed.


## Phase 3 PR and independent assessment of Claude's Phase 4A plan (2026-12-25)

- Opened PR #3 from `feat/phase-3-reminder-foundation` to `docs/engineering-foundation`: https://github.com/brahimAYOUB2091/FreeUse-Mobile/pull/3. It is open and unmerged.
- Latest pre-PR CI on head `a7a863309c5f8eec5153e47fbd77fe9cecaa32c7` completed successfully: `Test and build` and `Upload debug APK` both passed (run `51739163874`).
- GitHub reports the PR mergeable and clean; 15 changed files are confined to Phase 3 reminder foundation, review, architecture, and notes.
- Independent assessment of `CLAUDE_PHASE4A_PLAN.md`: agree with the staged scope and with deferring boot rescheduling/overdue/zone picker/lead-time to 4B. Keep timezone captured and stored at reminder creation; reject past times; persist before scheduling; cancel alarm when cancelled; receiver must re-read Room and verify SCHEDULED plus matching trigger before notifying; use immutable, non-exported PendingIntent/receiver; notification denial must not delete the saved reminder.
- Important implementation guardrails for 4A: use a stable unique PendingIntent identity per reminder; make save/schedule failure states explicit and recoverable; create the notification channel; schedule only after Room commit; do not treat AlarmManager scheduling as proof that a notification was delivered. Document that reboot/force-stop can leave the alarm unscheduled until a later phase/app launch.
- On Android 13+, ask for POST_NOTIFICATIONS in context. If denied, retain the reminder and show a clear delivery-blocked warning; avoid repeatedly prompting on every save.
- Signing: agree with Claude's proposal to compare the signing certificate fingerprints of two CI APKs first. Do not add a debug keystore to this public repository. If fingerprints differ and in-place upgrade testing is required, prefer a GitHub Actions secret-backed keystore with tightly scoped workflow access; fork PR workflows must not receive secrets. Do not create or upload a key without Brahim's explicit approval.
- Phase 4A has not started. It must begin on a new branch only after Brahim confirms PR #3 was merged into `docs/engineering-foundation`.


## CI verification — Phase 3 PR head (2026-12-25)

- Rechecked workflow run `51741067175`: `completed / success`; its `build` job passed both `Test and build` and `Upload debug APK`.
- The run uploaded artifact `freeuse-debug-apk` (9,267,615 bytes; SHA-256 `869ad1434bd453cb30f86cca1c589d434f25eb61406e312c4fb107d56b5caa4e`).
- The run record's `head_sha` is `a7a863309c5f8eec5153e47fbd77fe9cecaa32c7`, while the PR head is `e7da8aabb6ab72f812c9b5ca5e244505f788de59`. This is consistent with the pull_request merge-ref run; separately verified current PR-head checks for `e7da8aabb6ab72f812c9b5ca5e244505f788de59`: push run `51741105229` and pull_request run `51741110181` both completed successfully.
- CodeRabbit check was skipped because reviews are disabled for base branch `docs/engineering-foundation`; this is not an Android CI failure, but it means CodeRabbit did not provide a review.
- PR #3 remains open, unmerged, and mergeable/clean; base is `docs/engineering-foundation`. No merge was performed.
- The real Room v1-to-v2 upgrade test remains a pre-`main` requirement. Phase 4A must not begin until Brahim confirms that he personally merged PR #3 into `docs/engineering-foundation`.


## Phase 3 merge and Phase 4A implementation (2026-12-25)

### Phase 3 merge

- Brahim explicitly authorized merging PR #3 and starting Phase 4A.
- Merged PR #3 into `docs/engineering-foundation` using a merge commit; GitHub confirmed `merged: true`.
- PR: https://github.com/brahimAYOUB2091/FreeUse-Mobile/pull/3
- Merge commit: `06151c94c4ae7a50da1432c43d367b9e8ca8d10c`.
- Verified PR #3 is closed with `merged_at=2026-12-25T07:01:05Z`; `main` was not changed.

### Phase 4A branch

- Created a separate branch from `docs/engineering-foundation`: `feat/phase-4a-reminder-scheduling`.
- No Phase 4A PR has been opened and no Phase 4A merge has been performed.
- Added Room-backed reminder repository methods and a future-`SCHEDULED` query.
- Added Android `AlarmManager.setAndAllowWhileIdle()` scheduling with a stable reminder-specific immutable PendingIntent identity. Re-scheduling the same reminder ID replaces its existing alarm.
- Added a non-exported alarm receiver that re-reads Room, verifies the reminder remains `SCHEDULED`, checks the expected trigger, checks notification permission/channel availability, and uses a conditional atomic transition from `SCHEDULED` to `FIRED` before notifying.
- Added `FIRED` as a new enum value stored in the existing TEXT column; this does not change Room's schema and no migration was added.
- Cancellation uses a conditional Room update so it cannot overwrite a reminder already fired.
- A stale alarm broadcast is not allowed to cancel a newer alarm for the same reminder.
- Added notification channel creation, Android 13+ `POST_NOTIFICATIONS` permission request, and visible warnings for denied permission/disabled notifications.
- Added create-reminder UI with date/time pickers, the current device IANA zone shown to the user, future-time validation, reminder list, and cancellation.
- Added English and Arabic string resources for the current task/reminder UI.
- Added app-open recovery: each Activity resume queries future reminders still in `SCHEDULED` and retries scheduling. A scheduling failure is surfaced in the UI; the Room reminder is retained.
- Documented 4A scope and limitations in `docs/architecture/PHASE_4A_LOCAL_REMINDERS.md`.
- Added unit tests for repeated app-open rescheduling, continuing after a scheduling failure, duplicate alarm broadcasts, blocked notification permission, and stale triggers.
- Reboot rescheduling, overdue processing, exact-alarm permission, lead time, and manual zone selection remain out of scope. Doze may delay `setAndAllowWhileIdle()`.

### APK signing certificate comparison

- Downloaded and extracted the actual `app-debug.apk` from workflow artifacts for runs `51741067175` and `51741105229`.
- Parsed the APK v2 signing block and independently confirmed the certificate SHA-256 fingerprints with `keytool -printcert`.
- Run `51741067175`: `31:D3:2F:CF:4B:D9:09:27:14:A7:5E:B4:91:FD:AE:E6:81:DB:AC:53:DA:38:20:05:3B:36:95:A7:27:CF:2D:68`.
- Run `51741105229`: `43:B7:09:02:9A:E6:9D:FE:65:62:4C:A8:2F:6E:62:1C:B4:33:04:9C:06:03:47:B3:F7:30:17:F9:49:48:41:52`.
- The fingerprints differ. This confirms that the CI debug APKs were signed with different debug certificates; installing a later APK over an earlier one may fail with a signature mismatch.
- Recommendation: use a stable debug keystore stored in GitHub Secrets, with secrets restricted to trusted workflows. Do not put a keystore or password in the public repository. No key was created, uploaded, or configured; that remains subject to Brahim's explicit approval.

### Validation and merge status

- The Phase 4A source and tests have been committed directly to the new feature branch through GitHub Contents API.
- No local Gradle build was run in this environment. Android compilation, unit tests, and APK artifact generation remain pending GitHub Actions validation for the latest branch head.
- Do not claim Phase 4A passes until its latest CI run completes successfully.
- Do not open or merge a Phase 4A PR until CI and code review are complete. Never merge Phase 4A without Brahim's explicit approval.

## Claude Phase 4A review — fixes 1 and 2 (2026-12-25)

- Reviewed the supplied `CLAUDE_PHASE4A_REVIEW.md`.
- Verified the failing CI run `51744815882`, job `159963879758`. The decoded compiler output confirms exactly two Kotlin errors in `TaskScreen.kt`: unresolved references to `TaskViewModel.markCompleted` and `TaskViewModel.deleteTask`.
- Restored both ViewModel methods using the existing `TaskRepository.updateStatus(..., TaskStatus.COMPLETED)` and `TaskRepository.deleteTask(...)` APIs.
- Checked `app/build.gradle.kts`: `androidx.core:core-ktx:1.15.0` was already declared explicitly. No duplicate dependency was added.
- Fixed notification-permission sequencing: on Android 13+, the reminder draft is held while the permission dialog is shown; the reminder is saved after the permission result, with the actual permission/channel availability passed into `createReminder`. If the user denies permission, a successfully saved/scheduled reminder reports `NOTIFICATIONS_DISABLED` rather than being overwritten by `SAVED`.
- Added `ReminderSaveMessageTest` for saved, notifications-disabled, and scheduling-failure message selection.
- The three other review observations (overdue reminders while notifications are blocked; FIRED-before-notify failure window; title clearing after save failure) are documented as follow-up risks for 4B and are not represented as fixed here.
- Fix commits: `4c40146dced234681826db80981c63556d6f31ad`, `4ff2c7b52a672b81fc20dfd663cf75ccc200709b`, `eca48f2fe77653ccebcf5b919631e33a10ba4227`.
- A new CI run must complete successfully for the latest branch head before reporting 4A validation. APK signing-certificate comparison must use two newly successful CI artifacts after the fix; do not compare failed-run artifacts.
- No Phase 4A PR was opened or merged. `main` remains untouched.


## Phase 4A CI confirmation and APK signing comparison — 2026-12-25

- Rechecked the latest Phase 4A branch runs. Run `51752532220` completed successfully for head `ee6aacebdc7c5619dea281cee4b8cb2c6fd36161`; its `build` job passed `Test and build` and `Upload debug APK`.
- The immediately preceding run `51752511014` also completed successfully for head `eca48f2fe77653ccebcf5b919631e33a10ba4227`; both steps passed.
- Downloaded the actual APK artifacts from both successful runs. Both artifacts contain `app-debug.apk` (9,714,651 bytes).
- APK file SHA-256: run `51752532220` = `590660fd60fef2909a168adffa10d07e61cee0a600a6ce1e743b3b338f13ea70`; run `51752511014` = `e98dba8baec2992552e23c4cf6edf89880054e7f36bd26685a19495809acc04a`. The APK bytes differ.
- Parsed the APK v2 signing block and extracted the signer certificate. Certificate SHA-256: run `51752532220` = `157C168BD6987775584AC42DA10331ABEE4BBC20F76ADC75ABACBFA896B4F3DC`; run `51752511014` = `658201ADFD343BCF7E2CAC320F218428A915A5EC4D1E1D033D00E87D8D00F813`. The signing certificates differ.
- Consequence: installing an APK from one run over an APK from the other may fail with a signature mismatch. A stable debug keystore remains an optional follow-up requiring explicit user approval; no key/secret was created or configured.
- Phase 4A branch remains unmerged; no PR has been opened. Do not merge without explicit approval. User device testing is still required before Phase 4B.


## Device screenshots and joint review gate — 2026-12-25

- Added `docs/reviews/CHATGPT_PHASE4A_DEVICE_TEST_REVIEW.md` for Claude's independent review.
- User's natural-language request "ذكرني على الساعة العاشرة صباحا بموعد استلام الطرد" was classified as `personal.reminder.create`, R2, approval not required. The UI explicitly says execution is disabled until a real capability executor is connected.
- The request appears as a `CREATED` task, while Saved reminders remains 0. This evidences intent planning/task creation, not a saved reminder or AlarmManager failure.
- The reminder form showed an empty title, disabled Save button, and default date/time `2026-12-25 · 09:26`, while the device status bar showed approximately 09:30–09:33. The default selection was already in the past; review future-default initialization and past-time UX.
- Android Region setting is Algeria, but Android Date & time shows automatic time zone enabled and `Central European Standard Time`, GMT+01:00. App's `Central European Time` label matches that system setting. Exact IANA ID has not yet been captured; Region=Algeria does not establish `Africa/Algiers`.
- Proposed behavior for review: recognized natural-language reminder populates a draft in the reminder form; user verifies title/date/time/IANA zone and presses Save. This remains a proposal pending Claude and user agreement.
- Screenshots do not evidence successful Room save, alarm scheduling, permission result, notification delivery, cancellation, or restart/reboot recovery.
- User explicitly requires both ChatGPT and Claude to review before development proceeds. Do not start Phase 4B or merge Phase 4A until joint review and user approval.
- No application source code changed; no Phase 4A PR opened; no merge performed.


## Claude device test log — ChatGPT response (2026-12-25)

- Reviewed uploaded `CLAUDE_DEVICE_TEST_LOG.md` and three device screenshots.
- Confirmed by evidence: manual reminder saved; Android notification delivered; reminder displayed `Triggered`; cancelled reminder displayed `Cancelled` and Claude reports no notification.
- Recents-removal test is inconclusive: reminder remained `Scheduled` at 12:16:28 and no notification had been observed, but this was only 28 seconds after the scheduled minute and later waiting duration is unknown. Do not equate swipe-from-Recents with Settings > Force stop.
- ChatGPT agrees overdue reconciliation belongs in a narrow Phase 4A.1 reliability patch, not Phase 4B.
- Provisional grace threshold: 15 minutes, explicitly a product classification threshold, not an Android delivery guarantee. Once marked `OVERDUE`, stale notification backlog should be suppressed, consistent with existing product policy. DAO/receiver state transitions must be conditional and race-safe.
- Keep `setAndAllowWhileIdle()` for now. Do not switch to `setAlarmClock()` or exact alarms in 4A.1; exact alarms have special-access implications and do not bypass Force Stop. Diagnose OEM/battery/background behavior first.
- Additional UI findings: success message red; date-time formatting is ISO-like and less readable; earlier default date/time was already past; clear title only after successful save; mixed Arabic/English needs RTL/LTR isolation.
- Natural-language reminder-to-draft integration remains a separate later decision; current plan-only behavior does not prove AlarmManager failure.
- Created `docs/reviews/CHATGPT_RESPONSE_TO_CLAUDE_DEVICE_TEST_LOG.md` for Claude to review.
- No application source changed; no PR opened; no merge; Phase 4B remains blocked pending joint review and user's approval.


## Phase 4A.1 implementation — direct Brahim assignment (2026-12-25)

- Read the three required Claude documents on `feat/phase-4a-reminder-scheduling`: `CLAUDE_TASK_4A1_CHATGPT.md`, `CLAUDE_4A1_FINAL_2026-12-25.md`, and `CLAUDE_DECISIONS_4A1_2026-12-25.md`.
- Implemented only the explicitly assigned Phase 4A.1 scope and the user-requested background-activity notice. No parser changes, risk-tier changes, reboot work, Gradle Wrapper, Room migration, or Phase 4B work.
- Added DAO/repository conditional transitions for `SCHEDULED -> FIRED`, `SCHEDULED -> OVERDUE`, and `FIRED -> OVERDUE`, plus strict expired-reminder lookup using `triggerInstantEpochMillis < now - 15 minutes`.
- Receiver classifies delays of 15 minutes or less as normal and delays greater than 15 minutes as overdue with one late-labelled notification. Notification-blocked reminders remain SCHEDULED; app-open reconciliation silently marks reminders older than 15 minutes OVERDUE and cancels their alarms.
- Added atomic race protection: app-open cancels only when its conditional status update succeeds; receiver notification only follows a successful conditional claim. Duplicate/stale broadcasts cannot re-claim terminal reminders.
- On `SecurityException` from notification posting after a normal FIRED claim, the row is conditionally changed to OVERDUE. A late notification failure remains OVERDUE. No reminder title is written to logs.
- Receiver uses applicationContext, an 8-second timeout, and always calls `goAsync().finish()` in `finally`.
- Added tests for duplicate broadcasts, exact 15-minute boundary, >15-minute late notification, notification permission blocked, SecurityException on normal/late paths, receiver/app-open race, stale triggers, strict app-open cutoff, and conditional alarm cancellation.
- Fixed UI feedback color for successful save, clears reminder title only after Room persistence succeeds, and saves date/time/title/pending permission draft as primitive saveable strings across Activity recreation.
- Added Arabic/English dismissible background-activity notice. Its action opens Android app details settings; dismissal persists in app-private SharedPreferences. No permissions or OEM-specific detection were added, and the text explicitly avoids promising delivery.
- Updated `docs/architecture/PHASE_4A_LOCAL_REMINDERS.md`.
- CI must complete successfully for the final branch head before reporting validation. No PR was opened and no merge was performed. Work was performed under Brahim's explicit direct assignment.
