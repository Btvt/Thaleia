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

