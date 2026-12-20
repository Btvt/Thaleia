# AGENTS.md: Thaleia

Thaleia is a fully offline Android app to track menstrual cycles.
Read SPEC.md before starting any task. SPEC.md describes what to build; this
file describes how to work.

## Stack
- Kotlin, Jetpack Compose, Room (local SQLite), Gradle (Kotlin DSL)
- Android only. No backend, no server code.

## Privacy rules (never break these)
- Never add the INTERNET permission or any network library.
- No analytics, ads, crash reporting, or third-party SDKs that send data.
- Keep `android:allowBackup="false"` so health data is not backed up to the cloud.
- Never log health data (dates, symptoms, notes), not even in debug builds.
- Use fake data in tests and examples, never real personal data.

## Product rules
- Predictions are estimates. Never present them as contraception or medical
  advice; keep a short disclaimer where predictions are shown.
- All text goes in string resources, so it can be translated (French and English).

## Workflow
- Work on one small task at a time. Do not change unrelated files.
- Before writing code for a new feature, say in 3-5 lines what you plan to do.
- Put business logic (cycle averages, predictions) in plain Kotlin functions,
  separate from the UI, and write unit tests for them.
- After changes, run the build and the tests before saying a task is done:
  `.\gradlew.bat assembleDebug` and `.\gradlew.bat test`
- If the build or a test fails, fix it or report the error. Never say it works
  without having run it.
- Do not add dependencies without asking first and explaining why.
- Prefer simple, readable code over clever code. Comment the "why", not the "what".

## Git
- Work on the `dev` branch or a feature branch from it. Never commit to `main`.
- Do not commit, push, or delete files unless asked.
- Never commit secrets (API keys, keystores, `local.properties`).
- Keep the Android `.gitignore` up to date (`build/`, `.gradle/`, `local.properties`, `.idea/`).

## When unsure
- Ask a short question rather than guessing, especially about data model
  changes, permissions, or anything touching user data.

## Project map (package com.paper.thaleia)

- domain/: pure Kotlin, no Android, no Room. All logic lives here and is unit tested.
  - predictions: CyclePredictions.kt, CyclePhases.kt, LateCycle.kt, CyclePause.kt
  - periods: Period.kt (period-day grouping), CycleMerge.kt, DayRemoval.kt, PeriodShortcuts.kt
  - calendar: CalendarPeriodDays.kt, CalendarRangeSelection.kt, CalendarDayDisplay.kt
  - day logs: DayLog.kt, DayLogLogic.kt
  - reminders: Reminders.kt, LegacyReminders.kt
  - export and import: DataExport.kt, DataImport.kt
- data/: repositories and storage
  - CycleRepository.kt is the single entry point for the UI
  - PauseRepository.kt, SettingsStore.kt (DataStore), LanguagePreference.kt
  - reminders: ReminderRescheduler.kt, ReminderWorkScheduler.kt, ReminderWorker.kt, ReminderNotifier.kt
  - data/local/: Room (ThaleiaDatabase.kt, DAOs, entities, Converters.kt, Mappers.kt)
    - DayEntry is the current model (one row per day)
    - CycleEntity and DayLogEntity are legacy, removed in step 22.4
    - schemas are exported to app/schemas/ and must be committed
- ui/: Compose screens, one folder per screen with a ViewModel
  - calendar/, home/, settings/, help/, daylog/, logperiod/ (logperiod is legacy, removed in 21.5)
  - ThaleiaApp.kt holds the navigation graph
  - strings: app/src/main/res/values/strings.xml and values-fr/strings.xml (always update both)
- Entry points: MainActivity.kt, PeriodShortcutActivity.kt (launcher shortcuts, no UI)
- Tests: app/src/test (unit) and app/src/androidTest (Room, migrations)
- Rules for new code: logic in domain/, no logic in composables, every Room schema change needs a version bump, a Migration and a migration test.