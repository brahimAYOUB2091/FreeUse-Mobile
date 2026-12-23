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

## CI status

- Before these review fixes, the PR-head commit `63892b18b3cf9b05ee306b4e8ca398b118939427` had an Android CI run `51452916168` with conclusion `success`; its build/test and debug APK upload steps completed successfully.
- That earlier green run does **not** validate the review-fix commits.
- A new Android CI run was queued for the updated PR head after the review-fix commits. It was still in progress at the last check; the result is pending and the changes are not yet verified by CI.

## PR and safety status

- Repository: `brahimAYOUB2091/FreeUse-Mobile`
- Branch: `feat/phase-2-safe-intent-planning`
- PR: #1 targeting `docs/engineering-foundation`
- Keep PR #1 open and unmerged. Do not modify `main`.
