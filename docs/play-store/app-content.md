# App content answers

Use these answers in Play Console > App content.

## App access

- All features are available without login or account.
- No restricted content, no promo codes and no test credentials needed.

## Ads

- Does the app contain ads? **No.**
- No advertising SDK or ad identifier is used.

## Content rating questionnaire (IARC)

- App category for the questionnaire: **Utility, productivity, communication or other**.
- Violence, scary content, sexual content, nudity, profanity, drugs, alcohol, tobacco, gambling: **No**.
- User-generated content or user interaction (chat, public sharing, profiles): **No.** Partner sharing sends a private QR code that the user shows to a chosen person. There is no public feed, chat or profile.
- Location sharing: **No**.
- Digital purchases: **No**.
- Expected result: suitable for everyone (for example PEGI 3 / ESRB E / USK 0). The health content is informational, with no graphic images.

## Target audience and content

- Target age group: **18 and older**.
- Not designed for children and not enrolled in the Families program. If you choose a younger age group later, the Families policy and ad rules apply.
- Store presence: may appeal to teens and adults, but the app is not marketed to children.

## Health apps declaration

- Is this a health app? **Yes** (Health & Fitness category).
- Purpose: period, fertility and pregnancy tracking; general health information articles.
- It does not diagnose, treat, cure or prevent any condition.
- It is not a medical device.
- It does not connect to health records, medical devices or health platform data.
- It does not provide medical advice. Predictions are estimates and are not a method of contraception.
- Privacy policy discloses the local storage and encryption.

## Government apps, news apps, financial features

- Government app: **No**.
- News app: **No**.
- Financial features or financial products: **No**.
- COVID-19 contact tracing or status: **No**.

## Data deletion

- No accounts, so no in-app/web deletion request flow is required for account data.
- Users can delete all local data in Settings > Delete all my data, or by uninstalling the app.

## Permissions and sensitive access

The Play build manifest uses:

- `POST_NOTIFICATIONS`: local reminders.
- `CAMERA`: optional QR scan for partner sharing. Camera hardware is not required.
- `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`: added by AndroidX WorkManager for local reminders and automatic backup.

No location, contacts, microphone, SMS, call log, broad photo/video, or health platform permissions are requested. The Play build also does not request `INTERNET`. Only the separate GitHub APK uses `INTERNET` for its optional update check.

## Play Console store settings

- Category: Health & Fitness
- App type: App
- Price: Free
- Contains ads: No
- In-app purchases: No
- Privacy policy: https://btvt.github.io/Thaleia/privacy-policy.html
- Support email: TODO add your email in Play Console
- Website: https://github.com/Btvt/Thaleia
