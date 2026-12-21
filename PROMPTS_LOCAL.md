# PROMPTS_LOCAL.md — Local-sized mirror of PROMPTS_CLOUD.md (Ollama)

This file follows the exact same milestone order as PROMPTS_CLOUD.md.

Each CLOUD milestone has the same major number here. Minor numbers split that milestone into smaller tasks suitable for a local model with a 16k–32k context.

How to use
One prompt per session: type /new in OpenCode, check you are in Build mode (not Plan), then paste ONE prompt.
Don't attach this file to the agent.
After each prompt: let it build and run the tests (AGENTS.md says so), read git diff, run the app on your phone if the step changes the UI, commit, then move the CURRENT marker.
Everything above the CURRENT marker is already done (as in PROMPTS_CLOUD.md).
Steps marked [CLOUD PREFERRED] change the database schema. A mistake there can corrupt local data, so use a cloud model when possible, and commit before starting.
If the agent prints code instead of editing files, check Build mode first, then split the step further.
Keep this file and PROMPTS_CLOUD.md synchronized. When adding a milestone, give it the same major number in both files.

# 00.1 — Disable backups and confirm no internet permission

In AndroidManifest.xml set android:allowBackup="false" and make sure the backup rules (backup_rules.xml and data_extraction_rules.xml) exclude all app data.

Confirm there is no INTERNET permission.

Don't change anything else.

# 01.1 — Cycle data class and average cycle length

Create plain Kotlin (no Android, no Room) in its own package:

A data class Cycle(start: LocalDate, end: LocalDate?)
A function averageCycleLength(cycles): the average number of days between consecutive start dates over the last 6 cycles, ignoring gaps outside 15–60 days.
Handle unsorted input and duplicate start dates.
Return null if there are fewer than 2 distinct cycles.

Unit tests with fake data for each case. Don't touch the UI or the database.

# 01.2 — Next period estimate and average period duration

In the same package add:

estimateNextStart(cycles): the last start date plus the average cycle length, or null when there are fewer than 2 cycles.
averagePeriodDuration(cycles): computed from the cycles that have an end date.

Unit tests: normal data, single cycle, no data, unsorted input, duplicates, open cycles.

Don't touch the UI or the database.

# 02.1 — Add Room dependencies

Add Room (runtime, ktx, and the compiler through KSP) through the version catalog gradle/libs.versions.toml and the app build file.

Tell me which versions you chose and why.

Check that the project still builds.

Don't add entities yet.

# 02.2 — Entities and converters

Create the Room entities:

Cycle (id, start date, optional end date)
DayLog (date, optional symptoms, optional note)

Store dates as epoch days or ISO strings with type converters, and unit test the converters.

Don't add DAOs yet.

# 02.3 — DAOs and database

Create the DAOs:

Insert, update, delete and read cycles ordered by start date.
Read and save a day's log.

Create the AppDatabase with exportSchema enabled.

No network code, no data logging.

# 02.4 — Repository

Create a repository that exposes the DAOs and uses the prediction logic already written (estimated next start, averages).

Don't touch the UI.

# 02.5 — DAO and repository tests

Write instrumented or in-memory tests for the DAOs and repository, with fake data:

Insert
Ordering
Update
Delete
Day log save and read

# 03.1 — Navigation

Add Navigation Compose with two destinations, Home and Log period.

Each one is an empty screen with a title.

Strings in English and French.

# 03.2 — Home screen

Build the Home screen with a ViewModel (state exposed as StateFlow):

The next-period estimate from the repository, clearly labelled as an estimate.
The current cycle day if known.
A "Log period" button that goes to Log period.
A friendly empty state when there is no data.

No logic in the composables.

Strings in English and French.

# 03.3 — Log period screen

Build the Log period screen with a ViewModel:

Pick a start date and an optional end date with a date picker.
Validate that the end date isn't before the start date.
Save through the repository, then go back.

Strings in English and French.

Don't add the calendar, symptoms, reminders or lock.

# 04.1 — Calendar day computation (pure Kotlin)

Write a plain Kotlin function that, for a given month, returns which days are in a logged period and which are in the predicted next period.

Unit tests:

Month boundaries
A period spanning two months
No data

# 04.2 — Month grid

Add a calendar screen reachable from Home.

Build a month view with Compose (no third-party calendar library), Monday as the first day of the week, previous and next month buttons, and today highlighted.

State in a ViewModel.

Strings in English and French.

# 04.3 — Marking, legend and tap

On the calendar:

Mark the days of logged periods.
Mark predicted days in a lighter style.
Add a legend that labels predictions as estimates.
Tapping a day opens the Log period screen with that date pre-filled.

Make cells accessible: don't rely on color alone and add content descriptions.

Strings in English and French.

# 05.1 — Merge logic (pure Kotlin)

Write a plain Kotlin function that merges a new period with existing ones: periods that overlap or are adjacent (consecutive days) become one period (earliest start, latest end).

Unit tests:

Overlap
Adjacent days
Fully contained range
Several periods merged at once
Same start date
No existing periods

# 05.2 — Use the merge when logging

Use the merge function in the repository when a period is logged, in one database transaction.

Logging a single day next to an existing period extends that period.

Replace the generic save error with specific messages (for example, an invalid date range vs. a database failure).

Log the exception type in debug only, never user data.

Check that the prediction logic still gets one entry per real period.

# 06.1 — Removal logic (pure Kotlin)

Write a plain Kotlin function removeDay(periods, day):

A day in the middle splits the period in two.
A first or last day shrinks it.
A single-day period is deleted.
A day that is in no period changes nothing.

Unit tests for each case.

# 06.2 — Repository functions for corrections

Add to the repository:

removeDay
deletePeriod
updatePeriod

The merge rules apply to updatePeriod.

Each runs in one transaction and returns the previous state, so the UI can undo.

# 06.3 — Correction UI

Add:

"Remove this day" on a logged day, with a confirmation dialog that names the date.
Deleting a whole period, with a confirmation dialog.
Editing a period's start and end dates by reusing the Log period screen.
A Snackbar with "Undo" after a confirmed removal or deletion.

The actions must be reachable without long-press only (visible button or menu).

Strings in English and French.

# 07.1 — Symptom and flow types [CLOUD PREFERRED if the schema changes]

Add an enum Symptom:

cramps
headache
fatigue
mood changes
bloating
back pain
nausea

Add an enum FlowLevel:

none
light
medium
heavy

Both must be stored as stable keys, never as translated text.

Update the DayLog entity with flow level and symptoms, using converters.

If the schema changes, add a Room migration with a migration test.

# 07.2 — Day log repository

In the repository add save, update and delete for a day's log.

Saving an empty log deletes it.

A log can exist on any day, whether or not it is part of a period.

If a day is removed from a period, its flow level is cleared but symptoms and notes are kept.

Unit tests:

Save
Update
Delete when empty
Enum mapping

# 07.3 — Day log screen

Build a day log screen, opened from the calendar with an "Add details" action next to the existing day actions.

It shows the date and lets the user:

Pick symptoms (multi-select chips).
Choose a flow level (optional).
Write a note (max 500 characters).

Use a ViewModel.

Strings in English and French.

# 07.4 — Calendar indicator for logged days

On the calendar, days with a log show a small indicator, not relying on color alone, with a content description.

# 08.1 — Reminder scheduling logic (pure Kotlin)

Write plain Kotlin that computes when each reminder fires:

"Upcoming period": N days before the predicted start (N = 1, 2 or 3 days), nothing if there is no prediction.
"Daily log": at a chosen time each day.

Unit tests:

The prediction changes.
No prediction.
The chosen time already passed today.

# 08.2 — Reminder settings, channel and permission

Store the two reminder settings in DataStore (both off by default).

Create a notification channel (required from Android 8).

Request POST_NOTIFICATIONS (Android 13 and above) only when the user turns a reminder on, with a clear explanation.

If it is denied, show a message and leave the switch off.

Notification content is discreet: generic text and private lock screen visibility.

No network code.

# 08.3 — WorkManager scheduling

Schedule and cancel the reminders with WorkManager according to the settings (no exact-alarm permission).

Reschedule the upcoming-period reminder whenever the prediction changes.

Make sure reminders survive a reboot.

# 08.4 — Settings screen

Add a Settings screen (new destination) with both reminders:

A switch for each.
The N selector for the upcoming-period reminder.
A time picker for the daily one.

Strings in English and French.

Don't add lock or export.

# 09.1 — Export and import serialization (pure Kotlin)

Write plain Kotlin that serializes all periods and day logs to JSON, with a format version number and the export date, and reads them back.

Validate the content before anything is changed.

Unit tests:

Round trip
Invalid file
Unknown version
Empty data
Duplicate periods

# 09.2 — Export UI

In Settings add "Export my data".

Use the system file picker (Storage Access Framework, CreateDocument), so no storage permission is needed.

Show a note that the exported file is not encrypted.

Don't log the exported content.

Strings in English and French.

# 09.3 — Import UI

In Settings add "Import data", using OpenDocument.

Validate the file first.

On a valid file, ask whether to replace the existing data or merge (merge follows the period merge rules).

Apply everything in one database transaction.

Show a clear error for invalid files without changing any data.

Strings in English and French.

# 09.4 — Delete all data

In Settings add "Delete all my data" with a double confirmation (a dialog, then typing the word DELETE or a second confirmation).

It deletes the database content and the settings and cancels all scheduled reminders.

Strings in English and French.

# 10.1 — Update SPEC.md with the new milestones

Add these features to SPEC.md as new milestones:

Calendar swipe between months
Cycle phases (estimates)
Late-cycle day count
Help page
In-app language toggle
Custom reminders relative to the predicted start
Launcher shortcuts to log start or end

Edit only SPEC.md.

# 11.1 — Swipe between months

On the calendar, swipe left and right to change the month (HorizontalPager), in addition to the existing buttons.

Keep the displayed month stable across rotation.

# 11.2 — Phase computation (pure Kotlin)

Write a plain Kotlin function that returns the phase of any date (menstrual, follicular, estimated mid-cycle, luteal), computed from the average cycle length and the average period duration.

Phases are rough estimates.

Unit tests:

Normal cycle
Short and long cycles
First day
Last day
No data

# 11.3 — Phases in the UI

Show the current phase on the Home screen.

Color the calendar days by phase, with a legend.

Don't rely on color alone (labels or patterns).

Label phases as estimates and don't give any fertility, contraception or medical advice.

Strings in English and French.

# 11.4 — Late-cycle logic (pure Kotlin)

Write plain Kotlin that returns how many days late the cycle is: today is past the predicted start date and no new period is logged.

Return nothing if there is no prediction.

Beyond 60 days past the last start, stop counting and return a neutral state.

Unit tests:

Late by 1 day
Late by many days
No data
A new period logged during the late period

# 11.5 — Late-cycle count on Home

On the Home screen show the late-day count with neutral wording and no alarming message.

If there is no prediction, show nothing.

In the neutral state show a calm message instead.

Strings in English and French.

# 12.1 — Language setting

In Settings add a language choice (System default, English, French) that applies immediately.

Use the per-app language APIs (AppCompatDelegate.setApplicationLocales or LocaleManager), add locales_config.xml, and make sure it works on the minSdk.

Strings in English and French.

# 12.2 — Help page

Add a Help page reachable from Settings and from the Home screen.

Include:

How to log a period.
How predictions and phases work (and that they are estimates).
How to correct a mistake.
What data is stored (only on this phone, no account, no network).
How to export and delete data.
A short disclaimer that the app is not a medical device or a contraception method.

Keep it short, use headings, and make it accessible (content descriptions, readable text size).

# 12.3 — Help in French and parity test

Add the French translation of all the Help strings.

Add a test that checks that every English string has a French one.

# 13.1 — Reminder model and scheduling (pure Kotlin)

Write plain Kotlin for a reminder:

An offset in days before or after the predicted start of the next period.
A time of day.
An optional label.
On/off.
Also a "daily at a time" type.

Compute the next fire time.

Unit tests:

Offsets before and after
A prediction change
A time already passed today
No prediction

# 13.2 — Reminder storage and migration [CLOUD PREFERRED]

Store the reminders (Room or DataStore).

Migrate the two existing fixed reminders (upcoming period, daily log) into the new model without losing the user's settings.

Add a migration test.

# 13.3 — Reminder scheduling

Reschedule all relative reminders whenever the prediction changes (a period is logged, edited or removed).

If there is no prediction, don't fire.

Keep WorkManager, no exact-alarm permission, the notification channel and the POST_NOTIFICATIONS flow.

The label is shown only if "show details on lock screen" is enabled, otherwise generic text.

No logging of dates.

# 13.4 — Reminder creator UI

In Settings add a list of reminders with an "Add reminder" form:

Offset before or after.
Time.
Optional label.
On/off.
Or a daily reminder type.

Allow editing and deleting existing reminders.

Show a hint in the list when there is no prediction.

Strings in English and French.

# 14.1 — Shortcut logic (pure Kotlin)

Write plain Kotlin for two actions:

startToday: creates a period starting today with the merge rules. If a period already covers today, say so and change nothing.
endToday: sets today as the end of the most recent open period. If none is open, return a clear message and change nothing. Reject an end date before the start date.

Unit tests:

No open period
An already ended period
A start when one already exists
Merge with an adjacent period

# 14.2 — Launcher shortcuts and trampoline activity

Add two launcher shortcuts, "Period started today" and "Period ended today", defined in shortcuts.xml and declared in the manifest.

Each one opens a transparent trampoline activity with no UI that runs the action through the repository in one transaction, shows a short Toast and finishes.

Add icons and labels in English and French.

Don't log any user data.

# 15.1 — Fixed calendar layout

Make the calendar grid always reserve space for 6 week rows, whatever the month, so everything below the grid never moves when swiping between months.

# 15.2 — Legend bottom sheet

Remove the permanent legend from the layout.

Add a small info icon next to the month title.

Tapping it opens the full legend in a bottom sheet (phases, flow levels, symptom symbols, period and estimated days).

Strings in English and French.

# 15.3 — Day display model (pure Kotlin)

Write a plain Kotlin mapping from a day's data to a display model:

Flow level
Up to 2 symptom icons plus a count of the others
A note flag

Unit tests:

No data
Flow only
Many symptoms
Note only
Everything

# 15.4 — Day cell symbols

Show each day's logged data directly in its calendar cell:

Flow level as a drop icon whose fill intensity depends on the level, with distinct shapes or a number of drops, not only a color.
One small icon per symptom type (2 at most, then "+N").
A note indicator.

Keep the day number readable, don't rely on color alone, and add content descriptions that name the day's data.

# 15.5 — Corner icons for Help and Settings

Turn Help and Settings into small icon buttons in the top corner of the Home screen and the calendar.

Remove the large buttons or menu entries.

# 16.1 — Range selection logic (pure Kotlin)

Write plain Kotlin for a drag range: from a start day and an end day (forward or backward) it returns the list of days.

Handle a single day and a range that overlaps existing periods.

Unit tests:

Forward
Backward
Single day
Overlap with existing periods

# 16.2 — Drag gesture on the calendar

Add range selection: long-press a day, then drag to another day.

Highlight the days between live, with the start and end clearly marked.

On release show a confirmation ("Log period from X to Y?") with Save and Cancel.

Saving applies the merge rules in one transaction.

A drag that ends on the same day is a single-day period after confirmation.

Dragging works within the visible month.

Make sure it doesn't conflict with the swipe between months.

Keep the Log period screen as an accessible alternative.

If dragging across months is not feasible, tell me it was left out.

Strings in English and French.

# 16.3 — Inline day details panel

When a day is tapped, show its details in a panel directly below the calendar, without opening another screen:

The date.
Whether it belongs to a period or is estimated.
Its flow level.
Symptoms (with icons and names).
The full note.

Add buttons to edit the day log and to remove the day from a period (with the existing confirmation).

If there is no data, show a short empty state and an "Add details" button.

The panel has a stable height or scrolls, so the calendar doesn't jump.

# 17.1 — Update SPEC.md for the period-day model

Update SPEC.md: periods are now modeled as individual period days (consecutive days form a period).

Tapping a day opens a bottom sheet with its details and a (+) button.

Adding a day to the cycle is: tap the day, tap (+), Save, with a default flow of medium.

Edit only SPEC.md.

# 18.1 — Ovulation and fertile window (pure Kotlin)

In the prediction package add plain Kotlin functions:

estimateOvulation(nextPeriodStart): the date 14 days before the predicted next period start.
fertileWindow(...): from 5 days before ovulation to the ovulation day included.

Return no fertile window when there are fewer than 3 logged cycles, or when cycle lengths vary a lot (longest minus shortest above 7 days).

Return the reason too, so the UI can explain it.

Unit tests:

Regular cycle
Fewer than 3 cycles
Irregular cycles
A late cycle

Don't touch the UI.

# 18.2 — Phase descriptions (English strings)

Add English string resources with a description for each phase (menstrual, follicular, estimated mid-cycle, luteal):

Roughly when it happens.
What happens in the body in simple terms.
What some people may feel.
One neutral line on the likelihood of pregnancy.
2 or 3 gentle tips.

Use cautious wording ("some people notice...", "you might feel...") and no medical claims.

Also add this string:

"This is an estimate based on your past cycles. It can be wrong, especially if your cycles are irregular. It must not be used as a contraceptive method."

Only strings, no code.

# 18.3 — Phase descriptions in French and parity test

Add French translations of all the phase strings, with the same tone.

Add or extend the test that checks that every English string has a French one.

# 18.4 — Phase info in the day details and fertile days on the calendar

In the day details view (the panel under the calendar, or the bottom sheet if it already exists), show the phase of the selected day with its short description.

When the day is in the estimated fertile window, also show the pregnancy likelihood line and the warning string.

On the calendar, mark fertile window days with a small symbol (not color alone) and add them to the legend sheet.

If no fertile window can be computed, show the reason instead.

# 18.5 — Cycle phases screen

Add a "Cycle phases" screen that lists the four phases with their full descriptions and says that every cycle is different and that phases are estimates.

Make it reachable from the legend sheet and from the Help page.

The strings already exist: reuse them.

# 18.6 — Supportive messages (strings and selection)

Add at least 6 short, warm messages per phase, in English and French (concrete small suggestions or kind observations, not generic "take care of yourself" talk).

Write a plain Kotlin function that picks a message from the phase and the date, always the same one for a given date.

Unit tests:

Every phase has 6 or more messages in both languages.
The selection is stable for a given date.

In your final answer, list the new strings so I can review the wording.

# 18.7 — Show the message on Home

In the Home card that shows the current phase, display the daily message from the previous step.

When the cycle is late, or there is no data, show a neutral message or nothing.

# 19.1 — Pause state and averages (pure Kotlin and storage)

Store a pause state locally (DataStore): paused or not, and the start date of the pause.

Add a plain Kotlin function that excludes the paused time from cycle-length averages, so a long pause does not count as a very long cycle.

Unit tests:

No pause
A pause of many weeks
Resume
A pause that starts and ends inside a cycle

Don't touch the UI.

# 19.2 — Pause tracking in Settings and Home

In Settings add "Pause tracking" with the explanation:

"Predictions, phases and period reminders are turned off while tracking is paused"

While paused:

No predictions, phases, fertile window or late-day count.
Reminders tied to the predicted start are suspended, not deleted.
Daily log reminders stay.
Symptoms and notes can still be logged.

Home shows a calm message and a "Resume tracking" button.

Resuming reschedules the reminders.

Strings in English and French.

# 19.3 — Pause state in export and import

Include the pause state in the export and import.

Bump the export format version by one and keep importing all the older versions.

Tests:

Round trip with a pause
Import of an older version

# 20.1 — Derive periods from period days (pure Kotlin)

Create a plain Kotlin function (no Android, no Room) in the existing prediction package:

groupPeriodDays(days: Set<LocalDate>): List<Period>

where Period has start, end and length in days.

Consecutive days form one period. Any gap of one or more days starts a new period.

The result is sorted by start date.

Add unit tests:

Empty set
Single day
Consecutive days
Two separate periods
Unsorted input
A gap of exactly one day
Month and year boundaries

Don't touch the database or the UI.

# 20.2 — Per-day entity and Room migration [CLOUD PREFERRED]

Add a Room entity DayEntry:

date (epoch day, primary key)
isPeriodDay (boolean)
flowLevel (nullable enum stored as a stable key)
symptoms (set of stable keys)
note (nullable text)

Add DAO queries:

Get by date
Get all period days ordered by date
Get a date range
Upsert
Delete by date

Bump the database version and write a Migration from the current schema:

Every existing period (start..end) becomes one DayEntry per date with isPeriodDay = true and flow = medium.
An open period with no end becomes only its start day.
Existing day log rows are merged into the DayEntry of the same date, keeping flow, symptoms and note.
Keep the old tables untouched for now.

Export the schema.

Write a migration test with fake data:

Single-day period
Multi-day period
Open period
Day logs outside any period
A day log inside a period

Don't touch the UI.

# 20.3 — Repository API for period days

In the repository add these functions:

markPeriodDay(date, flow = medium)
unmarkPeriodDay(date)
saveDayDetails(date, isPeriodDay, flow, symptoms, note)
deleteDayDetails(date)

Each one returns the previous state of that day (a nullable DayEntry) so the UI can undo, and each runs in one database transaction.

Also expose the derived periods, using groupPeriodDays on the period days.

Add tests (in-memory database or fake DAO):

Mark
Unmark
Save with defaults only
Delete
Previous state returned

Don't touch the UI or the old repository functions yet.

# 20.4 — Use derived periods in predictions

Make the prediction, phase, fertile window (if present) and late-cycle logic read the periods derived from DayEntry (via groupPeriodDays) instead of the old cycle table.

Their behavior must not change.

Add tests that run the same fake data through the old input and the new input and expect identical results:

Average cycle length
Next period estimate
Current phase
Late days

Don't change the UI layout.

# 20.5 — Export and import with the day-based format

Bump the export format version by one and write DayEntry data (date, isPeriodDay, flow, symptoms, note).

Keep importing the older versions: convert each period (start..end) and each day log into DayEntry rows, with the same rules as the Room migration.

Tests:

Round trip of the new version
Import of an older version
Invalid file
Unknown version
Empty data

Don't change the Settings screen layout.

# 21.1 — Day bottom sheet (read only)

On the calendar, tapping a day opens a ModalBottomSheet covering about half of the screen, with the calendar still visible above it.

It shows:

The date
Whether it is a period day
The flow level
The symptoms (icon and name)
The note
An "estimate" label for predicted days

If the day has nothing, show a short empty state.

Put the state in the calendar ViewModel.

Strings in English and French.

If an old day details panel exists under the calendar, remove it and use the sheet instead.

Don't add any button in the sheet yet.

# 21.2 — (+) button and day edit route

In the day bottom sheet add a (+) button with the content description "Add or edit details".

It navigates to a new route "dayEdit/{date}".

Create an empty Compose screen for that route that shows only the date and a back button.

Strings in English and French.

Don't build the form yet.

# 21.3 — Day edit form with defaults

Build the form of the dayEdit screen:

A switch "Period day", on by default when the day is not one yet.
A flow selector shown first (light, medium, heavy), with medium preselected for a newly marked day.
Symptom chips (multi-select) and a note field (max 500 characters).
Save and Cancel buttons.

Save calls saveDayDetails and goes back to the calendar.

Tapping a day, then (+), then Save, with no other change, must mark the day as a period day with medium flow.

Put the logic in a ViewModel.

Strings in English and French.

# 21.4 — Remove a day and undo

On the dayEdit screen:

Turning the "Period day" switch off and saving removes the period-day mark but keeps symptoms and note.
Add a "Delete all details for this day" action.

Both ask for a confirmation first.

After saving or deleting, show a Snackbar with "Undo" that restores the previous state returned by the repository.

Strings in English and French.

# 21.5 — Remove the start/end flow

Remove the old "Log period" screen with start and end dates, and all "start period" and "end period" wording.

The Home "Log period" button now opens dayEdit for today.

Remove the old calendar tap behavior and any unused strings, routes and ViewModels left from that flow.

Make sure the app builds and the tests pass.

Don't change the database.

# 21.6 — ViewModel tests for the day flow

Add unit tests for the dayEdit ViewModel and the bottom sheet state:

Default values for a new day
Saving with only the defaults
Marking and unmarking a period day
Delete all details
Undo restores the previous state

Don't change production code except to make it testable.

# 22.1 — Drag selection marks period days

Update the calendar drag selection (long-press, then drag over days).

After the user confirms, mark every day in the range as a period day with the default flow, using markPeriodDay.

Days that already have details keep their flow, symptoms and note.

Days already marked stay marked.

Update the unit tests of the range logic:

Forward
Backward
Single day
A range that includes already marked days

# 22.2 — Launcher shortcuts for period days

Replace the two launcher shortcuts "Period started today" and "Period ended today" with:

"Log today as a period day" (markPeriodDay for today)
"Remove today from period days" (unmarkPeriodDay for today)

Keep the transparent trampoline activity with a Toast and no UI.

Update shortcuts.xml, the labels in English and French, and the tests.

# 22.3 — Check reminders and the late-cycle count

Make sure the custom reminders scheduling and the late-cycle count use the derived periods and the predicted start.

Fix what doesn't.

Remove dead code, unused strings and tests that belong to the old start/end flow.

Don't touch the database schema in this step.

# 23.1 — Drop the old cycle tables [CLOUD PREFERRED]

Remove the old Cycle and DayLog entities and DAOs and any repository code, mappers or tests that still use them.

Their data already lives in DayEntry.

Add a Room migration that drops their tables.

Bump the version and export the schema.

Add a migration test with realistic fake data that checks:

DayEntry data survives.
The old tables are gone.

Build, run the tests, and don't change the UI.

# 24.1 — Edge detection and auto-paging (pure Kotlin) [CURRENT]

Write plain Kotlin for the drag selection across months:

A function that, from the finger position and the calendar bounds, returns previous, next or none. The left and right edges give previous and next. An empty cell before the 1st or after the last day of the month also gives previous or next.
An auto-paging timer model: the first month change after about 600 ms at an edge, then one every about 800 ms, and it stops when the finger leaves the edge.

Unit tests:

Left edge
Right edge
Empty cell before the 1st
Empty cell after the last day
Inside the grid
Timing: first delay, repeat, stop

Don't touch the UI or the database.

# 24.2 — Selection state across months

In the calendar ViewModel, keep the drag anchor fixed when the visible month changes, and compute the highlighted range between the anchor and the day under the finger, in any direction and across months.

Unit tests:

Forward into the next month
Backward into the previous month
Across a year boundary
Same day
Three months apart
Drag cancelled

Don't touch the gesture code yet.

# 24.3 — Wire the drag across months

In the calendar gesture code, use the two previous steps:

When the finger is at an edge or over an empty cell, page to the previous or next month with the auto-paging timer.
The anchor stays fixed and the highlight is live across months.
On release show the existing confirmation with the real dates, then save as now.

A normal swipe, the remove dialog on a long press released without moving, the buttons, the 6-row layout and rotation stability must keep working. Cancel the drag cleanly on rotation.

Don't change the database or other screens.

# 25.1 — Fix action buttons layout in day details [CURRENT]

In the day details, the "Delete period" button is squeezed and its label wraps one letter per line.

Fix only that action area:

Use a wrapping row or stack the buttons vertically.
Remove any weight or fixed width that shrinks them.
Labels must stay fully visible in French and at the largest font size.

Change nothing else.

# 26.1 — Remove the short "estimate only - not contraception" line

Find every place where the short line "estimate only - not contraception" is shown (any screen, panel, sheet or legend).

Remove it, along with its unused English and French strings.

Leave the longer fertile window warning and the Help disclaimer alone, since those are different texts.

Update the string tests if needed.

Don't change anything else.

# 27.1 — Show day details under the calendar

On the calendar screen, replace the day bottom sheet with a details zone shown directly under the calendar.

The calendar stays fixed in the upper half of the screen.

The zone below takes the rest and scrolls on its own (never the calendar).

Tapping a day fills it with:

The date
The phase
The flow level
The symptoms (icon and name)
The note
An "estimate" label for predicted days

Show only what exists:

No "not a period day" text.
No text when nothing is registered.

Keep the existing (+) button working in the new zone.

Remove the ModalBottomSheet and its unused code.

Strings in English and French.

Don't change the database or the other screens.

# 27.2 — Add default zone under the calendar

When no day is selected, the zone under the calendar shows one line:

"Phases are estimates and every cycle is different"

Add English and French strings.

Remove the "phases are rough estimates" line from the day details of a selected day, and delete its unused strings.

Don't change anything else.

# 27.3 — Center the add button at the bottom of day details

In the details zone, move the (+) button to the bottom center and keep it fixed (it stays visible when the content scrolls).

It still opens the day edit page.

Add a content description "Add or edit details" if it is missing.

Don't change anything else.

# 28.1 — Add quick period-day toggle

In the day details zone under the calendar:

Add a toggle "Period day" that shows whether the selected day is a period day and lets me change it immediately (markPeriodDay or unmarkPeriodDay), with no need to open the edit page.

Keep the flow, symptoms and note of the day when unmarking.

Show the Undo Snackbar after a toggle, like in the edit page.

The toggle is accessible and hidden or disabled while tracking is paused only if that already applies to marking days.

Strings in English and French.

Update unit tests for the toggle (mark, unmark, undo).

Don't change the database.

# 28.2 — Verify the centered edit button and toggle layout

Check that the (+) button remains fixed at the bottom center of the details zone, even when its content scrolls.

Check that the toggle and button don't overlap at large font sizes and on small phone screens.

Both controls must remain accessible.

Don't change any other behavior or layout.

# 29.1 — Add fertile window to the day display model

In the plain Kotlin day display model, add a flag "inFertileWindow", set from the existing fertile window computation (false when no window can be computed or when tracking is paused).

Unit tests:

Inside the window
Outside
No window
Paused

Don't touch the UI or the database.

# 29.2 — Show fertile window icon on the calendar

Show a small icon on calendar days where inFertileWindow is true, in the same small style as the other cell symbols, with a content description.

Add the icon and its label to the legend sheet.

Keep the day number readable.

Strings in English and French.

Don't change the computation or the database.

# 30.1 — Clean up Home layout

On the Home screen:

Remove the "Log period" button.
Move the "Cycle day" line below all the other cells.
Replace the "Calendar" button with a calendar icon next to the "Cycle day" count (content description "Open calendar"), which opens the calendar.
Remove the strings and code that became unused.

Update the Home state tests.

Don't change the database or the prediction logic.

# 30.2 — Show last cycle in the next period estimate

In the plain Kotlin Home state, add the last cycle's start and end dates (from the derived periods).

In the "Next period estimate" cell, add one line such as:

"Last cycle: 3 Dec - 8 Dec"

If the end is unknown, show only the start, and show nothing if there is no cycle.

Unit tests:

Complete cycle
Open cycle
No cycle

Strings in English and French.

Don't change the database.

# 31.1 — Add date ranges for Home cell highlights

Write a plain Kotlin function that returns the date range to highlight for each Home cell:

The current phase's days
The fertile window days
The estimated next period days

Return nothing when there is no data, no prediction, or tracking is paused.

Unit tests:

Normal case
A range spanning two months
No prediction
Paused

Don't touch the UI or the database.

# 31.2 — Add highlight state to the calendar

Let the calendar open on a given month with a range of highlighted days, passed through navigation.

The highlight state lives in the calendar ViewModel and is cleared when the next day is selected.

Highlighted days get an outline or marker, not only a color.

Unit tests for the state:

Set
Cleared on selection
Month shown

Don't change Home yet or the database.

# 31.3 — Make Home cells open the calendar

Make the phase, fertile window and next period estimate cells on Home clickable.

Each opens the calendar on the related month with its range highlighted, using the range function and the calendar highlight state.

A cell with no range is not clickable.

Add a click label "Show on calendar" (English and French).

Don't change the database.

# 32.1 — Add cycle progression model

Write a plain Kotlin model for the progression from the last cycle start to the next estimated start:

The list of days with their phase
The index of today
The two short date labels (for example "3 Dec" and "31 Dec")

Return nothing when there is no prediction or tracking is paused.

Unit tests:

Normal cycle
A late cycle (today beyond the estimate)
No prediction
Paused

Don't touch the UI or the database.

# 32.2 — Draw cycle progression row on Home

On Home, right after the "Cycle day" count, draw the progression model as a row of small squares, one per day, using the same phase colors as the calendar.

Mark the current day with an arrow or a line (not only a color).

Show the two date labels at the ends, the second marked as an estimate.

If the row is too wide for a phone, use a compact segmented bar instead.

Hide the row when the model is empty.

Strings in English and French.

Don't change the model or the database.

# 32.3 — Open calendar from the progression row

Make the progression row on Home clickable: it opens the calendar on the current day.

Add one content description summarizing it (cycle day X of about Y, current phase), in English and French.

Don't change anything else.

# 33.1 — Add short factual phase descriptions

Add one short factual description per phase (menstrual, follicular, estimated mid-cycle, luteal) in English and French:

Roughly when it happens in the cycle.
What happens in the body, in plain words.

No tips, no personalized message and no medical claims.

Make sure the parity test passes.

Strings only, no UI changes.

# 33.2 — Add phase info button on Home

Bug: the "cycle phases" button on Home shows the personalized daily message.

Remove that button.

Add a small (i) icon next to the phase name in the Home phase cell (content description "About this phase").

It opens a short dialog with the current phase's factual description and a link to the full "Cycle phases" screen.

Keep the daily message in the cell.

Strings in English and French.

Don't change the database.

# 34.1 — Unmark rule (pure Kotlin)

Write a plain Kotlin function that applies the "remove from period" rule to a day entry:

The period-day mark and the flow level are cleared.
Symptoms and the note are kept.
If nothing is left (no symptoms, no note), the result is "delete the entry".

Unit tests:

Flow only
Flow and symptoms
Flow and a note
Nothing else
A day that is not a period day (no change)

Don't touch the UI or the database.

# 34.2 — Use the unmark rule everywhere

Make unmarkPeriodDay in the repository use the rule from the previous step, in one transaction, returning the previous state for undo.

Make the day details toggle and the dayEdit switch go through it, with no duplicated logic in the ViewModels.

Marking the day again starts from the default flow (medium).

Update the existing tests that expected the flow to be kept, and add tests:

Unmark clears the flow
Mark again gives medium
Undo restores the flow
Delete all details is unchanged

Don't change the database schema.

# 35.1 — Find the period containing a day (pure Kotlin)

Write a plain Kotlin function that, from the set of period days and a date, returns the period (start, end) that contains it, or null.

Unit tests:

First day
Middle day
Last day
Single-day period
A day in no period
Two periods separated by a one-day gap
Month boundary

Don't touch the UI or the database.

# 35.2 — Repository: unmark a whole period

Add unmarkPeriod(date) to the repository.

It applies the unmark rule to every day of the period containing the date, in one transaction, and returns the previous state of every changed day so the UI can undo it in one transaction.

Tests:

A period of several days
Details on some days
Undo restores everything
Other periods untouched

Don't touch the UI.

# 35.3 — "Delete period" button in the day details

In the day details zone, show a "Delete period" button only when the selected day is a period day.

It opens a confirmation dialog that names the first and last dates of the period. After confirming, show an Undo Snackbar.

Add an accessibility custom action "Delete this period" on logged day cells.

Strings in English and French.

Don't change the calendar gestures yet.

# 35.4 — Long press on a logged day

On the calendar, a long press on a logged day, released without moving, opens the same confirmation dialog as the button.

A long press followed by a drag still starts the range selection. A long press on a day that is not logged is unchanged. A single tap only selects the day.

Make sure the drag and the month swipe still work.

Don't change anything else.