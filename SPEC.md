# Thaleia — Offline Menstrual Cycle Tracker (v1)

## 1. Purpose and scope

Thaleia is a local-first Android app for logging periods, reviewing them on a calendar, and seeing a statistical next-period estimate. It is offline by default; the only network use is an optional GitHub update check. It is not a medical device or contraceptive tool.

**v1 in scope:** period-day logging (consecutive period days form a period), calendar with month swiping, next-period estimate, estimated cycle phases and late-cycle day count, optional daily symptoms and notes, local reminders customizable relative to the estimated start, help, in-app language selection, launcher shortcuts to log a period day, full data export, and delete-all.

**Out of scope:** accounts, sync, cloud/device-transfer backup, ads, analytics, crash reporting, telemedicine content, fertility/ovulation predictions, and cycle-based contraception advice. Cycle phase labels are broad educational estimates only; they are not fertility predictions, precise ovulation predictions, or safe-day guidance.

## 2. Platform and privacy constraints

- Kotlin, Jetpack Compose, Room, DataStore, WorkManager. `minSdk 26`; `targetSdk` = latest stable at implementation start. Single `app` module preferred.
- The only network feature is the app update check: `GitHubUpdateChecker` contacts the GitHub releases API for `Btvt/Thaleia` and opens the release download link. `INTERNET` is declared only for this feature. The check is off by default: a first-launch prompt asks the user to allow it, and Settings > Updates has a toggle to change it. When the toggle is off, the app makes no network requests. No other networking, analytics, crash-reporting, or ad dependencies.
- Backups disabled: `android:allowBackup="false"`, backup rules excluding all cloud and device-transfer backup. Export is the only data egress and is always user-initiated through the system document picker (SAF).
- All data stays in app-private storage. Dates are stored as local calendar dates (`epochDay`), not UTC timestamps, so time-zone and DST changes do not shift logged days.
- v1 does not add separate database encryption; it relies on Android OS storage encryption. Do not log health data.
- No Android permissions requested at first launch. Notification permission is requested only when the user enables reminders on the Notifications screen. No exact-alarm permission. The update-check consent is an app dialog, not an Android permission.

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
4. **Settings:** Help, language (English/French, defaulting to the system language), Export data, Delete all data, and an About/privacy section. The privacy text states that cycle data stays on the device and that the internet is used only for update checks when allowed. Settings > Updates shows the app version, an "Check for updates automatically" toggle, and a manual check button (enabled only when the toggle is on).
5. **Notifications:** opened from a bell icon next to Help on Home. Shows a status card that says whether notifications are allowed or blocked. When blocked, it offers to request the notification permission (Android 13+) and a button to open the system notification settings. It holds all reminder settings: daily check-in, custom upcoming-period reminders relative to the estimated start, lock-screen details, and Pause tracking. Toggling a reminder on requests notification authorization first. Reminder offsets and times use the system time picker.
6. **Help:** offline FAQ explaining period logging, estimates, cycle phases, late-cycle counts, reminders, export/import/delete, privacy, update checks, and language selection. Every estimate-related explanation must repeat that the app is not medical or contraceptive advice.

**Launcher shortcuts:** "Log period day" shortcuts open the validated period-day logging flow. Shortcuts never bypass period-day rules or confirmations.

## 5. Reminders

- Optional daily check-in at a user-selected time and one or more custom upcoming-period reminders at user-selected day offsets relative to the estimated start (before, on, or after it), each at a user-selected time; shown only when an estimate exists.
- Scheduled locally with WorkManager (inexact; OS may delay). Rescheduled when periods, estimates, or reminders change, app updates, and after reboot; canceled when disabled or after delete-all. Target times already in the past are skipped, not fired late.
- Notification text is generic ("Open Thaleia to check in") with no dates, symptoms, or notes. Tapping opens the app. No reminder notifications when there is no estimate.
- If notification permission is denied, reminders stay off and the Notifications screen explains why, with a prompt to allow notifications or open the system notification settings.
- The daily reminder chain keeps scheduling the next daily check even when a notification cannot be shown, so reminders resume when permission returns.
- Update check: on first launch the user chooses whether to allow GitHub update checks. If allowed, the app checks at most once a day on startup and on manual request in Settings. Delete-all clears the consent and last-check day.

## 6. Build milestones (in order)

Milestone numbers are identical to the prompt numbers in PROMPTS_CLOUD.md and PROMPTS_LOCAL.md.

| Milestone | Deliverable | Exit check | Status |
|---|---|---|---|
| M00 | Backups disabled, no `INTERNET` permission. | Manifest check passes; app launches. | Done |
| M01 | Cycle prediction logic in plain Kotlin: average cycle length, next-start estimate, average period duration. | Unit tests pass, including unsorted, duplicate and no-data cases. | Done |
| M02 | Room database and repository. | In-memory DAO tests pass; schema exported. | Done |
| M03 | Home and Log period screens, Navigation Compose. | Estimate labelled as an estimate; friendly empty state; EN/FR strings. | Done |
| M04 | Calendar screen: month grid, Monday first, estimated days, today, accessible cells. | Period-day computation tests pass; cells not color-only. | Done |
| M05 | Merge overlapping or adjacent periods when logging; specific error messages. | Merge tests pass; one entry per real period. | Done |
| M06 | Edit, remove and undo for periods. | Removal and split tests pass; Undo restores the previous state. | Done |
| M07 | Daily symptoms, flow level and notes. | Enum stored as stable keys; migration tested; day indicator on the calendar. | Done |
| M08 | Local reminders (WorkManager, DataStore, notification channel, permission flow). | Reminders survive reboot; discreet lock screen text; scheduling tests pass. | Done |
| M09 | Export, import and delete-all data. | Round trip, invalid file and unknown version tested; delete needs double confirmation. | Done |
| M10 | SPEC.md: first set of new feature milestones. | SPEC.md only. | Done |
| M11 | Calendar swipe, cycle phases, late-cycle count. | Phase and late-day tests pass; neutral wording; estimates labelled. | Done |
| M12 | Language setting and Help page. | Per-app locales work; EN/FR parity test passes. | Done |
| M13 | Custom reminders relative to the predicted start, with migration of the old fixed reminders. | Offset and migration tests pass; no reminder without a prediction. | Done |
| M14 | Launcher shortcuts to log period start and end (trampoline activity). | Shortcut logic tests pass; no UI, Toast only. | Done |
| M15 | Fixed 6-row calendar, legend bottom sheet, per-day symbols, corner Help/Settings icons. | Grid never moves; display-model tests pass; symbols not color-only. | Done |
| M16 | Drag-to-log period range and inline day details. | Range tests pass; drag does not conflict with swipe. | Done |
| M17 | SPEC.md: period-day model. | SPEC.md only. | Done |
| M18 | Phase descriptions, fertile window estimate, Cycle phases screen, daily supportive message. | No window with fewer than 3 cycles or irregular cycles; 6+ messages per phase in EN/FR. | Done |
| M19 | Pause tracking mode. | Pause excluded from averages; export round trip passes. | Done |
| M20 | Period-day model: per-day entries, derived periods, Room migration, export format bump. | Migration tests pass; predictions identical to before; old exports still import. | Done |
| M21 | Day bottom sheet and simplified add-day flow (edit page, defaults, Undo). | Tap day, tap (+), Save marks a period day with medium flow. | Done |
| M22 | Drag selection, shortcuts and reminders adapted to period days. | Drag keeps existing details; no dead start/end code. | Done |
| M23 | Drop the old Cycle and DayLog tables. | Per-day data survives; old tables gone; tests pass. | Done |
| M24 | Fix drag selection across months: the anchor stays fixed, auto-paging at the calendar edges or over empty cells, live highlight across months. | Edge and range tests pass; normal swipe, buttons and layout still work. | Done |
| M25 | Fix squeezed action buttons in day details. | Labels fully visible in French at the largest font size. | Done |
| M26 | Remove the short "estimate only - not contraception" caption. | Fertile window warning and Help disclaimer stay; no unused strings. | Done |
| M27 | Day details under the calendar instead of a bottom sheet. | Calendar fixed; only the zone scrolls; state tests pass. | Done |
| M28 | Quick period-day toggle and centered (+) button. | Mark, unmark and Undo tested; button stays fixed. | Done |
| M29 | Fertile window icon on estimated days. | Icon in legend; absent when no window or paused; display-model tests pass. | Done |
| M30 | Home layout cleanup and last cycle line. | Home state tests pass. | Done |
| M31 | Home cells link to the calendar with highlight. | Highlight not color-only; cells without data not clickable. | Done |
| M32 | Cycle progression row on Home. | Hidden with no prediction or when paused; one summary content description. | Done |
| M33 | Phase info (i) button with factual description. | Dialog links to Cycle phases screen; parity test passes. | Done |
| M34+ | Next features. | | To do |

## 7. Testing plan

- **Unit:** period date validation, overlap/open-period rules, cycle derivation (missing cycles, gaps, duplicate starts), mean/rounding, 2-cycle minimum, 6-cycle cap, variability warning, overdue behavior (no auto-roll), late-cycle day count, cycle phase boundaries/fallbacks, export JSON encoding/escaping/version, custom reminder offset date calculation (before/on/after estimate).
- **Room/DataStore:** DAO constraints and queries, deleting a period keeps daily logs, delete-all removes all tables and settings, language and reminder settings persist, schema export. Use in-memory Room and temporary DataStore.
- **Compose UI tests:** calendar markers, month swipe and navigation, cycle phase labels/disclaimers, late-cycle count, log/edit/delete period days with confirmations, symptoms/notes, estimate empty/based-on-N/variability/overdue states and disclaimer text, help page, language toggle, custom reminder settings, delete confirmation.
- **Instrumentation/manual:** merged debug and release manifests have no `INTERNET`; no analytics/network dependencies; backup disabled; full flow in airplane mode; export through SAF and inspect JSON; delete-all verified after restart; reminder survives reboot, respects disabled/denied permission, and contains no health data; custom reminder offsets survive reboot; launcher shortcuts enter validated period-day flows; language selection persists; process death restores state; date rollover, DST change, and time-zone change do not move logged days; TalkBack labels, contrast, and touch targets.
