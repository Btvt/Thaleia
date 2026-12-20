# Disable backups and confirm no internet permission

In AndroidManifest.xml set android:allowBackup="false"
and make sure the backup and data extraction rules exclude all app data.
Confirm there is no INTERNET permission.
Don't change anything else.

---

# Add cycle prediction logic with unit tests

Create the cycle prediction logic as plain Kotlin
(no Android or Room dependencies), in its own package, with unit tests.

Requirements:
- A data class for a cycle: start date and optional end date (use java.time.LocalDate).
- A function that computes the average cycle length (days between consecutive
  start dates) from the last 6 cycles, ignoring outliers outside 15-60 days.
- A function that estimates the next period start date from the last start date
  and the average length. Return null if there are fewer than 2 cycles.
- A function that computes the average period duration.
- Edge cases: unsorted input, duplicate dates, a single cycle, no data.
- Unit tests for each function and each edge case, with fake data.

Don't touch the UI or the database yet.

---

# Add Room database and repository

Add the Room database for Thaleia.

- Add the Room dependencies through the version catalog (gradle/libs.versions.toml).
  Tell me which versions you chose and why.
- Entities: Cycle (id, start date, optional end date) and DayLog (date, optional
  symptoms, optional note). Store dates in a way Room supports (for example
  epoch days or ISO strings, with type converters).
- DAOs for insert, update, delete, and reading cycles ordered by start date,
  plus reading and saving a day's log.
- A repository that exposes this and uses the prediction logic already written.
- Database setup with exportSchema enabled, no network code, no data logging.
- Instrumented or in-memory tests for the DAOs using fake data.

Don't touch the UI.

---

# Add home and log period screens

Build the first screens for Thaleia in Jetpack Compose.

1. Navigation (Navigation Compose) with two destinations: Home and Log period.
2. Home screen: shows the next-period estimate from the repository, clearly
   labelled as an estimate, the current cycle day if known, and a button
   "Log period".
3. Log period screen: pick a start date and an optional end date with a date picker,
   then save through the repository. Validate that the end date isn't before the
   start date.
4. ViewModels for both screens (state exposed as StateFlow), no logic in the composables.
5. All text in string resources, in English and French.
6. Keep the empty state friendly when there is no data yet.

Don't add the calendar, symptoms, reminders or lock yet.

---

# Add calendar screen

Add a calendar screen to Thaleia, reachable from the Home screen.

1. Month view built with Compose (no third-party calendar library), with
   previous and next month navigation, and Monday as the first day of the week.
2. Mark days that belong to a logged period, and mark the predicted next
   period days differently (lighter style), labelled as an estimate in a legend.
3. Highlight today.
4. Tapping a day opens the Log period screen with that date pre-filled.
5. The calendar state lives in a ViewModel, and the period-day computation is a
   plain Kotlin function with unit tests (month boundaries, a period spanning two
   months, no data).
6. Make the day cells accessible: don't rely on color alone, and add content
   descriptions.
7. Strings in English and French.

Don't add symptoms, reminders or lock yet.

---

# Merge overlapping periods when logging

Bug: logging a period from 11/12 to 16/12 fails with "Impossible d'enregistrer" when
periods already exist on 11/12, 13/12 and 14/12 (one day each).

Fix it with these rules:
- A new or edited period that overlaps or is adjacent (consecutive days) to
  existing periods is merged with them into a single period (earliest start, latest
  end), in one database transaction.
- Logging a single day next to an existing period extends that period.
- The error message must say what went wrong, instead of one generic message
  (for example, an invalid date range vs. a database failure). Log the exception type
  in debug only, never user data.
- Put the merge logic in a plain Kotlin function with unit tests: overlap, adjacent
  days, fully contained range, several periods merged at once, same start date,
  no existing periods.
- Check the prediction logic still gets one entry per real period.

Don't change other screens.

---

# Add edit, remove and undo for periods

Add the ability to correct mistakes when logging periods.

1. Remove a single day: from the calendar (or the list of periods if there is
   no calendar yet), tapping a logged day offers "Remove this day". A confirmation
   dialog appears first, naming the date. If the day is in the middle of a period,
   the period is split into two. If it is the first or last day, the period
   shrinks. If it is the only day, the period is deleted.
2. Delete a whole period, with a confirmation dialog too.
3. Edit a period's start and end dates, reusing the Log period screen. The merge
   rules from before still apply.
4. After a confirmed removal or deletion, show a Snackbar with "Undo" that
   restores the previous state.
5. All changes run in one database transaction. The removal and split logic
   is a plain Kotlin function with unit tests: first day, last day, middle day,
   single-day period, day not in any period.
6. Strings in English and French. Make the removal actions reachable
   without relying on long-press only (visible button or menu).

Don't add symptoms, reminders or lock yet.

---

# Add daily symptoms and notes

Add the daily log to Thaleia: optional symptoms and a note for any day.

1. Day log screen, opened by tapping a day in the calendar (add a "Add details" action
   next to the existing day actions). It shows the date and lets me:
    - pick symptoms from a fixed list (cramps, headache, fatigue, mood changes,
      bloating, back pain, nausea), as multi-select chips
    - choose a flow level (none, light, medium, heavy), optional
    - write a free-text note (max 500 characters)
2. Save, update and delete a day's log through the repository. Saving an empty log
   deletes it. A log can exist on any day, whether or not it is part of a period.
3. Calendar days with a log show a small indicator, not relying on color alone.
4. If a day is removed from a period, its flow level is cleared but symptoms and
   notes are kept. Ask me before deviating from this.
5. The symptom list is stored as stable keys (an enum), not translated text, so
   changing the language never breaks saved data. Add a Room migration if the
   schema changes, with a test.
6. Logic stays in the ViewModel and plain Kotlin, with unit tests for save,
   update, delete-when-empty and the enum mapping.
7. Strings in English and French.

Don't add reminders, lock or export yet.

---

# Add local reminders

Add local reminders to Thaleia. Everything runs on the device, with no network.

1. Settings screen (new destination), with two optional reminders, both off by default:
    - "Upcoming period": a notification N days before the predicted start date
      (N selectable: 1, 2, 3 days), only if a prediction exists
    - "Daily log": a notification at a chosen time each day
2. Use WorkManager for scheduling (no exact-alarm permission). Reschedule the
   upcoming-period reminder whenever the prediction changes, and make sure
   reminders survive a reboot.
3. Notification content is discreet by default: generic text such as "Thaleia: time
   to check in", with no mention of periods, symptoms or dates on the lock screen.
   Set lock screen visibility to private.
4. Create a notification channel (required from Android 8) and request the
   POST_NOTIFICATIONS runtime permission on Android 13+ only when the user
   turns on a reminder, with a clear explanation. If denied, show a message
   and leave the switch off.
5. Persist the settings locally (DataStore), no network code, no data logging.
6. Scheduling logic (when to fire, the prediction-change case, no prediction)
   in plain Kotlin with unit tests.
7. Strings in English and French.

Don't add lock or export yet.

---

# Add export, import and delete data

Add data export, import and deletion to Thaleia. Everything stays local.

1. Settings: "Export my data" creates a JSON file with all periods and day logs
   (include a format version number and the export date). Use the system file picker
   (Storage Access Framework, CreateDocument), so no storage permission is needed.
   Show a note that the exported file is not encrypted.
2. "Import data" reads such a file through the system file picker (OpenDocument).
   Validate the format version and content before touching anything. On a valid
   file, ask whether to replace existing data or merge (merge follows the existing
   period merge rules). Apply everything in one database transaction, and show a
   clear error for invalid files without changing any data.
3. "Delete all my data": double confirmation (a dialog, then typing the word
   DELETE or a second confirmation). It deletes the database content and the
   settings, and cancels all scheduled reminders.
4. Export and import logic (serialization, validation, version handling, merge) in
   plain Kotlin with unit tests: round trip, invalid file, unknown version, empty
   data, duplicate periods.
5. No network code, no logging of the exported content. Strings in English and French.

Don't add anything else.

---

# Add new feature milestones to SPEC.md

Add these features to SPEC.md as new milestones: calendar swipe between months, cycle phases (estimates), late-cycle day count, help page, in-app language toggle, custom reminders relative to the predicted start, and launcher shortcuts to log start or end. Edit only SPEC.md.

---

# Add calendar swipe, cycle phases and late-cycle count

Improve the calendar and the home screen of Thaleia.

1. Calendar: swipe left/right to change month (HorizontalPager), in addition to
   the existing previous/next buttons. Keep the displayed month stable across
   rotation.
2. Cycle phases: show the current phase on the Home screen and color the calendar
   days by phase (menstrual, follicular, estimated mid-cycle, luteal), with a
   legend. Phases are rough estimates computed from the average cycle length and
   the average period duration. Label them as estimates, and don't give any
   fertility, contraception or medical advice. Don't rely on color alone
   (add labels or patterns).
3. Late cycle: when today is past the predicted start date and no new period is
   logged, show how many days late it is on the Home screen, with neutral
   wording and no alarming message. If there are no predictions, show nothing.
   Beyond 60 days past the last start, stop counting and show a neutral message
   instead.
4. The phase and late-day computation is plain Kotlin with unit tests: normal cycle,
   short and long cycles, first day, last day, late by 1 day, late by many days,
   no data, a new period logged during the late period.
5. Strings in English and French.

Don't touch reminders or settings yet.

---

# Add language setting and help page

Add a language setting and a help page to Thaleia.

1. Settings: a language choice (System default, English, French) that applies
   immediately without restarting manually. Use the per-app language APIs
   (AppCompatDelegate.setApplicationLocales or LocaleManager), add
   locales_config.xml, and make sure it works on the minSdk.
2. Help page reachable from Settings and from the Home screen: how to log a
   period, how predictions and phases work (and that they are estimates), how to
   correct a mistake, what data is stored (only on this phone, no account, no
   network), how to export and delete data, and a short disclaimer that the app
   is not a medical device or a contraception method.
3. All help text in string resources, in English and French. Keep it short, use
   headings, and make it accessible (content descriptions, readable text size).
4. Add a test or check that every English string has a French one.

Don't touch reminders yet.

---

# Replace fixed reminders with custom reminder creator

Replace the fixed reminders in Thaleia with a reminder creator.

1. Settings: a list of reminders. "Add reminder" lets the user define:
    - an offset in days relative to the predicted start of the next period
      (before or after, for example 7 days before)
    - a time of day
    - an optional label (shown in the notification only if the user enabled
      "show details on lock screen", otherwise generic text)
    - on/off
      Also allow a "daily at a time" reminder type. Edit and delete existing reminders.
2. Migrate the two existing fixed reminders (upcoming period, daily log) into
   this model without losing the user's settings.
3. When the prediction changes (new period logged, edited or removed), reschedule
   all relative reminders. If there is no prediction, don't fire and show a hint
   in the list.
4. Keep WorkManager, no exact-alarm permission, discreet lock screen content, a
   notification channel, and the POST_NOTIFICATIONS permission flow.
5. The scheduling computation is plain Kotlin with unit tests: offsets before and
   after, a prediction change, a time already passed today, no prediction, edited
   and deleted reminders, a migration test.
6. Strings in English and French, no logging of dates.

---

# Add launcher shortcuts to log period start and end

Add launcher shortcuts to Thaleia so the user can log a period from the home screen.

1. Long-pressing the app icon shows two app shortcuts: "Period started today" and
   "Period ended today" (Android app shortcuts, defined in shortcuts.xml and
   declared in the manifest).
2. Each shortcut runs without opening the full app: use a transparent
   trampoline activity (no UI) that performs the action through the repository,
   shows a short Toast confirming it, and finishes.
3. "Period started today" creates a period starting today, applying the existing
   merge rules (adjacent or overlapping periods are merged). If a period
   already covers today, say so and change nothing.
4. "Period ended today" sets today as the end of the most recent open period
   (a period with no end date). If none is open, show a clear message and
   change nothing. It must reject an end date before the start date.
5. Both actions run in one database transaction, and the logic is plain Kotlin
   with unit tests: no open period, an already ended period, a start today when
   one already exists, merge with an adjacent period.
6. Add icons and labels in English and French. Don't log any user data.

---

# Fix calendar layout, add legend sheet and per-day symbols

Rework the calendar layout and day cells in Thaleia.

1. Fixed layout: the calendar grid always reserves space for 6 week rows, whatever
   the month, so everything below the grid never moves when swiping between months.
2. Legend: remove the permanent legend from the layout. Add a small info icon
   next to the month title. Tapping it opens the full legend in a bottom sheet
   (phases, flow levels, symptom symbols, period and estimated days).
3. Day symbols: each day cell directly shows its logged data in small form, with no tap needed:
    - flow level as a drop icon whose fill intensity depends on the level
      (light, medium, heavy; none shows nothing)
    - one small icon per symptom type (headache, cramps, fatigue, mood, bloating,
      back pain, nausea). If there are more than 2 symptoms in a cell, show 2
      icons and a "+N" indicator.
    - a note indicator
      Make it readable on a phone: choose sizes so the cell still has a clear
      day number, and don't rely on color alone (the flow level has distinct icon shapes
      or a number of drops, not only a color gradient). Add content descriptions
      that name the day's data.
4. Help and Settings become small icon buttons in the top corner of the Home
   screen and the calendar (no large buttons or menu entries).
5. A pure Kotlin mapping from a day's data to its display model, with unit tests
   (no data, flow only, many symptoms, note only, everything).
6. Strings in English and French.

Don't change the selection or gesture behavior yet.

---

# Add drag-to-log period range and inline day details

Improve interaction on the Thaleia calendar.

1. Range selection by dragging: long-press on a day, then drag to another
   day. The days between are highlighted live, with the start and end clearly
   marked. On release, show a confirmation ("Log period from X to Y?") with Save
   and Cancel. Saving applies the existing merge rules for overlapping and adjacent
   periods in one transaction. If the drag ends on the same day, treat it as a
   single-day period after confirmation. Dragging works within the visible
   month. If dragging across months is feasible with auto-paging at the edges, add
   it, otherwise tell me it was left out. Make sure the drag doesn't conflict with
   the swipe between months (a normal swipe still changes month, a drag after a
   long-press selects).
2. Keep the Log period screen as an accessible alternative to the drag.
3. Day details panel: tapping a day shows its details in a panel directly below the
   calendar, without opening another screen: the date, whether it belongs to a
   period or is estimated, its flow level, symptoms (with icons and names), and the
   full note. Include buttons to edit the day log and to remove the day from a
   period (with the existing confirmation). If there is no data, show a short
   empty state and an "Add details" button. The panel has a stable
   height or scrolls, so the calendar above doesn't jump.
4. The range computation and the selection state logic are plain Kotlin with unit
   tests: drag forward, drag backward (end before start), single day, a range
   overlapping existing periods.
5. Strings in English and French, and accessible alternatives for the gestures.

---

#



---

#

