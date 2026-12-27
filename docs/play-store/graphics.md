# Store graphics and screenshots

Play Console needs these image files for the listing. Ready files are in `docs/play-store/graphics/`.

## Ready

- **App icon**: `graphics/icon-512.png`. 512 x 512 px, PNG, no transparency. Made from the Botanical skin icon (`docs/skin-icons/botanical.png`). If you change the default skins, rebuild it with `python docs/play-store/graphics/make_graphics.py`.
- **Feature graphic**: `graphics/feature-graphic.png`. 1024 x 500 px, PNG, no alpha. Shows the Botanical icon, the app name and the six-skin phone preview from `docs/home-previews.png`. You can replace it with your own image if you want.

- **Phone screenshots (English)**: 1080 x 1920 px, 24-bit PNG without alpha. Taken from the app with the Debug sample data loaded (Settings > System > Use sample data), so they show test data only.
  - `graphics/phone-en-home.png`: Home with sample data, custom label and pregnancy card.
  - `graphics/phone-en-calendar-month.png`: Calendar month view (June 2026).
  - `graphics/phone-en-calendar-year.png`: Calendar year view (2026).
  - `graphics/phone-en-statistics.png`: Statistics with duration and view options.
  - `graphics/phone-en-did-you-know.png`: Did You Know list, search and tags.
  - `graphics/phone-en-article.png`: Did You Know article with a sourced picture.
  - `graphics/phone-en-baby.png`: Baby page with the local 3D model.

  These shots were taken on the debug build, with the debug app name and debug badge hidden for the capture only (a temporary debug resource override, reverted after). Upload them as the English phone screenshots in Play Console.

The old `app/src/main/ic_launcher-playstore.png` file is still the default Android Studio template icon. Do not upload it. Use `graphics/icon-512.png` instead.

## Still to add (optional)

- **Phone screenshots (French)**: not taken yet. Switch the app language to French, load the sample data, take the same screens and save them as `phone-fr-*.png` (1080 x 1920).

How to retake screenshots:

1. Install the debug APK from a release, or build and install it with `./gradlew :app:installDebug`.
2. Load the sample data: Settings > System > Use sample data (2026).
3. Set the emulator size to 9:16 with `adb shell wm size 1080x1920`.
4. Open each screen and run `adb exec-out screencap -p > docs/play-store/graphics/phone-en-home.png`.
5. Convert to RGB (no alpha) if needed. Play accepts 24-bit PNG or JPEG, 16:9 or 9:16, each side between 320 and 3840 px.

Do not show real health data. Use the sample data only.

## Recommended

- 7-inch and 10-inch tablet screenshots (up to 8 each).
- A short promo video (optional, YouTube link).

## Naming tip

Use clear names, for example:

```
graphics/icon-512.png
graphics/feature-graphic.png
graphics/phone-en-home.png
graphics/phone-en-calendar.png
graphics/phone-fr-home.png
graphics/phone-fr-calendar.png
```
