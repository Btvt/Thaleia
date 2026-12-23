# Handoff — 2026-12-23

## Done in this session
- Made Botanical the default skin (`AppSkin.DEFAULT = BOTANICAL`). Fresh installs and data reset use it. Saved skin keys stay the same (`"default"` still maps to Editorial).
- Calendar: shorter day cells (1.2 ratio), smaller gaps/paddings, compact "Add or edit details" button. Day details panel gets more room.
- Calendar day cells: colored shape is clipped, but cycle-day bubble, markers and phase code draw above it. Circle cells (Rosewater, Aether) put the bubble top-center. No more cut number bubbles.
- Removed quick-log "+" button from Botanical and Solstice bottom bars. Removed "Log period" button from all six home pages. Calendar menu is the only entry to the calendar.
- Removed Back button from primary screens (Calendar, Statistics, Settings). Help/Appearance/Notifications/Day edit/Phases keep Back.
- Navigation fix: Today menu now pops the back stack to Home (`popBackStack(Routes.HOME, false)`), so it always returns to Home from Calendar.
- Help page: GitHub link moved inside the About card.
- Home cycle day fix: `currentCycleDay` ignores future cycle starts, matching calendar day numbers. Added a unit test.
- Updated `AppSkinTest` for Botanical default.

## Git / release
- Branch `polish` from `origin/main`, commit `c669aa7` (author Escha). Local `reskin` was clean after the change moved to `polish`; the Botanical default edits from `reskin` are in `c669aa7`.
- PR #2 merged: https://github.com/Btvt/Thaleia/pull/2 (merge commit `215aac4560`).
- Release v0.2.1: https://github.com/Btvt/Thaleia/releases/tag/v0.2.1 (tag on `215aac4560`, asset `Thaleia-0.2.1.apk`).
  - APK checked: versionName `0.2.1`, versionCode `201`, signer SHA-256 `b5c24e88...be9229` (`OU=Paper_Inc`).
  - Release body updated with hand-written notes.
- CI: PR closed run `51237318816` success, push run `51237318389` success.

## Notes / next time
- Local `main` was not updated after merge; use `git fetch origin` and work from `origin/main`.
- Branch `reskin` is stale (pre-0.2.1) and already merged; do not reuse it.
- Uncommitted edits in `build/` are ignored helper scripts (PR body, release body, watcher). `handoff.md` is untracked on purpose; do not commit it.
- Unit tests: `./gradlew.bat :app:testDebugUnitTest` passed locally; no on-device UI check was done for the layout changes.
