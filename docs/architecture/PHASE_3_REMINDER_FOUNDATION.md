# Phase 3 — Reminder persistence and time foundation

## Scope

This change establishes the data/time foundation only. It does not schedule alarms, post notifications, request Android permissions, or infer a time zone from location/network data.

## Reminder persistence

- Room schema version: 1 → 2.
- Existing `tasks` table is retained; migration creates `reminders` and its status/trigger index.
- `ReminderEntity` stores the ISO local date-time, immutable-by-default IANA `reminderZoneId`, `zoneSelectionSource`, lead time, and derived trigger instant.
- `ReminderStatus` is separate from task and planning status.
- `ZoneSelectionSource` records whether the user specified a zone, accepted the device default, or selected one manually.
- `ReminderDao` provides persistence primitives; scheduling and notification-delivery state are intentionally deferred.

## Time conversion policy

`ReminderTimeCalculator.resolveTriggerInstant` is a pure function:
1. Resolve a normal local date-time using its sole valid zone offset.
2. For a DST gap, shift the local date-time forward by the transition gap and use the post-transition offset.
3. For a DST overlap, use the first occurrence (the earlier offset).
4. Subtract lead time from the resolved event instant.

The zone comes from the saved reminder record, never from the current device zone, VPN, IP, GPS, or travel context.

## Tests

- Tokyo and Algeria local-time conversion.
- Lead-time subtraction.
- Paris DST gap and overlap policy.
- Invalid zone and negative lead-time rejection.
- Migration SQL contract: creates the reminder table/index and does not drop or rebuild tasks.

## Deferred

AlarmManager, exact-alarm/notification permissions, reboot rescheduling, overdue delivery, duplicate-notification prevention, zone picker, and reminder creation UI belong to Phase 4.
