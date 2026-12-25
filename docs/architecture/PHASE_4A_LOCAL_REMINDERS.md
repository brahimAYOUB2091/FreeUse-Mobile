# Phase 4A — Local reminder creation and scheduling

## Scope

Phase 4A adds a local reminder flow on top of the Phase 3 Room model:

- Create a reminder from the app with a title, date, and time.
- Capture the device's IANA time-zone ID at creation and display the zone to the user.
- Reject a trigger instant that is not in the future.
- Persist the reminder in Room before attempting to schedule an alarm.
- Schedule with `AlarmManager.setAndAllowWhileIdle()`.
- Use one stable, reminder-specific immutable PendingIntent identity; scheduling the same reminder again replaces the existing alarm.
- Deliver a local notification through a notification channel.
- Request `POST_NOTIFICATIONS` on Android 13+ on the first save that needs it. A denied permission does not delete the Room record.
- Cancel the alarm when a scheduled reminder is cancelled.
- On every app open, retry scheduling all future reminders still in `SCHEDULED`.
- Show a dismissible Arabic/English background-activity notice. Its settings action opens Android's app-details page; it does not claim to inspect OEM-specific settings or guarantee delivery.
- Keep the existing task inbox and provide English/Arabic UI resources.

## Phase 4A.1 — overdue and delivery reliability

The grace period is 15 minutes and is a product classification threshold, not an Android delivery guarantee.

- Receiver delay up to and including 15 minutes: conditionally transition `SCHEDULED -> FIRED`, then post a normal notification.
- Receiver delay greater than 15 minutes: conditionally transition `SCHEDULED -> OVERDUE`, then post one late-labelled notification.
- App open: reminders strictly older than 15 minutes are conditionally changed to `OVERDUE` silently; their pending alarms are cancelled.
- At exactly 15 minutes, app-open reconciliation does not mark the reminder overdue. The DAO uses a strict `triggerInstantEpochMillis < cutoff` condition.
- Receiver and app-open transitions are conditional SQL updates. Whichever path wins prevents the other path from posting a duplicate notification or changing the terminal state.
- If notification permission/channel is blocked at receiver time, the reminder remains `SCHEDULED`; app-open reconciliation later marks it `OVERDUE` once it exceeds the grace period.
- If `notify()` throws `SecurityException` after a normal `FIRED` claim, the row is conditionally changed from `FIRED` to `OVERDUE`. For a late notification it remains `OVERDUE`. The exception is logged without reminder title and no retry is attempted.
- Receiver work uses `applicationContext`, an 8-second coroutine timeout, and `goAsync().finish()` in `finally`.

## Scheduling failure recovery

Room is committed first. If AlarmManager scheduling fails, the reminder remains saved and the UI reports that scheduling failed. On the next app open, `ReminderRescheduler` queries only reminders whose status is `SCHEDULED` and whose trigger is in the future, then retries each one. A failure for one reminder does not stop the remaining reminders from being retried.

No Room schema migration is added in Phase 4A. The `FIRED` and `OVERDUE` lifecycle enum values are stored in the existing TEXT status column and do not change the database schema.

## Duplicate and stale broadcast protection

- Each reminder has a unique PendingIntent data URI based on its stable ID.
- Re-scheduling the same ID uses the same PendingIntent identity, replacing the previous AlarmManager entry.
- The receiver reloads the reminder from Room and checks that it is still `SCHEDULED` and that its persisted trigger equals the trigger carried by the alarm.
- Before notifying, a conditional SQL update claims either `FIRED` or `OVERDUE`. Duplicate broadcasts cannot claim the same reminder twice.
- Notifications use a stable per-reminder tag/ID and `setOnlyAlertOnce` as an additional safeguard.
- The app-open reconciler cancels alarms only after its conditional `SCHEDULED -> OVERDUE` update succeeds; it does not cancel an alarm if the receiver won the race.

## UI reliability

- The reminder title is cleared only after Room save succeeds; scheduling failure does not discard the saved reminder.
- Date, time, title, and pending permission-dialog draft are stored as saveable primitive strings, so Activity recreation does not require serializing `LocalDateTime`.
- A successful-save message uses the normal primary text color rather than the error color.
- The background-activity notice is dismissible and its dismissal is persisted in app-private SharedPreferences. The settings button opens `Settings.ACTION_APPLICATION_DETAILS_SETTINGS`; failure to open it is shown to the user.

## Platform limitations

- `setAndAllowWhileIdle()` is not an exact-alarm guarantee; Doze and system scheduling may delay delivery.
- Phase 4A does not register alarms after reboot or app update. A reboot may clear scheduled alarms; opening the app retries future scheduled reminders.
- Android Force Stop cannot be bypassed. The app can recover future alarms only after the user opens it again.
- Exact-alarm permission, manual zone selection, lead time, and boot/package-replaced receivers remain outside this phase.

## Validation

Unit tests cover:
- Repeated app-open rescheduling using a stable alarm identity (one pending alarm per reminder).
- Continuing after an individual scheduling failure.
- Duplicate broadcast protection and stale triggers.
- The exact 15-minute boundary and late-notification classification.
- SecurityException after notification claim.
- Blocked notification behavior.
- App-open overdue reconciliation, strict cutoff, and receiver/app-open race.
- The GitHub Actions workflow is the source of truth for Android compilation, unit tests, and APK generation.
