# Google Play Store preparation

These files hold the text and answers that Google Play Console asks for. Use them when you publish Thaleia on Google Play.

## Files

- [required-from-you.md](required-from-you.md): the list of items only you can provide or do, with steps. Start here.
- [../privacy-policy.md](../privacy-policy.md): public privacy policy (English and French). Play requires a public URL.
- [../terms.md](../terms.md): licence and terms (English and French). In-app Help already shows a short version.
- [listing.md](listing.md): app name, short description and full description (English and French).
- [data-safety.md](data-safety.md): Data safety form answers.
- [app-content.md](app-content.md): App content answers (app access, ads, content rating, target audience, health declaration, data deletion).
- [graphics.md](graphics.md): store graphic and screenshot requirements.

## Host the privacy policy

Play requires a public link to the privacy policy, for example on a normal web page.

1. Push this `docs/` folder to the `main` branch.
2. In the GitHub repository, open **Settings > Pages**.
3. Choose **Deploy from a branch**, branch `main`, folder `/docs`, then save.
4. The policy is at `https://btvt.github.io/Thaleia/privacy-policy.html` (and the terms at `https://btvt.github.io/Thaleia/terms.html`). Open the link in a private window to confirm it works.
5. Put the privacy policy URL in Play Console. Use the same URL in the app listing and in Play Console's store settings.

The policy names GitHub issues as the contact method. Play Console also asks for a support email address. Add your own email there; it does not need to be in this repository.

## AAB (Android App Bundle)

An AAB is the upload format Google Play uses. It is a ZIP-like package with the app code and resources for all device types. Play splits it into the right APK for each phone, so users download a smaller app.

An AAB is required for new apps and updates on Google Play. You cannot publish an APK as a new app. An AAB also cannot be installed directly on a phone; it is only for upload to Play.

The app has two flavors in `app/build.gradle.kts`:

- `play`: the build for Google Play. It has no update check and no internet permission. It makes no network requests.
- `github`: the build for GitHub releases. It keeps the optional GitHub update check.

The signing settings in `app/build.gradle.kts` already apply to the release build type. Build the signed AAB locally with the same four keystore variables used for the release APK:

```bash
export THALEIA_KEYSTORE_PATH=/path/to/release.keystore
export THALEIA_KEYSTORE_PASSWORD=...
export THALEIA_KEY_ALIAS=...
export THALEIA_KEY_PASSWORD=...
./gradlew :app:bundlePlayRelease -PappVersionName=1.0.0
```

The file is at `app/build/outputs/bundle/playRelease/app-play-release.aab`. Upload that file to Play Console.

### AAB from GitHub releases

The release workflow (`.github/workflows/android.yml`) builds the signed Play AAB together with the GitHub APKs. Every new GitHub release has three assets:

- `Thaleia-X.Y.Z.aab`: the `play` build. Upload this file to Play Console.
- `Thaleia-X.Y.Z.apk`: the `github` build. Signed APK for direct install from GitHub, with the optional update check.
- `Thaleia-X.Y.Z-debug.apk`: GitHub debug test build with the `.debug` suffix.

To get the AAB, open the latest release at `https://github.com/Btvt/Thaleia/releases`, then download `Thaleia-X.Y.Z.aab` from the Assets list. You can also run the workflow by hand from the Actions tab with a version number.

There are also debug bundle tasks (`bundleGithubDebug`, `bundlePlayDebug`), which write debug AABs. Do not upload them to Play. They use the debug key and the `.debug` package name. Like any AAB, they cannot be installed on a phone directly. Use the debug APK for local testing.

Notes:

- Play App Signing: the keystore you use signs the upload key. Google keeps the app signing key and signs the APKs for users. Keep a safe backup of your keystore and passwords.
- The Play build and the GitHub APK have the same package name but different signing keys. A user cannot install the GitHub APK over the Play app, or the Play app over the GitHub APK, without uninstalling first.
- The version code is computed from the version name (`major * 10000 + minor * 100 + patch`). It must increase for every upload. Use a new `appVersionName` for each Play upload.
- Target SDK 37 satisfies the current Play target API requirement.

## Play Console steps

1. Create the app in Play Console with package name `com.paper.thaleia`, default language English, app type App, free.
2. Upload the signed AAB to Internal testing first and install it from the Play test link.
3. Fill **Store presence > Main store listing** with `listing.md` (English) and add a French translation with the French text.
4. Upload the graphics listed in `graphics.md`.
5. Fill **App content** with `app-content.md`.
6. Fill **Data safety** with `data-safety.md`.
7. Set category **Health & Fitness**, select tags, add the privacy policy URL and support email.
8. Choose countries and finish the testing track, then roll out to production.
9. Before each release, update the What's new popup and patch notes as described in `AGENTS.md`, and update the Play "What's new" text to match.

## Files still missing (you must add them)

See [required-from-you.md](required-from-you.md) for the full list and steps. In short:

- Optional: French phone screenshots (the English set of 7 is ready in `docs/play-store/graphics/phone-en-*.png`).
- Support email address for Play Console.
- A saved copy of your upload keystore and passwords.
- GitHub Pages turned on, so the privacy policy URL works.

The store icon (`icon-512.png`) and the feature graphic are already in `docs/play-store/graphics/`. See [graphics.md](graphics.md).
