# AGENTS.md: Thaleia

Thaleia is a local-first Android app to track menstrual cycles. It is offline
by default; the only network use is the opt-in GitHub update check.
Read SPEC.md before starting any task. SPEC.md describes what to build; this
file describes how to work.

## Stack
- Kotlin, Jetpack Compose, Room (local SQLite), Gradle (Kotlin DSL)
- Android only. No backend, no server code.

## Privacy rules (never break these)
- The only allowed network use is the GitHub release check in
  GitHubUpdateChecker.kt. It must stay off until the user allows it (first-run
  prompt) and must respect the Settings > Updates toggle. Any other network
  call or permission needs an explicit user request.
- Do not add any other network library or endpoint.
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
- 
## Keeping the project map current
After any task that adds, moves, renames or removes a file or folder, update the
"Project map" section of this file in the same commit. Keep it short: folders and
key files with a one-line purpose, not every file. Don't list or search the whole
tree to find files: use the map.

## Project map (package com.paper.thaleia)

- domain/: pure Kotlin, no Android, no Room. All logic lives here, unit tested.
  - predictions and phases: CyclePredictions.kt, CyclePhases.kt, LateCycle.kt
  - periods: Period.kt (period-day grouping), CycleMerge.kt, DayRemoval.kt
  - day edit and logs: DayEditLogic.kt, DayLog.kt, DayLogLogic.kt
  - calendar: CalendarPeriodDays.kt, CalendarRangeSelection.kt, CalendarDayDisplay.kt, CalendarDragPaging.kt (drag edge and cell mapping)
  - home highlights and progression: HomeHighlights.kt, CycleProgression.kt
  - shortcuts: PeriodShortcutLogic.kt; reminders: Reminders.kt, LegacyReminders.kt
  - export and import: DataExport.kt, DataImport.kt
- data/: CycleRepository.kt is the single entry point for the UI
  - SettingsStore.kt (SharedPreferences: reminders, skin, category order and hidden categories, update-check consent and last check day), LanguagePreference.kt, AppSkin.kt (six skin identities, legacy key mapping, removed Contemporary migration), GitHubUpdateChecker.kt (only network call), NotificationPermission.kt
  - reminders: ReminderRescheduler.kt, ReminderWorkScheduler.kt, ReminderWorker.kt, ReminderNotifier.kt
  - data/local/: Room (ThaleiaDatabase.kt, DayEntry.kt, DayEntryDao.kt, Converters.kt)
    - one row per day in day_entries; schema version 4 drops legacy cycles and day_logs
    - schemas exported to app/schemas/ and committed
- ui/: Compose screens, one folder per screen with its ViewModel
  - calendar/ (CalendarScreen.kt, CalendarViewModel.kt, CalendarUiState.kt), dayedit/, home/ (HomeRoute, HomeScreen dispatcher and backup/restore dialogs), settings/ (SettingsScreen, SettingsViewModel: language, appearance entry, backup, delete), help/, notifications/ (NotificationsScreen.kt, NotificationsViewModel.kt: reminder settings and notification permission status), stats/ (StatisticsScreen.kt, StatisticsViewModel.kt: charts, numbers, PDF export)
  - appearance/ (SkinPickerScreen.kt: skin list, active badge, isolated sample preview and instant selection)
  - core/: shared skin contracts and components: SkinDestination.kt (semantic destinations and route mapper), HomeActions.kt, SkinComponents.kt (page scaffold, cards, chips, buttons, badges), SkinNavigationShell.kt (six navigation shells), SkinBackdrop.kt, SkinTodayComponents.kt, SkinHomeParts.kt, HomeDetails.kt, SkinCalendarParts.kt
  - skins/: skin-specific home presentation: editorial/EditorialHome.kt, botanical/BotanicalHome.kt, minimalist/MinimalistHome.kt, rosewater/RosewaterHome.kt, aether/AetherHome.kt, solstice/SolsticeHome.kt
  - shared: ThaleiaApp.kt (navigation and shell wiring), UpdatePrompt.kt (update consent and update dialog), SectionHeader.kt (skin section title), CyclePhaseUi.kt, CyclePhaseMessages.kt, CyclePhasesScreen.kt, DayEntryUi.kt, DateFormatting.kt, theme/ (Skin.kt: six palettes, gradients, typography, shapes and icon sets; Theme.kt; SkinManager.kt: skin metadata)
- tools/: generate_skin_icons.py (creates the themed icon copies for Rosewater, Aether and Solstice)
- docs/: README images: skin-icons/ (one icon per skin) and home-previews.png (six home pages fanned out)
  - strings: app/src/main/res/values/strings.xml and values-fr/strings.xml (always update both)
- Entry points: MainActivity.kt, PeriodShortcutActivity.kt (launcher shortcuts, no UI)
- CI and release: .github/workflows/android.yml (branch push/PR build and test; manual branch + version release). Versioning and signing steps are in README.md.
- Tests: app/src/test (unit, including AppSkinTest, SkinTest and ui/core/SkinDestinationTest; cover six skins and Contemporary migration) and app/src/androidTest (Room, migrations, repositories)
- Rules: logic in domain/, no logic in composables, every schema change needs a version bump, a Migration and a migration test.