# Thaleia — Offline Menstrual Cycle Tracker (v1)

## 1. Purpose and scope

Thaleia is a fully offline Android app for logging periods, reviewing them on a calendar, and seeing a statistical next-period estimate. It is not a medical device or contraceptive tool.

**v1 in scope:** period-day logging (consecutive period days form a period), calendar with month swiping, next-period estimate, estimated cycle phases and late-cycle day count, optional daily symptoms and notes, local reminders customizable relative to the estimated start, help, in-app language selection, launcher shortcuts to log a period day, full data export, and delete-all.

**Out of scope:** accounts, sync, cloud/device-transfer backup, ads, analytics, crash reporting, telemedicine content, fertility/ovulation predictions, and cycle-based contraception advice. Cycle phase labels are broad educational estimates only; they are not fertility predictions, precise ovulation predictions, or safe-day guidance.

## 2. Platform and privacy constraints

- Kotlin, Jetpack Compose, Room, DataStore, WorkManager. `minSdk 26`; `targetSdk` = latest stable at implementation start. Single `app` module preferred.
- Release and debug manifests must not request `INTERNET` (or any networking permission). No networking, analytics, crash-reporting, or ad dependencies.
- Backups disabled: `android:allowBackup="false"`, backup rules excluding all cloud and device-transfer backup. Export is the only data egress and is always user-initiated through the system document picker (SAF).
- All data stays in app-private storage. Dates are stored as local calendar dates (`epochDay`), not UTC timestamps, so time-zone and DST changes do not shift logged days.
- v1 does not add separate database encryption; it relies on Android OS storage encryption. Do not log health data.
- No permissions requested at first launch. Notification permission is requested only when the user enables reminders. No exact-alarm permission.

## 3. Data model

Room database, schema v1 (no destructive migration; export schema with the build).

| Entity | Fields | Rules |
|---|---|---|
| `period_days` | `dateEpochDay` (PK), `flowKey` nullable | One row per logged period day. `flowKey` is none/light/medium/heavy; default is medium when a day is added. Consecutive period days form a period; period start/end are derived as the first/last day of each consecutive run. |
| `symptoms` | `dateEpochDay`, `symptomKey` | Composite primary key. Fixed v1 keys: cramps, headache, bloating, fatigue, mood_changes, breast_tenderness, acne, nausea. Multiple per day. |
| `notes` | `dateEpochDay` (PK), `text` | One optional free-text note per day; whitespace-only is not stored. |

- Adding a period day on a day already logged as a period day updates that day's flow; removing a period day does not delete that day's symptoms or notes. A period is a maximal run of consecutive period days; adding or removing a day may split, extend, or merge runs.
- Settings live outside Room in DataStore: reminder toggles, offsets, and times, plus language selection. Settings are not included in exports.
- Cycles and estimates are derived on read, never stored. A cycle is the number of days between consecutive period start dates. Completed cycles exclude an open-ended current cycle unless a later period start exists.
- Export is a versioned JSON file containing all periods (ISO dates), symptoms, and notes. It excludes settings. Export writes to a temporary app-cache file, streams to the user-chosen SAF URI, then deletes the temporary file.
- Delete-all clears Room, DataStore, notification work, and cache in one confirmed action. The dialog states that previously exported files are outside the app's control.

### Next-period estimate rules

1. Use the most recent up to 6 completed cycles (consecutive start-to-start intervals).
2. Require at least 2 completed cycles; otherwise show "Not enough data yet" and no date.
3. Average those cycle lengths in whole days (arithmetic mean, rounded half-up). Estimated next start = latest period start + average.
4. Display the estimate as a distinct, visually secondary marker with the label **"Estimate only — not contraception"** (or equivalent) plus "Based on N cycles, average X days." If the largest and smallest included cycles differ by more than 7 days, add "Your cycles vary; this estimate may be less reliable." Never label it as a prediction of fertility, safe days, or a due date.
5. If the estimated date passes with no new period logged, do not auto-create a period or roll the estimate forward. Show the past estimate as overdue/pending with the late-cycle day count (days from the estimated start to today) and prompt the user to log a start.
6. Logging a new period immediately recomputes the estimate; the calendar never shows a predicted start on top of a logged period without an estimate label.

### Cycle phase estimates

- Derive phase estimates on read from the latest period start, today, average completed cycle length, and average logged period length (with a fallback when period-length data is insufficient). Never store them.
- Show broad estimated phase bands: menstrual, follicular, estimated ovulation, and luteal. Require at least 2 completed cycles; otherwise show no phase band.
- Label every phase view as an estimate. Never identify fertile days, present precise ovulation predictions, or use phases for medical/contraceptive advice.
- When the estimated start passes without a new logged period, show the late-cycle state instead of rolling phase estimates into a new cycle.

## 4. Screens

1. **First-run intro (one page):** "Your data stays on this device," with Get started. No permissions requested.
2. **Calendar (home):** month grid with previous/next/today navigation and horizontal swipe between months. Marks logged period days, today, the estimated next start, and broad estimated cycle phase bands separately; tapping a day opens a bottom sheet with that day's details and a (+) button. Adding the day to the cycle is tap day → tap (+) → Save, with default flow medium. The bottom sheet shows whether the day belongs to a period or is estimated, its flow level, symptoms with names/icons, and the full note; buttons allow editing the day log and removing the day from a period with confirmation. Summary card shows the current cycle summary, phase estimate, next-start estimate, and late-cycle day count when overdue, with required labels/disclaimer, or the empty-state prompt to log a period. Future days cannot be logged as symptoms except today (period days for an ongoing run may be added through today).
3. **Day details (calendar bottom sheet):** for the selected date, show whether it belongs to a period or is estimated, flow level, symptoms with names/icons, and the full note. Buttons allow editing the day log and removing the day from a period. Destructive actions confirm first.
4. **Settings:** reminders (daily check-in and custom upcoming-period reminders relative to the estimated start), Help, language (English/French, defaulting to the system language), Export data, Delete all data, and an About/privacy section restating offline behavior. Reminder offsets and times are chosen in Settings; times use the system time picker.
5. **Help:** offline FAQ explaining period logging, estimates, cycle phases, late-cycle counts, reminders, export/import/delete, privacy, and language selection. Every estimate-related explanation must repeat that the app is not medical or contraceptive advice.

**Launcher shortcuts:** "Log period day" shortcuts open the validated period-day logging flow. Shortcuts never bypass period-day rules or confirmations.

## 5. Reminders

- Optional daily check-in at a user-selected time and one or more custom upcoming-period reminders at user-selected day offsets relative to the estimated start (before, on, or after it), each at a user-selected time; shown only when an estimate exists.
- Scheduled locally with WorkManager (inexact; OS may delay). Rescheduled when periods, estimates, or reminders change, app updates, and after reboot; canceled when disabled or after delete-all. Target times already in the past are skipped, not fired late.
- Notification text is generic ("Open Thaleia to check in") with no dates, symptoms, or notes. Tapping opens the app. No reminder notifications when there is no estimate.
- If notification permission is denied, reminders stay off and Settings explains why.

## 6. Build milestones (in order)

| Milestone | Deliverable | Exit check |
|---|---|---|
| M0 | Project skeleton, manifest guardrails, CI running lint/unit tests, static check of merged manifest and dependency list. | No `INTERNET`, backups disabled, app launches. |
| M1 | Room entities/DAOs, DataStore settings, period validation/overlap logic, repository. | In-memory DB and period-rule unit tests pass. |
| M2 | Calendar/home and day bottom sheet: log/edit/delete period days. | Period days render and persist across restart; adding a day defaults to medium flow; invalid runs are rejected. |
| M3 | Derived cycles, estimate rules, summary card, estimate/empty/overdue states, disclaimers. | Estimate unit tests pass; disclaimer present in all estimate views. |
| M4 | Daily symptoms and notes in the day bottom sheet; calendar day indicators. | Optional logging works with no period present; notes/symptoms persist independently. |
| M5 | Reminder settings, WorkManager scheduling/rescheduling, notification permission flow, generic notifications. | Reminders fire after reboot; cancel on disable/delete; no health content in notifications. |
| M6 | Export JSON and delete-all. | Export round-trips all data; delete leaves no app data. |
| M7 | Calendar month swiping: horizontal swipe between months with animated transition, synchronized with previous/next/today controls. | Swiping changes months in both directions; buttons and selected-day state stay correct; markers refresh per month. |
| M8 | Cycle phase estimates: broad menstrual/follicular/estimated-ovulation/luteal bands derived from cycle history, with estimate disclaimers and insufficient-data/overdue states. | Phase boundary, fallback, and overdue tests pass; every phase view includes the estimate disclaimer; no fertile-day, precise-ovulation, or contraception claims. |
| M9 | Late-cycle day count: when the estimate passes without a logged start, show days from the estimated start to today. | Count is correct across DST, time-zone, and date rollover; resets on a new period; no auto-created periods or rolled-forward estimate. |
| M10 | Help page: offline FAQ for logging, estimates, phases, late counts, reminders, export/import/delete, privacy, and language. | Reachable from Settings/About; EN/FR text; estimate disclaimer included; works with no network. |
| M11 | In-app language toggle: English/French selection persisted locally, defaulting to the system language. | Selection survives restart and applies without losing state; all visible text comes from resources; no missing translations. |
| M12 | Custom reminders relative to predicted start: user-selected day offsets and times for upcoming-period reminders, alongside the daily check-in. | Offsets before/on/after the estimate schedule correctly; rescheduled when periods, estimate, or settings change; no reminders without an estimate; generic notification text; canceled on disable/delete-all. |
| M13 | Launcher shortcuts: "Log period day" opens the validated period-day logging flow. | Shortcuts appear in the launcher; period-day rules and confirmations still apply. |
| M14 | Hardening: accessibility labels/focus order, edge-case fixes, full test pass, offline/privacy audit, release checklist. | All tests green; merged release manifest and dependency audit confirm offline constraints. |

## 7. Testing plan

- **Unit:** period date validation, overlap/open-period rules, cycle derivation (missing cycles, gaps, duplicate starts), mean/rounding, 2-cycle minimum, 6-cycle cap, variability warning, overdue behavior (no auto-roll), late-cycle day count, cycle phase boundaries/fallbacks, export JSON encoding/escaping/version, custom reminder offset date calculation (before/on/after estimate).
- **Room/DataStore:** DAO constraints and queries, deleting a period keeps daily logs, delete-all removes all tables and settings, language and reminder settings persist, schema export. Use in-memory Room and temporary DataStore.
- **Compose UI tests:** calendar markers, month swipe and navigation, cycle phase labels/disclaimers, late-cycle count, log/edit/delete period days with confirmations, symptoms/notes, estimate empty/based-on-N/variability/overdue states and disclaimer text, help page, language toggle, custom reminder settings, delete confirmation.
- **Instrumentation/manual:** merged debug and release manifests have no `INTERNET`; no analytics/network dependencies; backup disabled; full flow in airplane mode; export through SAF and inspect JSON; delete-all verified after restart; reminder survives reboot, respects disabled/denied permission, and contains no health data; custom reminder offsets survive reboot; launcher shortcuts enter validated period-day flows; language selection persists; process death restores state; date rollover, DST change, and time-zone change do not move logged days; TalkBack labels, contrast, and touch targets.
