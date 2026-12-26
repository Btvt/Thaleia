# What you must provide for Google Play

The text answers, policies and store graphics are ready in this folder. This file lists the items only you can do or provide, and how to get each one.

## Checklist

| # | Item | Status | How to get it |
|---|------|--------|---------------|
| 1 | Play Console account | You do this | Sign up once at https://play.google.com/console. Pay the one-time 25 USD fee. Finish identity and payment verification. |
| 2 | Phone screenshots (English, 7 shots) | Ready | `docs/play-store/graphics/phone-en-*.png`, made with the sample data. French set optional, see [graphics.md](graphics.md). |
| 3 | Support email | You do this | Use an email address you check. Type it in Play Console > Store settings. It is not stored in this repo. |
| 4 | Public privacy policy link | You do this | Push `docs/` to `main`, then turn on GitHub Pages (branch `main`, folder `/docs`). The link becomes `https://btvt.github.io/Thaleia/privacy-policy.html`. |
| 5 | Upload keystore backup | You do this | Copy your release keystore file and its passwords to a safe place (for example a password manager). Play App Signing needs the same upload key for every update. |
| 6 | AAB file | Ready | Download `Thaleia-X.Y.Z.aab` from the Assets list of the latest GitHub release. It is the Play build: no update check, no internet permission. See [README.md](README.md#aab-from-github-releases). |
| 7 | App icon 512 x 512 | Ready | `docs/play-store/graphics/icon-512.png`. Rebuild with `python docs/play-store/graphics/make_graphics.py` if the skins change. |
| 8 | Feature graphic 1024 x 500 | Ready | `docs/play-store/graphics/feature-graphic.png`. Replace it if you want a different image. |
| 9 | Listing text (EN and FR) | Ready | Copy from [listing.md](listing.md). |
| 10 | Data safety answers | Ready | Copy from [data-safety.md](data-safety.md). |
| 11 | App content answers | Ready | Copy from [app-content.md](app-content.md). |
| 12 | Optional: tablet screenshots, promo video | Optional | Same method as phone screenshots; video needs a YouTube link. |

## Steps in order

1. Back up the upload keystore and passwords (item 5).
2. Merge `docs/` into `main` and turn on GitHub Pages. Open the privacy policy link in a private browser window to check it.
3. Create the app in Play Console with package name `com.paper.thaleia`.
4. (Done) English phone screenshots are in `docs/play-store/graphics/`.
5. Upload `Thaleia-X.Y.Z.aab` to Internal testing.
6. Fill the store listing with [listing.md](listing.md), the graphics from [graphics.md](graphics.md), then App content and Data safety.
7. Add your support email and the privacy policy URL.
8. Install the test build from the Play internal test link and check it.
9. Roll out to Production.

## Notes

- The release workflow adds `Thaleia-X.Y.Z.aab` (the Play build) to every GitHub release. You do not need to build it by hand. The APK on GitHub is a different build that keeps the optional GitHub update check.
- The app is free, has no ads and no in-app purchases, so you do not need a Google Play Billing setup or a merchant account.
- If Play asks for a newer target API level later, update `targetSdk` in `app/build.gradle.kts` and release a new version.
