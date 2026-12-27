# Data safety form answers

Use these answers in Play Console > App content > Data safety. They match the Play build (`play` flavor).

## Overview

- Does your app collect or share any of the required user data types? **No.**
- Is all of the user data collected by your app encrypted in transit? **No user data is collected.** The Play build makes no network request at all.
- Do you provide a way for users to request that their data is deleted? **No account exists.** All data is on the device and can be deleted in the app. In the data deletion question, state that the app has no accounts and users can delete all data in Settings or by uninstalling.
- Data types collected: **none**.
- Data types shared: **none**.

## Notes for the declaration

- Thaleia keeps cycle data, symptoms, notes, pregnancy data and settings only in private app storage on the device. The database and settings are encrypted. No data goes to the developer or to a server.
- No account, no analytics, no ads, no crash reporting and no tracking SDKs are used.
- Export, import and partner QR sharing happen only when the user starts them. The user chooses where to save or send the data.
- The automatic backup file stays on the phone and is encrypted. It is deleted with Delete all my data.
- The Play build makes no network requests. It has no internet permission and no update check. Google Play updates the app.
- The GitHub APK (not on Play) has an optional GitHub update check (`api.github.com/repos/Btvt/Thaleia/releases/latest`). It sends no user or health data. It is not part of the Play build.
- External article links and the GitHub link open in the user's browser only when tapped.
- Camera is used only for scanning a partner QR code on the device. The image is not stored or sent.
- Libraries that touch data: SQLCipher (local database), AndroidX Room and WorkManager (local storage and local background work), ZXing (local QR code create and scan), AndroidX WebKit (local bundled 3D viewer). None of these is an analytics, ads or crash reporting service.

## Data deletion (Play question)

- No account creation is offered, so a web data-deletion link is not required.
- Users delete all data in the app: Settings > Delete all my data.
- Uninstalling the app deletes all local app data.
- No server copy exists.
