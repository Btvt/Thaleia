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