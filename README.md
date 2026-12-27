# Thaleia - A "Menstruation cycle tracking" Android app

[![Latest release](https://img.shields.io/github/v/release/Btvt/Thaleia?label=release&sort=semver)](https://github.com/Btvt/Thaleia/releases/latest)
[![License](https://img.shields.io/github/license/Btvt/Thaleia?label=license)](LICENSE)
[![Downloads](https://img.shields.io/github/downloads/Btvt/Thaleia/total?label=downloads)](https://github.com/Btvt/Thaleia/releases)

[![Download the latest APK](https://img.shields.io/badge/Download-Latest%20APK-3F5D4A?style=for-the-badge&logo=android&logoColor=white)](https://github.com/Btvt/Thaleia/releases/latest)

| <img src="docs/skin-icons/editorial.png" width="88" alt="Editorial skin icon"> | <img src="docs/skin-icons/botanical.png" width="88" alt="Botanical skin icon"> | <img src="docs/skin-icons/minimalist.png" width="88" alt="Minimalist skin icon"> | <img src="docs/skin-icons/rosewater.png" width="88" alt="Rosewater skin icon"> | <img src="docs/skin-icons/aether.png" width="88" alt="Aether skin icon"> | <img src="docs/skin-icons/solstice.png" width="88" alt="Solstice skin icon"> |
|:---:|:---:|:---:|:---:|:---:|:---:|
| Editorial | Botanical | Minimalist | Rosewater | Aether | Solstice |

## What it is

Thaleia is a local Android app to log periods, review them on a calendar, and
see estimates for the next period and cycle phases. Privacy by design is the
goal. Unlike most similar apps, it has [no ads, no account, no tracking, no
paywall and no subscription](https://www.youtube.com/shorts/VuwK-THpFow), and there never will be. Your data stays on your phone.

<sub>*It was for my gf y'all. Got fed up she got ads, paywall, data leak and stuff. Keep your shit at home.
I don't need your money. I mean, I do want money, just give me Steam gift cards. Made with love and AI.*</sub>

![The six Thaleia home pages fanned out like a hand of cards](docs/home-previews.png)

## Features

- **Log your cycle:** use the Home quick-update card ("Tell me about your day"), the calendar day view, the home-screen widget, or the app shortcuts to mark periods, flow (with blood clots), mood, symptoms, vaginal discharge, digestion and stools, contraception, weight, and notes.
- **Calendar:** browse months, jump to any month and year from the title, tap a day for details, drag across days to mark a period, drag to select, edit a day, and undo changes.
- **Estimates and phases:** see the next period estimate, fertile window, cycle day, and current phase from your logged cycles. Open the phase guide for details.
- **Custom cycle durations:** set cycle length, period duration, and phase lengths in Settings, or let the app estimate them.
- **Statistics:** view daily charts for flow, mood, symptoms, vaginal discharge, digestion, contraception, and weight over the last 1, 3, 6, or 12 months. Switch to the zoomed-out calendar view to color days for one selected label.
- **Reminders:** daily check-in and reminders around the next estimated period, with an option to show labels on the lock screen and to pause tracking.
- **Data control:** export an encrypted backup (with a passphrase you choose) or an unencrypted backup, import a backup with replace or merge, and delete all data. Old unencrypted backups still import. All data stays on the phone. Uninstalling the app deletes all app data; updates keep it. If you save an export in Downloads, a fresh install finds the newest one and asks if you want to use it, then if you want to keep or delete it.
- **Update checks (GitHub build only):** GitHub release check, off by default, with a consent prompt on first launch. The Google Play build has no update check; Google Play handles updates.
- **Skins:** six skins (Editorial, Botanical, Minimalist, Rosewater, Aether, Solstice), each with its own home page, icon, and light and dark colors that follow the system theme. Switch them instantly in Settings.
- **Category order and visibility:** reorder log categories in Settings, or turn a category off so it no longer appears in day details, statistics, the calendar, and the widget.
- **Language:** English and French, or follow the system language.
- **Calendar options:** show cycle day numbers in calendar cells.
- **Not medical advice:** estimates are not a medical device or a method of contraception.

## Privacy and network use

- Your cycle data stays in private app storage on your phone, and it is
  encrypted. The database is encrypted with SQLCipher and the settings are
  encrypted. Their key is kept by the Android Keystore and does not leave the
  phone. There is no account, no cloud sync, no analytics and no ads.
- Export and import use only files you choose. You can export an encrypted
  backup with a passphrase you set; without that passphrase, the file cannot be
  read. You can also export an unencrypted backup, which anyone who opens the
  file can read. Old unencrypted backups still import.
- The GitHub build uses the internet only to check GitHub for a new release.
  You allow this in a prompt on first launch. You can turn it off (or back on)
  in Settings > Updates. When it is off, the app makes no network requests.
  Only the GitHub release check sends a request. It sends no cycle data.
- The Google Play build has no update check and no internet permission. It
  makes no network requests. Google Play updates the app.
- Android backups are disabled (`android:allowBackup="false"`), so uninstalling the app removes all app data. Updates keep the data. To keep data across a reinstall, export it first.

## Install

Download the latest `Thaleia-<version>.apk` from the
[GitHub Releases](https://github.com/Btvt/Thaleia/releases/latest) page and open
it on your phone. Android may ask you to allow installs from your browser or
file manager.

The APK on GitHub is the GitHub build: it keeps the optional GitHub update
check. Google Play gets the Play build from the same release
(`Thaleia-<version>.aab`). That build has no update check and no internet
permission. Both builds have the same package name `com.paper.thaleia`, but
they are signed with different keys, so you cannot install one over the other.

A debug build (`Thaleia-<version>-debug.apk`) is also available for testing on
the same release page. It installs next to the release build as a separate app
("Thaleia Debug", package `com.paper.thaleia.debug`).

## Build from source

Requirements: JDK 25 (the Gradle wrapper can download it with the toolchain
resolver) and the Android SDK.

```
./gradlew :app:assembleDebug
./gradlew :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest
```

The app has two flavors: `github` (with the optional GitHub update check) and
`play` (for Google Play, no update check, no internet permission).

Debug APKs: `app/build/outputs/apk/github/debug/app-github-debug.apk` and
`app/build/outputs/apk/play/debug/app-play-debug.apk`.

Release APK (GitHub): `app/build/outputs/apk/github/release/app-github-release.apk`.
Release AAB (Play): `app/build/outputs/bundle/playRelease/app-play-release.aab`.
To sign them locally, set these environment variables before running
`assembleGithubRelease` or `bundlePlayRelease`:

- `THALEIA_KEYSTORE_PATH`: path to the keystore file
- `THALEIA_KEYSTORE_PASSWORD`
- `THALEIA_KEY_ALIAS`
- `THALEIA_KEY_PASSWORD`

Without them, the release APK is unsigned and cannot be installed.

## Tests

- Unit tests: `./gradlew :app:testGithubDebugUnitTest :app:testPlayDebugUnitTest`
- Instrumented tests (need a device or emulator):
  `./gradlew :app:connectedGithubDebugAndroidTest`

## Licence

Thaleia is free and open-source software licensed under the GNU General Public License v3.0 or later (GPL-3.0-or-later).
You are free to use, study, modify and redistribute Thaleia, including commercially, provided you comply with the licence.
If you distribute modified versions of Thaleia, you must make their corresponding source code available under the same licence.
See [LICENSE](LICENSE) for the full licence text.

Thaleia is built with a simple philosophy: no ads, no tracking, no accounts, no subscriptions and no paywalls. Your cycle data stays on your device.
Forks and modified versions are welcome, but they are independent projects. Please clearly identify modified versions and do not imply that they are official Thaleia releases.

## Google Play Store

Play Store listing text, Data safety answers, App content answers, the public privacy policy and the AAB build steps are in [docs/play-store/README.md](docs/play-store/README.md).