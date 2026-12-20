# PROMPTS_LOCAL.md: local-sized steps (Ollama, 16k context)

This file holds the REMAINING work from PROMPTS_STEPS.md, in the order you should run it,
cut into small steps for a local model.

How to use it:
- One prompt per session: type `/new` in OpenCode, check you are in Build mode (not Plan),
  then paste ONE prompt. Don't attach this file to the agent.
- After each prompt: let it build and run the tests (AGENTS.md says so), read `git diff`,
  run the app on your phone if the step changes the UI, commit, then move the CURRENT marker.
- Steps marked [CLOUD PREFERRED] change the database schema. A mistake there can corrupt
  local data, so use a cloud model for them when you can, and commit before you start.
- If the agent prints code instead of editing files, check Build mode first, then split the
  step further.
- Commit messages are listed at the end of the file.

---

### CURRENT ###
# 1.1 Derive periods from period days (pure Kotlin)

Create a plain Kotlin function (no Android, no Room) in the existing prediction package:
groupPeriodDays(days: Set<LocalDate>): List<Period>
where Period has start, end and length in days. Consecutive days form one period. Any gap
of one or more days starts a new period. The result is sorted by start date.

Add unit tests: empty set, single day, consecutive days, two separate periods, unsorted
input, a gap of exactly one day, month and year boundaries.

Don't touch the database or the UI.

---

# 1.2 Per-day entity and Room migration [CLOUD PREFERRED]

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

# 1.3 Repository API for period days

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

# 1.4 Use derived periods in predictions

Make the prediction, phase and late-cycle logic read the periods derived from DayEntry (via
groupPeriodDays) instead of the old cycle table. Their behavior must not change.

Add tests that run the same fake data through the old input and the new input and expect
identical results: average cycle length, next period estimate, current phase, late days.

Don't change the UI layout.

---

# 1.5 Export and import with the day-based format

Bump the export format version to 2 and write DayEntry data (date, isPeriodDay, flow,
symptoms, note).

Keep importing version 1: convert each period (start..end) and each day log into DayEntry
rows, with the same rules as the Room migration.

Tests: round trip of version 2, import of version 1, invalid file, unknown version,
empty data.

Don't change the Settings screen layout.

---

# 2.1 Day bottom sheet (read only)

On the calendar, tapping a day opens a ModalBottomSheet covering about half of the screen,
with the calendar still visible above it. It shows: the date, whether it is a period day,
the flow level, the symptoms (icon and name), the note, and an "estimate" label for
predicted days. If the day has nothing, show a short empty state.

Put the state in the calendar ViewModel. Strings in English and French.
If an old day details panel exists under the calendar, remove it and use the sheet instead.

Don't add any button in the sheet yet.

---

# 2.2 (+) button and day edit route

In the day bottom sheet add a (+) button with the content description "Add or edit
details". It navigates to a new route "dayEdit/{date}". Create an empty Compose screen for
that route that shows only the date and a back button.

Strings in English and French. Don't build the form yet.

---

# 2.3 Day edit form with defaults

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

# 2.4 Remove a day and undo

On the dayEdit screen:
- turning the "Period day" switch off and saving removes the period-day mark but keeps
  symptoms and note
- add a "Delete all details for this day" action

Both ask for a confirmation first. After saving or deleting, show a Snackbar with "Undo"
that restores the previous state returned by the repository.

Strings in English and French.

---

# 2.5 Remove the start/end flow

Remove the old "Log period" screen with start and end dates, and all "start period" and
"end period" wording. The Home "Log period" button now opens dayEdit for today. Remove the
old calendar tap behavior and any unused strings, routes and ViewModels left from that flow.

Make sure the app builds and the tests pass. Don't change the database.

---

# 2.6 ViewModel tests for the day flow

Add unit tests for the dayEdit ViewModel and the bottom sheet state: default values for a
new day, saving with only the defaults, marking and unmarking a period day, delete all
details, undo restores the previous state.

Don't change production code except to make it testable.

---

# 3.1 Drag selection marks period days

Update the calendar drag selection (long-press, then drag over days). After the user
confirms, mark every day in the range as a period day with the default flow, using
markPeriodDay. Days that already have details keep their flow, symptoms and note. Days
already marked stay marked.

Update the unit tests of the range logic: forward, backward, single day, a range that
includes already marked days.

---

# 3.2 Launcher shortcuts for period days

Replace the two launcher shortcuts "Period started today" and "Period ended today" with
"Log today as a period day" (markPeriodDay for today) and "Remove today from period days"
(unmarkPeriodDay for today). Keep the transparent trampoline activity with a Toast and no UI.

Update shortcuts.xml, the labels in English and French, and the tests.

---

# 3.3 Check reminders and the late-cycle count

Make sure the custom reminders scheduling and the late-cycle count use the derived periods
and the predicted start. Fix what doesn't. Remove dead code, unused strings and tests that
belong to the old start/end flow.

Don't touch the database schema in this step.

---

# 3.4 Drop the old tables [CLOUD PREFERRED]

Remove the old Cycle and DayLog entities and DAOs and add a migration that drops their
tables (their data already lives in DayEntry). Bump the version, export the schema, and add
a migration test that checks that DayEntry data survives.

---

# 4.1 Ovulation and fertile window (pure Kotlin)

In the prediction package add plain Kotlin functions:
- estimateOvulation(nextPeriodStart): the date 14 days before the predicted next period start
- fertileWindow(...): from 5 days before ovulation to the ovulation day included

Return no fertile window when there are fewer than 3 logged cycles, or when cycle lengths
vary a lot (longest minus shortest above 7 days). Return the reason too, so the UI can
explain it.

Unit tests: regular cycle, fewer than 3 cycles, irregular cycles, a late cycle.

Don't touch the UI.

---

# 4.2 Phase descriptions (English strings)

Add English string resources with a description for each phase (menstrual, follicular,
estimated mid-cycle, luteal): roughly when it happens, what happens in the body in simple
terms, what some people may feel, one neutral line on the likelihood of pregnancy, and 2 or
3 gentle tips. Use cautious wording ("some people notice...", "you might feel...") and no
medical claims.

Also add this string: "This is an estimate based on your past cycles. It can be wrong,
especially if your cycles are irregular. It must not be used as a contraceptive method."

Only strings, no code.

---

# 4.3 Phase descriptions in French and parity test

Add French translations of all the phase strings, with the same tone. Add or extend the test
that checks that every English string has a French one.

---

# 4.4 Phase info in the bottom sheet and fertile days on the calendar

In the day bottom sheet, show the phase of the selected day with its short description. When
the day is in the estimated fertile window, also show the pregnancy likelihood line and the
warning string. On the calendar, mark fertile window days with a small symbol (not color
alone) and add them to the legend sheet. If no fertile window can be computed, show the
reason instead.

---

# 4.5 Cycle phases screen

Add a "Cycle phases" screen that lists the four phases with their full descriptions and says
that every cycle is different and that phases are estimates. Make it reachable from the
legend sheet and from the Help page. The strings already exist: reuse them.

---

# 4.6 Supportive messages (strings and selection)

Add at least 6 short, warm messages per phase, in English and French (concrete small
suggestions or kind observations, not generic "take care of yourself" talk). Write a plain
Kotlin function that picks a message from the phase and the date, always the same one for a
given date.

Unit tests: every phase has 6 or more messages in both languages, and the selection is
stable for a given date.

In your final answer, list the new strings so I can review the wording.

---

# 4.7 Show the message on Home

In the Home card that shows the current phase, display the daily message from the previous
step. When the cycle is late, or there is no data, show a neutral message or nothing.

---

# 5.1 Pause state and averages (pure Kotlin and storage)

Store a pause state locally (DataStore): paused or not, and the start date of the pause.
Add a plain Kotlin function that excludes the paused time from cycle-length averages, so a
long pause does not count as a very long cycle.

Unit tests: no pause, a pause of many weeks, resume, a pause that starts and ends inside a
cycle.

Don't touch the UI.

---

# 5.2 Pause tracking in Settings and Home

In Settings add "Pause tracking" with the explanation "Predictions, phases and period
reminders are turned off while tracking is paused".

While paused: no predictions, no phases, no fertile window, no late-day count. Reminders tied
to the predicted start are suspended, not deleted. Daily log reminders stay. Symptoms and
notes can still be logged.

Home shows a calm message and a "Resume tracking" button. Resuming reschedules the reminders.
Strings in English and French.

---

# 5.3 Pause state in export and import

Include the pause state in the export and import. Bump the format version to 3 and keep
importing versions 1 and 2.

Tests: round trip with a pause, import of an older version.

---

# Commit messages

1.1  Add period grouping from period days
1.2  Add per-day entity and Room migration
1.3  Add repository API for period days
1.4  Use derived periods in predictions
1.5  Add day-based export and import format
2.1  Add day bottom sheet
2.2  Add day edit route and (+) button
2.3  Add day edit form with defaults
2.4  Add day removal with undo
2.5  Remove start/end period flow
2.6  Add day flow ViewModel tests
3.1  Mark period days from drag selection
3.2  Update launcher shortcuts for period days
3.3  Align reminders and late-cycle count with period days
3.4  Drop old cycle tables
4.1  Add ovulation and fertile window estimate
4.2  Add phase descriptions (English)
4.3  Add phase descriptions (French) and parity test
4.4  Show phase info and fertile days in the calendar
4.5  Add cycle phases screen
4.6  Add supportive messages and selection logic
4.7  Show daily message on Home
5.1  Add pause state and average exclusion
5.2  Add pause tracking UI
5.3  Include pause state in export and import