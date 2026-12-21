# PROMPTS_CLOUD.md — List of prompts to send to cloud-based AI models (Deepseek)

This file follows the exact same milestone order as PROMPTS_LOCAL.md.

Each LOCAL milestone has the same major number here. Minor numbers split that milestone into smaller tasks suitable for a local model with a 16k–32k context.

How to use
One prompt per session: type /new in OpenCode, check you are in Build mode (not Plan), then paste ONE prompt.
Don't attach this file to the agent.
After each prompt: let it build and run the tests (AGENTS.md says so), read git diff, run the app on your phone if the step changes the UI, commit, then move the CURRENT marker.
Everything above the CURRENT marker is already done (as in PROMPTS_LOCAL.md).
If the agent prints code instead of editing files, check Build mode first, then split the step further.
Keep this file and PROMPTS_LOCAL.md synchronized. When adding a milestone, give it the same major number in both files.

# 00 — Disable backups and confirm no internet permission

In AndroidManifest.xml set android:allowBackup="false" and make sure the backup and data extraction rules exclude all app data. Confirm there is no INTERNET permission. Don't change anything else.

01 — Add cycle prediction logic with unit tests

Create the cycle prediction logic as plain Kotlin (no Android or Room dependencies), in its own package, with unit tests.

Requirements:

A data class for a cycle: start date and optional end date (use java.time.LocalDate).
A function that computes the average cycle length (days between consecutive start dates) from the last 6 cycles, ignoring outliers outside 15-60 days.
A function that estimates the next period start date from the last start date and the average length. Return null if there are fewer than 2 cycles.
A function that computes the average period duration.
Edge cases: unsorted input, duplicate dates, a single cycle, no data.
Unit tests for each function and each edge case, with fake data.

Don't touch the UI or the database yet.

# 02 — Add Room database and repository

Add the Room database for Thaleia.

Add the Room dependencies through the version catalog (gradle/libs.versions.toml). Tell me which versions you chose and why.
Entities: Cycle (id, start date, optional end date) and DayLog (date, optional symptoms, optional note). Store dates in a way Room supports (for example epoch days or ISO strings, with type converters).
DAOs for insert, update, delete, and reading cycles ordered by start date, plus reading and saving a day's log.
A repository that exposes this and uses the prediction logic already written.
Database setup with exportSchema enabled, no network code, no data logging.
Instrumented or in-memory tests for the DAOs using fake data.

Don't touch the UI.

# 03 — Add home and log period screens

Build the first screens for Thaleia in Jetpack Compose.

Navigation (Navigation Compose) with two destinations: Home and Log period.
Home screen: shows the next-period estimate from the repository, clearly labelled as an estimate, the current cycle day if known, and a button "Log period".
Log period screen: pick a start date and an optional end date with a date picker, then save through the repository. Validate that the end date isn't before the start date.
ViewModels for both screens (state exposed as StateFlow), no logic in the composables.
All text in string resources, in English and French.
Keep the empty state friendly when there is no data yet.

Don't add the calendar, symptoms, reminders or lock yet.

# 04 — Add calendar screen

Add a calendar screen to Thaleia, reachable from the Home screen.

Month view built with Compose (no third-party calendar library), with previous and next month navigation, and Monday as the first day of the week.
Mark days that belong to a logged period, and mark the predicted next period days differently (lighter style), labelled as an estimate in a legend.
Highlight today.
Tapping a day opens the Log period screen with that date pre-filled.
The calendar state lives in a ViewModel, and the period-day computation is a plain Kotlin function with unit tests (month boundaries, a period spanning two months, no data).
Make the day cells accessible: don't rely on color alone, and add content descriptions.
Strings in English and French.

Don't add symptoms, reminders or lock yet.

# 05 — Merge overlapping periods when logging

Bug: logging a period from 11/12 to 16/12 fails with "Impossible d'enregistrer" when periods already exist on 11/12, 13/12 and 14/12 (one day each).

Fix it with these rules:

A new or edited period that overlaps or is adjacent (consecutive days) to existing periods is merged with them into a single period (earliest start, latest end), in one database transaction.
Logging a single day next to an existing period extends that period.
The error message must say what went wrong, instead of one generic message (for example, an invalid date range vs. a database failure). Log the exception type in debug only, never user data.
Put the merge logic in a plain Kotlin function with unit tests: overlap, adjacent days, fully contained range, several periods merged at once, same start date, no existing periods.
Check the prediction logic still gets one entry per real period.

Don't change other screens.

# 06 — Add edit, remove and undo for periods

Add the ability to correct mistakes when logging periods.

Remove a single day: from the calendar (or the list of periods if there is no calendar yet), tapping a logged day offers "Remove this day". A confirmation dialog appears first, naming the date. If the day is in the middle of a period, the period is split into two. If it is the first or last day, the period shrinks. If it is the only day, the period is deleted.
Delete a whole period, with a confirmation dialog too.
Edit a period's start and end dates, reusing the Log period screen. The merge rules from before still apply.
After a confirmed removal or deletion, show a Snackbar with "Undo" that restores the previous state.
All changes run in one database transaction. The removal and split logic is a plain Kotlin function with unit tests: first day, last day, middle day, single-day period, day not in any period.
Strings in English and French. Make the removal actions reachable without relying on long-press only (visible button or menu).

Don't add symptoms, reminders or lock yet.

# 07 — Add daily symptoms and notes

Add the daily log to Thaleia: optional symptoms and a note for any day.

Day log screen, opened by tapping a day in the calendar (add a "Add details" action next to the existing day actions). It shows the date and lets me:
pick symptoms from a fixed list (cramps, headache, fatigue, mood changes, bloating, back pain, nausea), as multi-select chips
choose a flow level (none, light, medium, heavy), optional
write a free-text note (max 500 characters)
Save, update and delete a day's log through the repository. Saving an empty log deletes it. A log can exist on any day, whether or not it is part of a period.
Calendar days with a log show a small indicator, not relying on color alone.
If a day is removed from a period, its flow level is cleared but symptoms and notes are kept. Ask me before deviating from this.
The symptom list is stored as stable keys (an enum), not translated text, so changing the language never breaks saved data. Add a Room migration if the schema changes, with a test.
Logic stays in the ViewModel and plain Kotlin, with unit tests for save, update, delete-when-empty and the enum mapping.
Strings in English and French.

Don't add reminders, lock or export yet.

# 08 — Add local reminders

Add local reminders to Thaleia. Everything runs on the device, with no network.

Settings screen (new destination), with two optional reminders, both off by default:
"Upcoming period": a notification N days before the predicted start date (N selectable: 1, 2, 3 days), only if a prediction exists
"Daily log": a notification at a chosen time each day
Use WorkManager for scheduling (no exact-alarm permission). Reschedule the upcoming-period reminder whenever the prediction changes, and make sure reminders survive a reboot.
Notification content is discreet by default: generic text such as "Thaleia: time to check in", with no mention of periods, symptoms or dates on the lock screen. Set lock screen visibility to private.
Create a notification channel (required from Android 8) and request the POST_NOTIFICATIONS runtime permission on Android 13+ only when the user turns on a reminder, with a clear explanation. If denied, show a message and leave the switch off.
Persist the settings locally (DataStore), no network code, no data logging.
Scheduling logic (when to fire, the prediction-change case, no prediction) in plain Kotlin with unit tests.
Strings in English and French.

Don't add lock or export yet.

# 09 — Add export, import and delete data

Add data export, import and deletion to Thaleia. Everything stays local.

Settings: "Export my data" creates a JSON file with all periods and day logs (include a format version number and the export date). Use the system file picker (Storage Access Framework, CreateDocument), so no storage permission is needed. Show a note that the exported file is not encrypted.
"Import data" reads such a file through the system file picker (OpenDocument). Validate the format version and content before touching anything. On a valid file, ask whether to replace existing data or merge (merge follows the existing period merge rules). Apply everything in one database transaction, and show a clear error for invalid files without changing any data.
"Delete all my data": double confirmation (a dialog, then typing the word DELETE or a second confirmation). It deletes the database content and the settings, and cancels all scheduled reminders.
Export and import logic (serialization, validation, version handling, merge) in plain Kotlin with unit tests: round trip, invalid file, unknown version, empty data, duplicate periods.
No network code, no logging of the exported content. Strings in English and French.

Don't add anything else.

# 10 — Add new feature milestones to SPEC.md

Add these features to SPEC.md as new milestones: calendar swipe between months, cycle phases (estimates), late-cycle day count, help page, in-app language toggle, custom reminders relative to the predicted start, and launcher shortcuts to log start or end.

Edit only SPEC.md.

# 11 — Add calendar swipe, cycle phases and late-cycle count

Improve the calendar and the home screen of Thaleia.

Calendar: swipe left/right to change month (HorizontalPager), in addition to the existing previous/next buttons. Keep the displayed month stable across rotation.
Cycle phases: show the current phase on the Home screen and color the calendar days by phase (menstrual, follicular, estimated mid-cycle, luteal), with a legend. Phases are rough estimates computed from the average cycle length and the average period duration. Label them as estimates, and don't give any fertility, contraception or medical advice. Don't rely on color alone (add labels or patterns).
Late cycle: when today is past the predicted start date and no new period is logged, show how many days late it is on the Home screen, with neutral wording and no alarming message. If there are no predictions, show nothing. Beyond 60 days past the last start, stop counting and show a neutral message instead.
The phase and late-day computation is plain Kotlin with unit tests: normal cycle, short and long cycles, first day, last day, late by 1 day, late by many days, no data, a new period logged during the late period.
Strings in English and French.

Don't touch reminders or settings yet.

# 12 — Add language setting and help page

Add a language setting and a help page to Thaleia.

Settings: a language choice (System default, English, French) that applies immediately without restarting manually. Use the per-app language APIs (AppCompatDelegate.setApplicationLocales or LocaleManager), add locales_config.xml, and make sure it works on the minSdk.
Help page reachable from Settings and from the Home screen: how to log a period, how predictions and phases work (and that they are estimates), how to correct a mistake, what data is stored (only on this phone, no account, no network), how to export and delete data, and a short disclaimer that the app is not a medical device or a contraception method.
All help text in string resources, in English and French. Keep it short, use headings, and make it accessible (content descriptions, readable text size).
Add a test or check that every English string has a French one.

Don't touch reminders yet.

# 13 — Replace fixed reminders with custom reminder creator

Replace the fixed reminders in Thaleia with a reminder creator.

Settings: a list of reminders. "Add reminder" lets the user define:
an offset in days relative to the predicted start of the next period (before or after, for example 7 days before)
a time of day
an optional label (shown in the notification only if the user enabled "show details on lock screen", otherwise generic text)
on/off Also allow a "daily at a time" reminder type. Edit and delete existing reminders.
Migrate the two existing fixed reminders (upcoming period, daily log) into this model without losing the user's settings.
When the prediction changes (new period logged, edited or removed), reschedule all relative reminders. If there is no prediction, don't fire and show a hint in the list.
Keep WorkManager, no exact-alarm permission, discreet lock screen content, a notification channel, and the POST_NOTIFICATIONS permission flow.
The scheduling computation is plain Kotlin with unit tests: offsets before and after, a prediction change, a time already passed today, no prediction, edited and deleted reminders, a migration test.
Strings in English and French, no logging of dates.

# 14 — Add launcher shortcuts to log period start and end

Add launcher shortcuts to Thaleia so the user can log a period from the home screen.

Long-pressing the app icon shows two app shortcuts: "Period started today" and "Period ended today" (Android app shortcuts, defined in shortcuts.xml and declared in the manifest).
Each shortcut runs without opening the full app: use a transparent trampoline activity (no UI) that performs the action through the repository, shows a short Toast confirming it, and finishes.
"Period started today" creates a period starting today, applying the existing merge rules (adjacent or overlapping periods are merged). If a period already covers today, say so and change nothing.
"Period ended today" sets today as the end of the most recent open period (a period with no end date). If none is open, show a clear message and change nothing. It must reject an end date before the start date.
Both actions run in one database transaction, and the logic is plain Kotlin with unit tests: no open period, an already ended period, a start today when one already exists, merge with an adjacent period.
Add icons and labels in English and French. Don't log any user data.

# 15 — Fix calendar layout, add legend sheet and per-day symbols

Rework the calendar layout and day cells in Thaleia.

Fixed layout: the calendar grid always reserves space for 6 week rows, whatever the month, so everything below the grid never moves when swiping between months.
Legend: remove the permanent legend from the layout. Add a small info icon next to the month title. Tapping it opens the full legend in a bottom sheet (phases, flow levels, symptom symbols, period and estimated days).
Day symbols: each day cell directly shows its logged data in small form, with no tap needed:
flow level as a drop icon whose fill intensity depends on the level (light, medium, heavy; none shows nothing)
one small icon per symptom type (headache, cramps, fatigue, mood, bloating, back pain, nausea). If there are more than 2 symptoms in a cell, show 2 icons and a "+N" indicator.
a note indicator Make it readable on a phone: choose sizes so the cell still has a clear day number, and don't rely on color alone (the flow level has distinct icon shapes or a number of drops, not only a color gradient). Add content descriptions that name the day's data.
Help and Settings become small icon buttons in the top corner of the Home screen and the calendar (no large buttons or menu entries).
A pure Kotlin mapping from a day's data to its display model, with unit tests (no data, flow only, many symptoms, note only, everything).
Strings in English and French.

Don't change the selection or gesture behavior yet.

# 16 — Add drag-to-log period range and inline day details

Improve interaction on the Thaleia calendar.

Range selection by dragging: long-press on a day, then drag to another day. The days between are highlighted live, with the start and end clearly marked. On release, show a confirmation ("Log period from X to Y?") with Save and Cancel. Saving applies the existing merge rules for overlapping and adjacent periods in one transaction. If the drag ends on the same day, treat it as a single-day period after confirmation. Dragging works within the visible month. If dragging across months is feasible with auto-paging at the edges, add it, otherwise tell me it was left out. Make sure the drag doesn't conflict with the swipe between months (a normal swipe still changes month, a drag after a long-press selects).
Keep the Log period screen as an accessible alternative to the drag.
Day details panel: tapping a day shows its details in a panel directly below the calendar, without opening another screen: the date, whether it belongs to a period or is estimated, its flow level, symptoms (with icons and names), and the full note. Include buttons to edit the day log and to remove the day from a period (with the existing confirmation). If there is no data, show a short empty state and an "Add details" button. The panel has a stable height or scrolls, so the calendar above doesn't jump.
The range computation and the selection state logic are plain Kotlin with unit tests: drag forward, drag backward (end before start), single day, a range overlapping existing periods.
Strings in English and French, and accessible alternatives for the gestures.

# 17 — Update SPEC.md for period-day model

Update SPEC.md: periods are now modeled as individual period days (consecutive days form a period). Tapping a day opens a bottom sheet with its details and a (+) button; adding a day to the cycle is tap day, tap (+), Save, with a default flow of medium.

Edit only SPEC.md.

# 18 — Add phase descriptions, fertile window estimate and daily supportive message

Add phase descriptions and a supportive message to Thaleia.

Day details panel: when the selected day has a phase (past or estimated), show a short description of what some people may feel in that phase (energy, mood, body). Use cautious wording ("some people notice...", "you might feel...") and no medical claims.
Fertility information: each phase description includes a short, neutral line on the likelihood of pregnancy. Estimate ovulation about 14 days before the predicted next period start, and show an "estimated fertile window" covering the 5 days before ovulation and the day of ovulation, as the days when pregnancy is most likely. Mark these days on the calendar and in the legend, not relying on color alone. Show this warning wherever the fertile window appears: "This is an estimate based on your past cycles. It can be wrong, especially if your cycles are irregular. It must not be used as a contraceptive method." If there are fewer than 3 logged cycles, or the cycles are very irregular (large variation in length), show no fertile window and say why.
A "Cycle phases" screen reachable from the legend bottom sheet and from the Help page. For each phase: a name, roughly when it happens in the cycle, what happens in the body in simple terms, what people commonly feel, the pregnancy likelihood in that phase, and a few gentle tips (rest, food, movement). State that every cycle and every person is different and that all phases shown in the app are estimates.
Home screen, in the card showing the current phase: add one short, warm message to support or lift the mood, not patronizing and not generic "take care of yourself" talk. Write at least 6 different messages per phase, phrased as concrete small suggestions or kind observations. The message is chosen deterministically from the date (it changes daily but stays the same all day). For a late cycle or no data, use a neutral message or none.
All texts in string resources, in English and French, in a clear, simple and kind tone. List the new strings in your final summary so I can review the wording.
Unit tests: the ovulation and fertile window computation (regular cycle, fewer than 3 cycles, irregular cycles, a late cycle), every phase has at least 6 messages and a description in both languages, and the message selection is stable for a given date.

# 19 — Add pause tracking mode

Add a "Pause tracking" mode to Thaleia for pregnancy or any other reason.

In Settings, "Pause tracking" with a neutral explanation ("Predictions, phases and period reminders are turned off while tracking is paused"). A separate wording option for pregnancy is welcome but keep it simple: no week-by-week tracker.
While paused: no predictions, no phases, no fertile window, no late-day count and no period-related reminders (custom reminders tied to the predicted start are suspended, not deleted). Daily log reminders stay if enabled. The Home screen shows a calm message and a "Resume tracking" button. Symptoms and notes can still be logged.
Resuming: the paused period is excluded from cycle-length averages (the pause must not count as a very long cycle), reminders are rescheduled, and the first new period starts fresh.
Persist the pause state locally and include it in export and import.
Logic in plain Kotlin with unit tests (a pause covering many weeks must not affect averages, resume behavior, export round trip).
Strings in English and French.

# 20 — Model periods as individual period days with migration

Change how Thaleia stores periods: a period is no longer a start/end pair, it is a set of individual "period days".

Data model: each day can be marked as a period day. Per day, store: date, isPeriodDay, flow level (medium by default when a day is marked as a period day), symptom keys, note. Merge the existing day log data into this per-day model so there is one source of truth per date.
Periods are derived: consecutive period days form one period. Write a plain Kotlin function that groups period days into periods (start, end, length). A gap of one or more non-period days starts a new period.
Room migration from the current schema: each existing period (start..end) becomes one period day per date in that range (an open period with no end becomes only its start day). Keep existing flow levels, symptoms and notes.
Bump the schema version, export schemas, and write migration tests with realistic fake data: single day, multi-day, open period, day logs outside any period, overlapping entries.
Update the prediction, phase, fertile window and late-cycle logic to use derived periods. Behavior must stay identical for existing data, with tests comparing before and after on the same fake data.
Repository API: markPeriodDay, unmarkPeriodDay, saveDayDetails, deleteDayDetails, each returning the previous state for undo. All changes run in one transaction. Merging and splitting periods is now automatic.
Export and import: bump the format version, write the new format, and still import the previous version (convert it with the same logic). Tests: round trip, old-format import, invalid file.
Change the UI only as much as needed to keep the app compiling and working.

# 21 — Add day bottom sheet and simplified add-day flow

Rework how days are added and viewed in Thaleia's calendar.

Tapping a day opens a bottom sheet covering about half the screen (the calendar stays visible above). It shows: the date, whether it is a period day, its phase with the short description if available, the flow level, symptoms (icons and names), the note, and an "estimate" label for estimated days. If nothing is registered, show a short empty state.
The sheet has a (+) button (accessible label "Add or edit details") that opens the day edit page.
Day edit page, for any date:
a switch "Period day", on by default when the day isn't one yet
flow level first, as a visible selector (light, medium, heavy), with medium preselected for a newly marked day
symptoms (multi-select chips), then the note
Save and Cancel The default path is: tap the day, tap (+), tap Save, with no other choice needed. Saving with only the defaults marks the day as a period day with medium flow.
Removing: turning the switch off and saving removes the period-day mark but keeps symptoms and note. A separate "Delete all details for this day" action clears everything. Both ask for confirmation and then show an Undo Snackbar.
Remove all "start period" and "end period" wording and screens. The Home "Log period" button now opens the day edit page for today.
Strings in English and French, accessible controls, and the sheet must not make the calendar jump.
Update unit tests for changed logic: default values, saving defaults only, mark and unmark, delete all details.

# 22 — Adapt drag selection, shortcuts and reminders to period days

Adapt the other Thaleia features to the period-day model.

Drag selection on the calendar: on release and confirmation, mark every day in the range as a period day with the default flow, keeping the flow, symptoms and notes of days that already have details. Days already marked stay marked.
Launcher shortcuts: replace "Period started today" and "Period ended today" with "Log today as a period day" and "Remove today from period days". Keep the trampoline activity with a Toast and no UI. Labels in English and French.
Check that reminders and the late-cycle count use the derived periods and the predicted start, and still work after the migration.
Remove dead code, strings and tests of the old start/end flow.
Update unit tests for the drag range, shortcuts and reminder scheduling.

# 23 — Drop the old cycle tables [TODO]

Thaleia now stores everything as per-day entries, so the old tables are no longer needed.

Remove the old Cycle and DayLog entities, DAOs and any repository code or mappers that still use them.
Add a Room migration that drops their tables. Their data already lives in the per-day entries. Bump the schema version and export the schema.
Add a migration test with realistic fake data: it must check that the per-day data survives and the old tables are gone.
Make sure the app builds and all tests pass. Don't change the UI.

# 24 — Fix drag selection across months [CURRENT]

Bug: on the calendar, when I long-press a day and drag, the selection stops at the first or last day of the visible month (for example dragging from 03/11 to 01/11, or from 28/11 to 30/11), and dragging to the edge of the calendar does not change the month. Swiping between months already works, don't change it.

Fix it so a drag selection can continue into the previous or next month:

The day where the long press started stays the fixed anchor, even when the visible month changes.
When the finger is held near the left or right edge of the calendar, or over an empty cell outside the current month (before the 1st or after the last day), the calendar moves one month toward that side after a short delay (about 600 ms), then again at a steady interval (about 800 ms) while the finger stays there. Moving the finger back inside the grid stops the auto-paging.
The days between the anchor and the day under the finger are highlighted live, even when they span several months (backward and forward, across a year boundary too).
Releasing the finger shows the same confirmation as now ("Log period from X to Y?") with the real start and end dates, then saves as now (every day in the range marked as a period day, existing details kept).
A normal swipe still changes the month, a long press released without moving still opens the remove dialog, and the buttons, the title, the 6-row layout and rotation stability keep working. If the screen rotates during a drag, cancel the drag cleanly.
Keep the day edit page as the accessible alternative.

Plain Kotlin with unit tests: the edge detection (position to previous, next or none), the auto-paging timing (first delay, repeat interval, stops when the finger leaves the edge), and the range between the anchor and the current day across months (forward, backward, across a year boundary, same day, 3 months apart).

Strings don't change. Don't change the database. Make sure the app builds and the tests pass.

# 25 — Fix squeezed action buttons in the day details

Bug: in the day details, the "Delete period" button is squeezed to the right and its text wraps into one-letter lines.

Fix the layout of the action buttons so each shows its full label: stack them vertically or use a wrapping row (FlowRow), with no weight or fixed width that shrinks them.

Check it with long French labels and with the largest system font size.

Add a Compose preview for each case.

Change only the layout of this action area.

# 26 — Remove short estimate caption

Find every place where the short line "estimate only - not contraception" is shown (any screen, panel, bottom sheet or legend) and remove it.

Delete its now-unused string resources in English and French, and update the string tests if they reference it.

Keep the longer fertile window warning and the disclaimer in the Help page: they are different texts and must stay as they are.

Make sure the app builds and the tests pass. Don't change anything else.

# 27 — Show day details under the calendar instead of a bottom sheet

Replace the day bottom sheet with a details zone shown directly under the calendar on the same screen, so I can tap day after day without opening anything.

Layout: the calendar stays fixed in the upper half of the screen. The zone below takes the rest of the screen. Tapping a day fills it with that day's details. If many details are registered, only this zone scrolls (to the bottom). The calendar never moves or scrolls with it.
Content: the date, the phase with its short description if available, the flow level, the symptoms (icon and name), the note, and an "estimate" label for predicted days.
Show only what exists: no "not a period day" text, and no empty-state text when nothing is registered for the day (just the date and the phase).
Remove the "phases are rough estimates" line from the day details. Show it once in the default zone, the one displayed under the calendar when no day is selected.
Remove the ModalBottomSheet and its now-unused code and strings. Keep the (+) button working as it does now for the moment, in the new zone.
State lives in the calendar ViewModel. Strings in English and French. Update the unit tests for the selection state.

Don't change the database. Make sure the app builds and the tests pass.

# 28 — Add quick period-day toggle and centered edit button

In the day details zone under the calendar:

At the bottom of the zone, add a toggle "Period day" that shows whether the selected day is a period day and lets me change it immediately (markPeriodDay or unmarkPeriodDay), with no need to open the edit page. Keep the flow, symptoms and note of the day when unmarking.
Show the Undo Snackbar after a toggle, like in the edit page.
Place the (+) button at the bottom center of the zone, fixed (it must stay visible even when the content scrolls). It still opens the day edit page.
The toggle and the (+) button are accessible (content descriptions) and both are hidden or disabled while tracking is paused only if that already applies to marking days.
Strings in English and French. Update the unit tests for the toggle (mark, unmark, undo).

Don't change the database. Make sure the app builds and the tests pass.

# 29 — Add fertile window icon on estimated days

Show a small icon on every calendar day that belongs to the estimated fertile window.

It is set automatically from the prediction: no manual action, and it disappears when no fertile window can be computed (fewer than 3 cycles, irregular cycles, paused tracking).

Keep the cell readable next to the existing flow, symptom and note symbols (the fertile icon takes the same small slot style, with a content description).

Add the icon to the legend sheet with its label.

Add or update unit tests for the display model.

Don't change the database or the fertile window computation. Make sure the app builds and the tests pass.

# 30 — Clean up Home layout and show the last cycle

On the Home screen:

Remove the "Log period" button.
In the "Next period estimate" cell, add one line about the last cycle: its start and end dates (for example "Last cycle: 3 Dec - 8 Dec"). If the last cycle is still open or unknown, show only what exists, or nothing.
Move the "Cycle day" line below all the other cells (phase, fertile window, next period estimate).
Replace the "Calendar" button with a calendar icon placed next to the "Cycle day" count (content description "Open calendar"). It opens the calendar.
Remove the strings and code that became unused.
Strings in English and French. Update the Home state tests.

Don't change the database or the prediction logic. Make sure the app builds and the tests pass.

# 31 — Link Home cells to the calendar with highlight

Make each Home cell (estimated phase, fertile window, next period estimate) clickable.

Tapping a cell opens the calendar on the month of the related days and highlights those days (the phase's days, the fertile window days, the estimated period days). The highlight stays until I select another day or leave the calendar.

Plain Kotlin: a function that returns the date range to highlight for each cell, with unit tests (normal case, range spanning two months, no prediction, paused tracking).
Pass the range through navigation (arguments or a shared ViewModel). The highlight state lives in the calendar ViewModel and is cleared by the next selection. Highlighted days must not rely on color alone (an outline or marker).
Cells without data (no prediction, no fertile window) are not clickable.
Accessible: cells have a click label ("Show on calendar"). Strings in English and French.

Don't change the database. Make sure the app builds and the tests pass.

# 32 — Add cycle progression row on Home

On the Home screen, right after the "Cycle day" count, add a row that draws the chronological progression from the last cycle start to the next estimated start.

Visual: one small square per day (or a compact segmented bar if it fits better on a phone), colored with the same phase palette as the calendar (menstrual, follicular, estimated mid-cycle, luteal), so the phases in between are visible. Mark the current day clearly (an arrow or a line above or below, not only a color). Show the contracted start dates at both ends (for example "3 Dec" and "31 Dec", marked as an estimate for the next one).
Plain Kotlin model: the list of days with their phase, the index of today, and the two labels. Unit tests: normal cycle, a late cycle (today beyond the estimate), no prediction (the row is hidden), paused tracking (hidden).
Tapping the row opens the calendar on the current day.
Accessible: one content description summarizing the progression (cycle day X of about Y, current phase). Strings in English and French.

Don't change the database or the prediction logic. Make sure the app builds and the tests pass.

# 33 — Add phase info button with factual description

Bug: the "cycle phases" button on Home shows the personalized daily message. It should show a factual description of the phases instead.

Next to the phase name in the Home phase cell, add a small (i) icon button (content description "About this phase"). The cell keeps the daily message as it is.
The (i) button opens a short dialog or sheet with a factual, simple description of the current phase: roughly when it happens in the cycle and what happens in the body, in plain words, with a link to the full "Cycle phases" screen. Reuse the existing phase description strings, shortened if needed: no personalized message, no tips, no medical claims.
Remove the old "cycle phases" button from the Home cell.
Strings in English and French. The parity test must pass.

Don't change the database. Make sure the app builds and the tests pass.

# 34 — Clear the flow level when a day is removed from the period

Bug: when I remove a logged day with the "Period day" toggle in the day details, only the "day on cycle" mark is removed, the flow level stays. It should be cleared too.

New rule, everywhere a day stops being a period day (the toggle in the day details, the switch on the day edit page, and any other unmark path):

The period-day mark and the flow level are both cleared.
Symptoms and the note are kept.
If nothing is left on that day (no symptoms, no note), the entry is deleted.
Marking the day again starts from the default flow (medium).
Undo restores the previous state exactly, including the flow level.

Put the rule in one place in the repository (unmarkPeriodDay) so every caller gets it. The edit page and the toggle must use it, with no duplicated logic in the ViewModels.

Unit tests: unmark a day with flow only, with flow and symptoms, with flow and a note, with nothing else; mark again gives medium; undo restores the flow; the "Delete all details" action is unchanged. Update the existing tests that expected the flow to be kept.

Strings don't change. Don't change the database schema. Make sure the app builds and the tests pass.

# 35 — Remove a day or a whole period with a long press

Bug: on a logged day, a single tap and a long press do exactly the same thing, and there is no way to remove a whole period. Releasing a long press on a logged day should ask what to remove.

Behavior on the calendar:

Single tap on any day: selects it and fills the details zone, as now.
Long press on a logged day, released without moving: opens a dialog naming the date, with three choices: "Remove this day", "Remove the whole period" (the consecutive run of period days containing that day, with its first and last dates shown), and "Cancel". The choice is the confirmation, so there is no second dialog. If the period has only one day, show only "Remove this day" and "Cancel".
Long press then drag, on any day: still starts the range selection, unchanged. A long press on a day that is not logged keeps its current behavior.

Also add a visible "Remove..." button in the day details zone, shown only when the selected day is a period day, which opens the same dialog. The long press must not be the only way (accessibility). Add an accessibility custom action "Remove day or period" on logged day cells.

Both removals apply the rule from the previous milestone: the period-day mark and the flow are cleared, symptoms and notes are kept, and entries that become empty are deleted. "Remove this day" uses unmarkPeriodDay (the period is split, shrunk or deleted automatically). Add a repository function unmarkPeriod(date) for the whole period that runs in one database transaction and returns the previous state of every changed day. After either removal show an Undo Snackbar that restores all changed days in one transaction.

Plain Kotlin: a function that returns the period (start, end) containing a given date from the set of period days, or null. Unit tests: first day, middle day, last day, single-day period, a day that is not in any period, two periods separated by a one-day gap, month boundary. Repository tests: removing a whole period of several days, a period with details on some days, undo restores everything, the other periods are untouched.

Strings in English and French (dialog title and options, the dates text, button label, Snackbar texts, accessibility action).

Don't change the database schema. Make sure the app builds and the tests pass.