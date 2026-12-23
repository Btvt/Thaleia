# Thaleia - A "Menstruation cycle tracking" Android app

| <img src="docs/skin-icons/editorial.png" width="88" alt="Editorial skin icon"> | <img src="docs/skin-icons/botanical.png" width="88" alt="Botanical skin icon"> | <img src="docs/skin-icons/minimalist.png" width="88" alt="Minimalist skin icon"> | <img src="docs/skin-icons/rosewater.png" width="88" alt="Rosewater skin icon"> | <img src="docs/skin-icons/aether.png" width="88" alt="Aether skin icon"> | <img src="docs/skin-icons/solstice.png" width="88" alt="Solstice skin icon"> |
|:---:|:---:|:---:|:---:|:---:|:---:|
| Editorial | Botanical | Minimalist | Rosewater | Aether | Solstice |

## What it is

Thaleia is a local Android app to log periods, review them on a calendar, and
see estimates for the next period and cycle phases. Privacy by design is the
goal. Unlike most similar apps, it has [no ads, no account, no tracking, no
paywall and no subscription](https://www.youtube.com/shorts/VuwK-THpFow), and there never will be. Your data stays on your phone.

<sub>*It was for my gf y'all. Got fed up she got ads, paywall, data leak and stuff. Keep your shit at home.
I don't need your money. I mean, I do want money, just give me Steam gift cards.*</sub>

![The six Thaleia home pages fanned out like a hand of cards](docs/home-previews.png)

## Features

- **Log your cycle:** use the Home quick-update card ("Tell me about your day"), the calendar day view, the home-screen widget, or the app shortcuts to mark periods, flow (with blood clots), mood, symptoms, vaginal discharge, digestion and stools, contraception, weight, and notes.
- **Calendar:** browse months, jump to any month and year from the title, tap a day for details, drag across days to mark a period, drag to select, edit a day, and undo changes.
- **Estimates and phases:** see the next period estimate, fertile window, cycle day, and current phase from your logged cycles. Open the phase guide for details.
- **Custom cycle durations:** set cycle length, period duration, and phase lengths in Settings, or let the app estimate them.
- **Statistics:** view daily charts for flow, mood, symptoms, vaginal discharge, digestion, contraception, and weight over the last 1, 3, 6, or 12 months. Switch to the zoomed-out calendar view to color days for one selected label.
- **Reminders:** daily check-in and reminders around the next estimated period, with an option to show labels on the lock screen and to pause tracking.
- **Data control:** export an encrypted backup (with a passphrase you choose) or an unencrypted backup, import a backup with replace or merge, and delete all data. Old unencrypted backups still import. All data stays on the phone. Uninstalling the app deletes all app data; updates keep it. If you save an export in Downloads, a fresh install finds the newest one and asks if you want to use it, then if you want to keep or delete it.
- **Update checks:** GitHub release check, off by default, with a consent prompt on first launch.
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
- The app uses the internet only to check GitHub for a new release. You allow
  this in a prompt on first launch. You can turn it off (or back on) in
  Settings > Updates. When it is off, the app makes no network requests.
- Only the GitHub release check sends a request. It sends no cycle data.
- Android backups are disabled (`android:allowBackup="false"`), so uninstalling the app removes all app data. Updates keep the data. To keep data across a reinstall, export it first.

## Install

Download the latest `Thaleia-<version>.apk` from the
[GitHub Releases](https://github.com/Btvt/Thaleia/releases) page and open it on
your phone. Android may ask you to allow installs from your browser or file
manager.

A debug build is also available for testing. It installs next to the release
build as a separate app ("Thaleia Debug", package `com.paper.thaleia.debug`).

## Build from source

Requirements: JDK 25 (the Gradle wrapper can download it with the toolchain
resolver) and the Android SDK.

```
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Debug APK: `app/build/outputs/apk/debug/app-debug.apk`.

Release APK: `app/build/outputs/apk/release/app-release.apk`. To sign it
locally, set these environment variables before running `assembleRelease`:

- `THALEIA_KEYSTORE_PATH`: path to the keystore file
- `THALEIA_KEYSTORE_PASSWORD`
- `THALEIA_KEY_ALIAS`
- `THALEIA_KEY_PASSWORD`

Without them, the release APK is unsigned and cannot be installed.

## Versioning and releases

The app version is a semantic version `X.Y.Z` (for example `1.2.0`).

- The release tag is `vX.Y.Z`. The update check compares this tag with the app
  version.
- The app version is set by the Gradle property `appVersionName` (default
  `1.0.0`). `versionCode` is computed from it as
  `major * 10000 + minor * 100 + patch`, so `1.2.3` becomes `10203`. You can
  override it with `appVersionCode`.
- Releases are GitHub Releases with the signed APK attached. Users download
  the APK from there; there is no store listing.
- A merged pull request creates the next tag and release. Put `(major)` or
  `(minor)` in the PR title to choose the version increase; with no marker,
  the patch version increases.

## GitHub Actions (CI and release)

The workflow is in `.github/workflows/android.yml`.

- Branch push and pull request: builds the debug APK and runs unit tests.
- Merged pull request: creates a new tag and publishes a signed release
  automatically. The version is increased from the latest `vX.Y.Z` tag:
  - Add `(major)` in the PR title to increase the major version.
  - Add `(minor)` in the PR title to increase the minor version.
  - Otherwise, the patch version increases.
  - The first release is `v1.0.0` when no tag exists yet.
- Manual run (`workflow_dispatch`): pick the branch in the GitHub "Use workflow
  from" selector, enter a version `X.Y.Z`, and keep "Create a GitHub release"
  on. The workflow runs tests, builds a signed release APK, creates tag
  `vX.Y.Z`, and publishes a release with `Thaleia-X.Y.Z.apk`.
- Set the "Create a GitHub release" input to false to only build and test a
  manual run.
- The release job needs the `contents: write` permission and the signing
  secrets below. Secrets are not available to pull requests from forks.

Add these repository secrets under Settings > Secrets and variables > Actions:

- `ANDROID_KEYSTORE_BASE64`: the keystore file encoded with
  `base64 -w0 release.keystore`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Keep the same keystore for all releases. Android only installs an update over
an older version when both APKs use the same signing key.

## Tests

- Unit tests: `./gradlew :app:testDebugUnitTest`
- Instrumented tests (need a device or emulator):
  `./gradlew :app:connectedDebugAndroidTest`

## Licence

No licence file is published in this repository yet. Add a `LICENSE` file
before you distribute or reuse the code outside this project.
