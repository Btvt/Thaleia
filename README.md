# Thaleia - A "Menstruation cycle tracking" Android app

[![Thaleia app icon](app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp)](app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp)

Here's how you make my super easy Android app,
no account, no subscription, no paywall, no shenanigan, no fluff, 
no bake,  no refrigerate, no flour, no sugar, no gluten, no egg, no carb, no fat, 
no woman, no crime, no beans, no greens, no potatoes, no tomatoes, no lambs, 
no rams, no hogs, no dogs, no chickens, no turkey, no rabbits

https://www.youtube.com/watch?v=Q3ZLu5cL7Ys

## What it is

Thaleia is a local Android app to log periods, review them on a calendar, and
see estimates for the next period and cycle phases. Estimates are not medical
advice and not a method of contraception.

## Privacy and network use

- Your cycle data stays in private app storage on your phone. There is no
  account, no cloud sync, no analytics and no ads.
- Export and import use only files you choose.
- The app uses the internet only to check GitHub for a new release. You allow
  this in a prompt on first launch. You can turn it off (or back on) in
  Settings > Updates. When it is off, the app makes no network requests.
- Only the GitHub release check sends a request. It sends no cycle data.
- Backups are disabled (`android:allowBackup="false"`).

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
