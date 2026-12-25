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
- Keep the existing task inbox and provide English/Arabic UI resources.

## Scheduling failure recovery

Room is committed first. If AlarmManager scheduling fails, the reminder remains saved and the UI reports that scheduling failed. On the next app open, `ReminderRescheduler` queries only reminders whose status is `SCHEDULED` and whose trigger is in the future, then retries each one. A failure for one reminder does not stop the remaining reminders from being retried.

No Room schema migration is added in Phase 4A. The `FIRED` lifecycle enum value is stored in the existing TEXT status column and does not change the database schema.

## Duplicate and stale broadcast protection

- Each reminder has a unique PendingIntent data URI based on its stable ID.
- Re-scheduling the same ID uses the same PendingIntent identity, replacing the previous AlarmManager entry.
- The receiver reloads the reminder from Room and checks that it is still `SCHEDULED` and that its persisted trigger equals the trigger carried by the alarm.
- Before notifying, a conditional SQL update changes `SCHEDULED` to `FIRED` only when both ID and trigger still match. A duplicate broadcast therefore cannot pass the transition twice.
- Notifications use a stable per-reminder tag/ID and `setOnlyAlertOnce` as an additional safeguard.

If notification permission or the notification channel is blocked at trigger time, the receiver does not mark the reminder `FIRED` and does not post a notification. The alarm is one-shot and the reminder remains stored. Recovery of past-due reminders is intentionally deferred to Phase 4B.

## Platform limitations

- `setAndAllowWhileIdle()` is not an exact-alarm guarantee; Doze and system scheduling may delay delivery.
- Phase 4A does not register alarms after reboot or app update. A reboot may clear scheduled alarms; opening the app retries future scheduled reminders.
- Android Force Stop cannot be bypassed. The app can recover future alarms only after the user opens it again.
- Exact-alarm permission, manual zone selection, lead time, overdue processing, and boot/package-replaced receivers are outside this phase.

## Validation

Unit tests cover:
- Repeated app-open rescheduling using a stable alarm identity (one pending alarm per reminder).
- Continuing after an individual scheduling failure.
- Duplicate broadcast protection.
- Notification permission/channel blocked behavior.
- Rejecting a stale trigger.

The GitHub Actions workflow remains the source of truth for Android compilation, unit tests, and APK generation.
