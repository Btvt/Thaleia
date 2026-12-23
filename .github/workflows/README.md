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
  on. The workflow runs tests, builds a signed release APK and a debug APK,
  creates tag `vX.Y.Z`, and publishes a release with `Thaleia-X.Y.Z.apk` and
  `Thaleia-X.Y.Z-debug.apk`.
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