# PROMPTS_LOCAL.md: PROMPTS_CLOUD.md rewritten as local-sized steps (Ollama)

This file follows the same order as PROMPTS_CLOUD.md. Every cloud prompt is cut into small
steps (one feature, a few files, tests separate) so a local model with a 16k-32k context can
finish them.

How to use it:
- One prompt per session: type `/new` in OpenCode, check you are in Build mode (not Plan),
  then paste ONE prompt. Don't attach this file to the agent.
- After each prompt: let it build and run the tests (AGENTS.md says so), read `git diff`,
  run the app on your phone if the step changes the UI, commit, then move the CURRENT marker.
- Everything above the CURRENT marker is already done (as in PROMPTS_CLOUD.md). It stays here
  for reference. Step 20.1 is also done.
- Steps marked [CLOUD PREFERRED] change the database schema. A mistake there can corrupt
  local data, so use a cloud model for them when you can, and commit before you start.
- If the agent prints code instead of editing files, check Build mode first, then split the
  step further.
- Commit messages are listed at the end of the file.

---

# 0.1 Disable backups and confirm no internet permission

In AndroidManifest.xml set android:allowBackup="false" and make sure the backup rules
(backup_rules.xml and data_extraction_rules.xml) exclude all app data. Confirm there is no
INTERNET permission. Don't change anything else.

---

# 1.1 Cycle data class and average cycle length

Create plain Kotlin (no Android, no Room) in its own package:
- a data class Cycle(start: LocalDate, end: LocalDate?)
- a function averageCycleLength(cycles): the average number of days between consecutive start
  dates over the last 6 cycles, ignoring gaps outside 15-60 days. Handle unsorted input and
  duplicate start dates. Return null if there are fewer than 2 cycles.

Unit tests with fake data for each case. Don't touch the UI or the database.

---

# 1.2 Next period estimate and average period duration

In the same package add:
- estimateNextStart(cycles): the last start date plus the average cycle length, or null when
  there are fewer than 2 cycles
- averagePeriodDuration(cycles): computed from the cycles that have an end date

Unit tests: normal data, single cycle, no data, unsorted input, duplicates, open cycles.
Don't touch the UI or the database.

---

# 2.1 Add Room dependencies

Add Room (runtime, ktx, and the compiler through KSP) through the version catalog
gradle/libs.versions.toml and the app build file. Tell me which versions you chose and why.
Check that the project still builds. Don't add entities yet.

---

# 2.2 Entities and converters

Create the Room entities:
- Cycle (id, start date, optional end date)
- DayLog (date, optional symptoms, optional note)

Store dates as epoch days or ISO strings with type converters, and unit test the converters.
Don't add DAOs yet.

---

# 2.3 DAOs and database

Create the DAOs: insert, update, delete, and read cycles ordered by start date; read and save a
day's log. Create the AppDatabase with exportSchema enabled. No network code, no data logging.

---

# 2.4 Repository

Create a repository that exposes the DAOs and uses the prediction logic already written
(estimated next start, averages). Don't touch the UI.

---

# 2.5 DAO and repository tests

Write instrumented or in-memory tests for the DAOs and the repository, with fake data:
insert, ordering, update, delete, day log save and read.

---

# 3.1 Navigation

Add Navigation Compose with two destinations, Home and Log period. Each one is an empty
screen with a title. Strings in English and French.

---

# 3.2 Home screen

Build the Home screen with a ViewModel (state exposed as StateFlow):
- the next-period estimate from the repository, clearly labelled as an estimate
- the current cycle day if known
- a "Log period" button that goes to Log period
- a friendly empty state when there is no data

No logic in the composables. Strings in English and French.

---

# 3.3 Log period screen

Build the Log period screen with a ViewModel: pick a start date and an optional end date with
a date picker, validate that the end date isn't before the start date, save through the
repository, then go back. Strings in English and French.

Don't add the calendar, symptoms, reminders or lock.

---

# 4.1 Calendar day computation (pure Kotlin)

Write a plain Kotlin function that, for a given month, returns which days are in a logged
period and which are in the predicted next period.

Unit tests: month boundaries, a period spanning two months, no data.

---

# 4.2 Month grid

Add a calendar screen reachable from Home: a month view built with Compose (no third-party
calendar library), Monday as the first day of the week, previous and next month buttons, and
today highlighted. State in a ViewModel. Strings in English and French.

---

# 4.3 Marking, legend and tap

On the calendar, mark the days of logged periods and, in a lighter style, the predicted days,
with a legend that labels them as estimates. Tapping a day opens the Log period screen with
that date pre-filled. Make the cells accessible: don't rely on color alone and add content
descriptions. Strings in English and French.

---

# 5.1 Merge logic (pure Kotlin)

Write a plain Kotlin function that merges a new period with existing ones: periods that
overlap or are adjacent (consecutive days) become one period (earliest start, latest end).

Unit tests: overlap, adjacent days, a fully contained range, several periods merged at once,
same start date, no existing periods.

---

# 5.2 Use the merge when logging

Use the merge function in the repository when a period is logged, in one database
transaction. Logging a single day next to an existing period extends it. Replace the generic
save error with specific messages (for example an invalid date range vs. a database failure).
Log the exception type in debug only, never user data. Check that the prediction logic still
gets one entry per real period.

---

# 6.1 Removal logic (pure Kotlin)

Write a plain Kotlin function removeDay(periods, day): a day in the middle splits the period in
two, a first or last day shrinks it, a single-day period is deleted, and a day that is in no
period changes nothing.

Unit tests for each case.

---

# 6.2 Repository functions for corrections

Add to the repository: removeDay, deletePeriod and updatePeriod (the merge rules apply). Each
runs in one transaction and returns the previous state, so the UI can undo.

---

# 6.3 Correction UI

Add:
- "Remove this day" on a logged day, with a confirmation dialog that names the date
- deleting a whole period, with a confirmation dialog
- editing a period's start and end dates by reusing the Log period screen
- a Snackbar with "Undo" after a confirmed removal or deletion

The actions must be reachable without long-press only (visible button or menu). Strings in
English and French.

---

# 7.1 Symptom and flow types [CLOUD PREFERRED if the schema changes]

Add an enum Symptom (cramps, headache, fatigue, mood changes, bloating, back pain, nausea) and
an enum FlowLevel (none, light, medium, heavy), both stored as stable keys and never as
translated text. Update the DayLog entity (flow level, symptoms) with converters. If the schema
changes, add a Room migration with a migration test.

---

# 7.2 Day log repository

In the repository add save, update and delete for a day's log. Saving an empty log deletes it.
A log can exist on any day, whether or not it is part of a period. If a day is removed from a
period, its flow level is cleared but symptoms and notes are kept.

Unit tests: save, update, delete when empty, enum mapping.

---

# 7.3 Day log screen

Build a day log screen, opened from the calendar with an "Add details" action next to the
existing day actions. It shows the date and lets the user pick symptoms (multi-select chips),
choose a flow level (optional) and write a note (max 500 characters). Use a ViewModel.
Strings in English and French.

---

# 7.4 Calendar indicator for logged days

On the calendar, days with a log show a small indicator, not relying on color alone, with a
content description.

---

# 8.1 Reminder scheduling logic (pure Kotlin)

Write plain Kotlin that computes when each reminder fires:
- "Upcoming period": N days before the predicted start (N = 1, 2 or 3), nothing if there is no
  prediction
- "Daily log": at a chosen time each day

Unit tests: the prediction changes, no prediction, the chosen time already passed today.

---

# 8.2 Reminder settings, channel and permission

Store the two reminder settings in DataStore (both off by default). Create a notification
channel (required from Android 8). Request POST_NOTIFICATIONS (Android 13 and above) only when
the user turns a reminder on, with a clear explanation. If it is denied, show a message and
leave the switch off. Notification content is discreet: generic text and private lock screen
visibility. No network code.

---

# 8.3 WorkManager scheduling

Schedule and cancel the reminders with WorkManager according to the settings (no exact-alarm
permission). Reschedule the upcoming-period reminder whenever the prediction changes. Make sure
reminders survive a reboot.

---

# 8.4 Settings screen

Add a Settings screen (new destination) with both reminders: a switch for each, the N selector
for the upcoming-period reminder, and a time picker for the daily one. Strings in English and
French.

Don't add lock or export.

---

# 9.1 Export and import serialization (pure Kotlin)

Write plain Kotlin that serializes all periods and day logs to JSON, with a format version
number and the export date, and reads them back. Validate the content before anything is
changed.

Unit tests: round trip, invalid file, unknown version, empty data, duplicate periods.

---

# 9.2 Export UI

In Settings add "Export my data". Use the system file picker (Storage Access Framework,
CreateDocument), so no storage permission is needed. Show a note that the exported file is not
encrypted. Don't log the exported content. Strings in English and French.

---

# 9.3 Import UI

In Settings add "Import data", using OpenDocument. Validate the file first. On a valid file,
ask whether to replace the existing data or merge (merge follows the period merge rules).
Apply everything in one database transaction. Show a clear error for invalid files without
changing any data. Strings in English and French.

---

# 9.4 Delete all data

In Settings add "Delete all my data" with a double confirmation (a dialog, then typing the
word DELETE or a second confirmation). It deletes the database content and the settings and
cancels all scheduled reminders. Strings in English and French.

---

# 10.1 Update SPEC.md with the new milestones

Add these features to SPEC.md as new milestones: calendar swipe between months, cycle phases
(estimates), late-cycle day count, help page, in-app language toggle, custom reminders
relative to the predicted start, and launcher shortcuts to log start or end. Edit only SPEC.md.

---

# 11.1 Swipe between months

On the calendar, swipe left and right to change the month (HorizontalPager), in addition to the
existing buttons. Keep the displayed month stable across rotation.

---

# 11.2 Phase computation (pure Kotlin)

Write a plain Kotlin function that returns the phase of any date (menstrual, follicular,
estimated mid-cycle, luteal), computed from the average cycle length and the average period
duration. Phases are rough estimates.

Unit tests: normal cycle, short and long cycles, first day, last day, no data.

---

# 11.3 Phases in the UI

Show the current phase on the Home screen. Color the calendar days by phase, with a legend,
and don't rely on color alone (labels or patterns). Label phases as estimates and don't give
any fertility, contraception or medical advice. Strings in English and French.

---

# 11.4 Late-cycle logic (pure Kotlin)

Write plain Kotlin that returns how many days late the cycle is: today is past the predicted
start date and no new period is logged. Return nothing if there is no prediction. Beyond 60
days past the last start, stop counting and return a neutral state.

Unit tests: late by 1 day, late by many days, no data, a new period logged during the late
period.

---

# 11.5 Late-cycle count on Home

On the Home screen show the late-day count with neutral wording and no alarming message. If
there is no prediction, show nothing. In the neutral state show a calm message instead.
Strings in English and French.

---

# 12.1 Language setting

In Settings add a language choice (System default, English, French) that applies immediately.
Use the per-app language APIs (AppCompatDelegate.setApplicationLocales or LocaleManager), add
locales_config.xml, and make sure it works on the minSdk. Strings in English and French.

---

# 12.2 Help page

Add a Help page reachable from Settings and from the Home screen, with English strings: how to
log a period, how predictions and phases work (and that they are estimates), how to correct a
mistake, what data is stored (only on this phone, no account, no network), how to export and
delete data, and a short disclaimer that the app is not a medical device or a contraception
method. Keep it short, use headings, and make it accessible (content descriptions, readable
text size).

---

# 12.3 Help in French and parity test

Add the French translation of all the Help strings. Add a test that checks that every English
string has a French one.

---

# 13.1 Reminder model and scheduling (pure Kotlin)

Write plain Kotlin for a reminder: an offset in days before or after the predicted start of the
next period, a time of day, an optional label, and on/off. Also a "daily at a time" type.
Compute the next fire time.

Unit tests: offsets before and after, a prediction change, a time already passed today, no
prediction.

---

# 13.2 Reminder storage and migration [CLOUD PREFERRED]

Store the reminders (Room or DataStore). Migrate the two existing fixed reminders (upcoming
period, daily log) into the new model without losing the user's settings. Add a migration test.

---

# 13.3 Reminder scheduling

Reschedule all relative reminders whenever the prediction changes (a period is logged, edited
or removed). If there is no prediction, don't fire. Keep WorkManager, no exact-alarm
permission, the notification channel and the POST_NOTIFICATIONS flow. The label is shown only if
"show details on lock screen" is enabled, otherwise generic text. No logging of dates.

---

# 13.4 Reminder creator UI

In Settings add a list of reminders with an "Add reminder" form (offset before or after, time,
optional label, on/off, or a daily type), plus edit and delete. Show a hint in the list when
there is no prediction. Strings in English and French.

---

# 14.1 Shortcut logic (pure Kotlin)

Write plain Kotlin for two actions:
- startToday: creates a period starting today with the merge rules. If a period already covers
  today, say so and change nothing.
- endToday: sets today as the end of the most recent open period. If none is open, return a
  clear message and change nothing. Reject an end date before the start date.

Unit tests: no open period, an already ended period, a start when one already exists, merge
with an adjacent period.

---

# 14.2 Launcher shortcuts and trampoline activity

Add two launcher shortcuts, "Period started today" and "Period ended today", defined in
shortcuts.xml and declared in the manifest. Each one opens a transparent trampoline activity
with no UI that runs the action through the repository in one transaction, shows a short Toast
and finishes. Add icons and labels in English and French. Don't log any user data.

---

# 15.1 Fixed calendar layout

Make the calendar grid always reserve space for 6 week rows, whatever the month, so everything
below the grid never moves when swiping between months.

---

# 15.2 Legend bottom sheet

Remove the permanent legend from the layout. Add a small info icon next to the month title.
Tapping it opens the full legend in a bottom sheet (phases, flow levels, symptom symbols,
period and estimated days). Strings in English and French.

---

# 15.3 Day display model (pure Kotlin)

Write a plain Kotlin mapping from a day's data to a display model: flow level, up to 2 symptom
icons plus a count of the others, and a note flag.

Unit tests: no data, flow only, many symptoms, note only, everything.

---

# 15.4 Day cell symbols

Show each day's logged data directly in its calendar cell: the flow level as a drop icon whose
fill intensity depends on the level (with distinct shapes or a number of drops, not only a
color), one small icon per symptom type (2 at most, then "+N"), and a note indicator. Keep the
day number readable, don't rely on color alone, and add content descriptions that name the
day's data.

---

# 15.5 Corner icons for Help and Settings

Turn Help and Settings into small icon buttons in the top corner of the Home screen and the
calendar. Remove the large buttons or menu entries.

---

# 16.1 Range selection logic (pure Kotlin)

Write plain Kotlin for a drag range: from a start day and an end day (forward or backward) it
returns the list of days. Handle a single day and a range that overlaps existing periods.

Unit tests: forward, backward, single day, overlap with existing periods.

---

# 16.2 Drag gesture on the calendar

Add range selection: long-press a day, then drag to another day. Highlight the days between
live, with the start and end clearly marked. On release show a confirmation ("Log period from X
to Y?") with Save and Cancel. Saving applies the merge rules in one transaction. A drag that
ends on the same day is a single-day period after confirmation. Dragging works within the
visible month. Make sure it doesn't conflict with the swipe between months. Keep the Log
period screen as an accessible alternative. If dragging across months is not feasible, tell me
it was left out. Strings in English and French.

---

# 16.3 Inline day details panel

When a day is tapped, show its details in a panel directly below the calendar, without opening
another screen: the date, whether it belongs to a period or is estimated, the flow level,
symptoms (icon and name) and the full note. Add buttons to edit the day log and to remove the
day from a period (with the existing confirmation). If there is no data, show a short empty
state and an "Add details" button. The panel has a stable height or scrolls, so the calendar
doesn't jump.

---

# 17.1 Update SPEC.md for the period-day model

Update SPEC.md: periods are now modeled as individual period days (consecutive days form a
period). Tapping a day opens a bottom sheet with its details and a (+) button. Adding a day to
the cycle is: tap the day, tap (+), Save, with a default flow of medium. Edit only SPEC.md.

---

# 18.1 Ovulation and fertile window (pure Kotlin)

In the prediction package add plain Kotlin functions:
- estimateOvulation(nextPeriodStart): the date 14 days before the predicted next period start
- fertileWindow(...): from 5 days before ovulation to the ovulation day included

Return no fertile window when there are fewer than 3 logged cycles, or when cycle lengths
vary a lot (longest minus shortest above 7 days). Return the reason too, so the UI can
explain it.

Unit tests: regular cycle, fewer than 3 cycles, irregular cycles, a late cycle.

Don't touch the UI.

---

# 18.2 Phase descriptions (English strings)

Add English string resources with a description for each phase (menstrual, follicular,
estimated mid-cycle, luteal): roughly when it happens, what happens in the body in simple
terms, what some people may feel, one neutral line on the likelihood of pregnancy, and 2 or 3
gentle tips. Use cautious wording ("some people notice...", "you might feel...") and no
medical claims.

Also add this string: "This is an estimate based on your past cycles. It can be wrong,
especially if your cycles are irregular. It must not be used as a contraceptive method."

Only strings, no code.

---

# 18.3 Phase descriptions in French and parity test

Add French translations of all the phase strings, with the same tone. Add or extend the test
that checks that every English string has a French one.

---

# 18.4 Phase info in the day details and fertile days on the calendar

In the day details view (the panel under the calendar, or the bottom sheet if it already
exists), show the phase of the selected day with its short description. When the day is in the
estimated fertile window, also show the pregnancy likelihood line and the warning string. On
the calendar, mark fertile window days with a small symbol (not color alone) and add them to
the legend sheet. If no fertile window can be computed, show the reason instead.

---

# 18.5 Cycle phases screen

Add a "Cycle phases" screen that lists the four phases with their full descriptions and says
that every cycle is different and that phases are estimates. Make it reachable from the
legend sheet and from the Help page. The strings already exist: reuse them.

---

# 18.6 Supportive messages (strings and selection)

Add at least 6 short, warm messages per phase, in English and French (concrete small
suggestions or kind observations, not generic "take care of yourself" talk). Write a plain
Kotlin function that picks a message from the phase and the date, always the same one for a
given date.

Unit tests: every phase has 6 or more messages in both languages, and the selection is stable
for a given date.

In your final answer, list the new strings so I can review the wording.

---

# 18.7 Show the message on Home

In the Home card that shows the current phase, display the daily message from the previous
step. When the cycle is late, or there is no data, show a neutral message or nothing.

---

# 19.1 Pause state and averages (pure Kotlin and storage)

Store a pause state locally (DataStore): paused or not, and the start date of the pause. Add a
plain Kotlin function that excludes the paused time from cycle-length averages, so a long
pause does not count as a very long cycle.

Unit tests: no pause, a pause of many weeks, resume, a pause that starts and ends inside a
cycle.

Don't touch the UI.

---

# 19.2 Pause tracking in Settings and Home

In Settings add "Pause tracking" with the explanation "Predictions, phases and period
reminders are turned off while tracking is paused".

While paused: no predictions, no phases, no fertile window, no late-day count. Reminders tied
to the predicted start are suspended, not deleted. Daily log reminders stay. Symptoms and
notes can still be logged.

Home shows a calm message and a "Resume tracking" button. Resuming reschedules the reminders.
Strings in English and French.

---

# 19.3 Pause state in export and import

Include the pause state in the export and import. Bump the export format version by one and
keep importing all the older versions.

Tests: round trip with a pause, import of an older version.

---

# 20.1 Derive periods from period days (pure Kotlin)

Create a plain Kotlin function (no Android, no Room) in the existing prediction package:
groupPeriodDays(days: Set<LocalDate>): List<Period>
where Period has start, end and length in days. Consecutive days form one period. Any gap
of one or more days starts a new period. The result is sorted by start date.

Add unit tests: empty set, single day, consecutive days, two separate periods, unsorted
input, a gap of exactly one day, month and year boundaries.

Don't touch the database or the UI.

---

# 20.2 Per-day entity and Room migration [CLOUD PREFERRED]

Add a Room entity DayEntry: date (epoch day, primary key), isPeriodDay (boolean), flowLevel
(nullable enum stored as a stable key), symptoms (set of stable keys), note (nullable text).

Add DAO queries: get by date, get all period days ordered by date, get a date range,
upsert, delete by date.

Bump the database version and write a Migration from the current schema:
- every existing period (start..end) becomes one DayEntry per date with isPeriodDay = true
  and flow = medium. An open period with no end becomes only its start day.
- existing day log rows are merged into the DayEntry of the same date, keeping flow,
  symptoms and note.
- keep the old tables untouched for now.

Export the schema. Write a migration test with fake data: single-day period, multi-day
period, open period, day logs outside any period, a day log inside a period.

Don't touch the UI.

---

# 20.3 Repository API for period days

In the repository add these functions:
- markPeriodDay(date, flow = medium)
- unmarkPeriodDay(date)
- saveDayDetails(date, isPeriodDay, flow, symptoms, note)
- deleteDayDetails(date)

Each one returns the previous state of that day (a nullable DayEntry) so the UI can undo,
and each runs in one database transaction. Also expose the derived periods, using
groupPeriodDays on the period days.

Add tests (in-memory database or fake DAO): mark, unmark, save with defaults only, delete,
previous state returned.

Don't touch the UI or the old repository functions yet.

---

# 20.4 Use derived periods in predictions

Make the prediction, phase, fertile window (if present) and late-cycle logic read the periods
derived from DayEntry (via groupPeriodDays) instead of the old cycle table. Their behavior
must not change.

Add tests that run the same fake data through the old input and the new input and expect
identical results: average cycle length, next period estimate, current phase, late days.

Don't change the UI layout.

---

# 20.5 Export and import with the day-based format

Bump the export format version by one and write DayEntry data (date, isPeriodDay, flow,
symptoms, note).

Keep importing the older versions: convert each period (start..end) and each day log into
DayEntry rows, with the same rules as the Room migration.

Tests: round trip of the new version, import of an older version, invalid file, unknown
version, empty data.

Don't change the Settings screen layout.

---

# 21.1 Day bottom sheet (read only)

On the calendar, tapping a day opens a ModalBottomSheet covering about half of the screen,
with the calendar still visible above it. It shows: the date, whether it is a period day,
the flow level, the symptoms (icon and name), the note, and an "estimate" label for
predicted days. If the day has nothing, show a short empty state.

Put the state in the calendar ViewModel. Strings in English and French.
If an old day details panel exists under the calendar, remove it and use the sheet instead.

Don't add any button in the sheet yet.

---

# 21.2 (+) button and day edit route

In the day bottom sheet add a (+) button with the content description "Add or edit
details". It navigates to a new route "dayEdit/{date}". Create an empty Compose screen for
that route that shows only the date and a back button.

Strings in English and French. Don't build the form yet.

---

# 21.3 Day edit form with defaults

Build the form of the dayEdit screen:
- a switch "Period day", on by default when the day is not one yet
- a flow selector shown first (light, medium, heavy), with medium preselected for a newly
  marked day
- symptom chips (multi-select) and a note field (max 500 characters)
- Save and Cancel buttons

Save calls saveDayDetails and goes back to the calendar. Tapping a day, then (+), then Save,
with no other change, must mark the day as a period day with medium flow.

Put the logic in a ViewModel. Strings in English and French.

---

# 21.4 Remove a day and undo

On the dayEdit screen:
- turning the "Period day" switch off and saving removes the period-day mark but keeps
  symptoms and note
- add a "Delete all details for this day" action

Both ask for a confirmation first. After saving or deleting, show a Snackbar with "Undo"
that restores the previous state returned by the repository.

Strings in English and French.

---

# 21.5 Remove the start/end flow

Remove the old "Log period" screen with start and end dates, and all "start period" and
"end period" wording. The Home "Log period" button now opens dayEdit for today. Remove the
old calendar tap behavior and any unused strings, routes and ViewModels left from that flow.

Make sure the app builds and the tests pass. Don't change the database.

---

# 21.6 ViewModel tests for the day flow

Add unit tests for the dayEdit ViewModel and the bottom sheet state: default values for a
new day, saving with only the defaults, marking and unmarking a period day, delete all
details, undo restores the previous state.

Don't change production code except to make it testable.

---

# 22.1 Drag selection marks period days

Update the calendar drag selection (long-press, then drag over days). After the user
confirms, mark every day in the range as a period day with the default flow, using
markPeriodDay. Days that already have details keep their flow, symptoms and note. Days
already marked stay marked.

Update the unit tests of the range logic: forward, backward, single day, a range that
includes already marked days.

---

# 22.2 Launcher shortcuts for period days

Replace the two launcher shortcuts "Period started today" and "Period ended today" with
"Log today as a period day" (markPeriodDay for today) and "Remove today from period days"
(unmarkPeriodDay for today). Keep the transparent trampoline activity with a Toast and no UI.

Update shortcuts.xml, the labels in English and French, and the tests.

---

# 22.3 Check reminders and the late-cycle count

Make sure the custom reminders scheduling and the late-cycle count use the derived periods
and the predicted start. Fix what doesn't. Remove dead code, unused strings and tests that
belong to the old start/end flow.

Don't touch the database schema in this step.

---

# 22.4 Drop the old tables [CLOUD PREFERRED] [TODO]

Remove the old Cycle and DayLog entities and DAOs and add a migration that drops their
tables (their data already lives in DayEntry). Bump the version, export the schema, and add
a migration test that checks that DayEntry data survives.

---

# Drop old cycle tables [TODO]

Remove the old Cycle and DayLog entities and DAOs, and any repository code,
mappers or tests that still use them. Their data already lives in DayEntry.

Add a Room migration that drops their tables. Bump the database version and
export the schema.

Add a migration test with fake data: DayEntry rows survive, and the old tables no
longer exist.

Build, run the tests, and don't change the UI.

---

# Fix calendar swiping across months [CURRENT]

In the calendar pager, swiping stops at the edge of the current month window.
Make the page count very large, centered on the current month, and map the page
index to a month offset (a plain Kotlin function with unit tests: center, +1, -1,
year boundaries). Keep the buttons and the 6-row layout working. Don't touch
the database or other screens.

---

# Fix action buttons layout in day details

In the day details, the "Delete period" button is squeezed and its label wraps one
letter per line. Fix only that action area: use a wrapping row or stack the buttons
vertically and remove any weight or fixed width that shrinks them. Labels must
stay fully visible in French and at the largest font size. Change nothing else.

---

# Remove the short "estimate only - not contraception" line

Find every place where the short line "estimate only - not contraception" is
shown (any screen, panel, sheet or legend) and remove it, along with its unused
English and French strings. Leave the longer fertile window warning and the Help
disclaimer alone, since those are different texts. Update the string tests if
needed. Don't change anything else.

---

# Show day details under the calendar

On the calendar screen, replace the day bottom sheet with a details zone shown
directly under the calendar. The calendar stays fixed in the upper half of the
screen. The zone below takes the rest and scrolls on its own (never the calendar).
Tapping a day fills it with: the date, the phase, the flow level, the symptoms
(icon and name), the note, and an "estimate" label for predicted days.

Show only what exists: no "not a period day" text, and no text when nothing is
registered. Keep the existing (+) button working in the new zone. Remove the
ModalBottomSheet and its unused code. Strings in English and French.

Don't change the database or the other screens.

---

# Add default zone under the calendar

When no day is selected, the zone under the calendar shows one line: "Phases are
estimates and every cycle is different" (English and French strings). Remove the
"phases are rough estimates" line from the day details of a selected day, and delete
its unused strings. Don't change anything else.

---

# Center the add button at the bottom of day details

In the details zone, move the (+) button to the bottom center and keep it fixed (it
stays visible when the content scrolls). It still opens the day edit page. Add a
content description "Add or edit details" if it is missing. Don't change anything else.

---

# Add fertile window to the day display model

In the plain Kotlin day display model, add a flag "inFertileWindow", set from the
existing fertile window computation (false when no window can be computed or when
tracking is paused). Unit tests: inside the window, outside, no window, paused.

Don't touch the UI or the database.

---

# Show fertile window icon on the calendar

Show a small icon on calendar days where inFertileWindow is true, in the same small
style as the other cell symbols, with a content description. Add the icon and its
label to the legend sheet. Keep the day number readable. Strings in English and
French. Don't change the computation or the database.

---

# Clean up Home layout

On the Home screen:
- remove the "Log period" button
- move the "Cycle day" line below all the other cells
- replace the "Calendar" button with a calendar icon next to the "Cycle day" count
  (content description "Open calendar"), which opens the calendar
- remove the strings and code that became unused

Update the Home state tests. Don't change the database or the prediction logic.

---

# Show last cycle in the next period estimate

In the plain Kotlin Home state, add the last cycle's start and end dates (from the
derived periods). In the "Next period estimate" cell, add one line such as "Last
cycle: 3 Dec - 8 Dec". If the end is unknown, show only the start, and show nothing
if there is no cycle. Unit tests: complete cycle, open cycle, no cycle. Strings in
English and French. Don't change the database.

---

# Add date ranges for Home cell highlights

Write a plain Kotlin function that returns the date range to highlight for each
Home cell: the current phase's days, the fertile window days, and the estimated next
period days. Return nothing when there is no data, no prediction, or tracking is
paused. Unit tests: normal case, a range spanning two months, no prediction, paused.

Don't touch the UI or the database.

---

# Add highlight state to the calendar

Let the calendar open on a given month with a range of highlighted days, passed
through navigation. The highlight state lives in the calendar ViewModel and is
cleared when the next day is selected. Highlighted days get an outline or marker, not
only a color. Unit tests for the state: set, cleared on selection, month shown.

Don't change Home yet or the database.

---

# Make Home cells open the calendar

Make the phase, fertile window and next period estimate cells on Home clickable.
Each opens the calendar on the related month with its range highlighted, using the
range function and the calendar highlight state. A cell with no range is not
clickable. Add a click label "Show on calendar" (English and French). Don't change
the database.

---

# Add cycle progression model

Write a plain Kotlin model for the progression from the last cycle start to the
next estimated start: the list of days with their phase, the index of today, and the
two short date labels (for example "3 Dec" and "31 Dec"). Return nothing when there
is no prediction or tracking is paused. Unit tests: normal cycle, a late cycle
(today beyond the estimate), no prediction, paused.

Don't touch the UI or the database.

---

# Draw cycle progression row on Home

On Home, right after the "Cycle day" count, draw the progression model as a row of
small squares, one per day, using the same phase colors as the calendar. Mark the
current day with an arrow or a line (not only a color). Show the two date labels at
the ends, the second marked as an estimate. If the row is too wide for a phone, use
a compact segmented bar instead. Hide the row when the model is empty.

Strings in English and French. Don't change the model or the database.

---

# Open calendar from the progression row

Make the progression row on Home clickable: it opens the calendar on the current
day. Add one content description summarizing it (cycle day X of about Y, current
phase), in English and French. Don't change anything else.

---

# Add short factual phase descriptions

Add one short factual description per phase (menstrual, follicular, estimated
mid-cycle, luteal) in English and French: roughly when it happens in the cycle and
what happens in the body, in plain words. No tips, no personalized message and no
medical claims. Make sure the parity test passes. Strings only, no UI changes.

---

# Add phase info button on Home

Bug: the "cycle phases" button on Home shows the personalized daily message. Remove
that button. Add a small (i) icon next to the phase name in the Home phase cell
(content description "About this phase"). It opens a short dialog with the current
phase's factual description and a link to the full "Cycle phases" screen. Keep the
daily message in the cell. Strings in English and French. Don't change the database.

---

# 

---


# Commit messages

0.1   Disable backups and confirm no internet permission
1.1   Add cycle model and average cycle length
1.2   Add next period estimate and average period duration
2.1   Add Room dependencies
2.2   Add Room entities and converters
2.3   Add DAOs and database
2.4   Add repository
2.5   Add DAO and repository tests
3.1   Add navigation
3.2   Add Home screen
3.3   Add Log period screen
4.1   Add calendar day computation
4.2   Add calendar month grid
4.3   Add period marking, legend and day tap
5.1   Add period merge logic
5.2   Merge overlapping periods when logging
6.1   Add day removal logic
6.2   Add repository functions for period corrections
6.3   Add edit, remove and undo UI for periods
7.1   Add symptom and flow types
7.2   Add day log repository
7.3   Add day log screen
7.4   Show logged day indicator on the calendar
8.1   Add reminder scheduling logic
8.2   Add reminder settings, channel and permission
8.3   Schedule reminders with WorkManager
8.4   Add Settings screen with reminders
9.1   Add export and import serialization
9.2   Add data export
9.3   Add data import
9.4   Add delete all data
10.1  Add new feature milestones to SPEC.md
11.1  Add calendar swipe between months
11.2  Add cycle phase computation
11.3  Show cycle phases in the UI
11.4  Add late-cycle logic
11.5  Show late-cycle count on Home
12.1  Add language setting
12.2  Add Help page
12.3  Add French Help strings and parity test
13.1  Add reminder model and scheduling
13.2  Add reminder storage and migrate fixed reminders
13.3  Reschedule reminders when the prediction changes
13.4  Add reminder creator UI
14.1  Add shortcut logic
14.2  Add launcher shortcuts
15.1  Fix calendar layout to 6 rows
15.2  Add legend bottom sheet
15.3  Add day display model
15.4  Add per-day symbols to calendar cells
15.5  Move Help and Settings to corner icons
16.1  Add range selection logic
16.2  Add drag-to-log period range
16.3  Add inline day details panel
17.1  Update SPEC.md for period-day model
18.1  Add ovulation and fertile window estimate
18.2  Add phase descriptions (English)
18.3  Add phase descriptions (French) and parity test
18.4  Show phase info and fertile days in the calendar
18.5  Add cycle phases screen
18.6  Add supportive messages and selection logic
18.7  Show daily message on Home
19.1  Add pause state and average exclusion
19.2  Add pause tracking UI
19.3  Include pause state in export and import
20.1  Add period grouping from period days
20.2  Add per-day entity and Room migration
20.3  Add repository API for period days
20.4  Use derived periods in predictions
20.5  Add day-based export and import format
21.1  Add day bottom sheet
21.2  Add day edit route and (+) button
21.3  Add day edit form with defaults
21.4  Add day removal with undo
21.5  Remove start/end period flow
21.6  Add day flow ViewModel tests
22.1  Mark period days from drag selection
22.2  Update launcher shortcuts for period days
22.3  Align reminders and late-cycle count with period days
22.4  Drop old cycle tables
Drop old cycle tables
Fix calendar swiping across months
Fix action buttons layout in day details
Remove the short "estimate only - not contraception" line