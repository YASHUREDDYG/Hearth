# Hearth Release Instructions

The Pages download `app-hearth-latest.apk` is refreshed from the verified APK after each release build. Record its SHA-256 in the release notes.

## Build the APK

1. Update `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Configure a release signing key outside the repository. Do not publish a debug-signed APK as a production release.
3. Build and verify the release variant:

   ```powershell
   .\gradlew.bat :app:assembleRelease :app:lintRelease
   .\gradlew.bat :app:testDebugUnitTest
   ```

4. Test the signed APK on a physical Android 12 or newer device. Record device-specific behavior and known service limitations in the release notes.

## Publish a GitHub release

Use GitHub's release page or the helper script. The helper requires an explicit repository, version tag, APK path, and `--publish` flag. Without `--publish`, it prints the proposed command and exits without creating a release.

```powershell
python scripts/create-release.py --repo OWNER/Hearth --tag v1.2.3 --apk path\to\signed.apk
python scripts/create-release.py --repo OWNER/Hearth --tag v1.2.3 --apk path\to\signed.apk --publish
```

The helper checks GitHub CLI authentication, validates the APK archive, and refuses to replace an existing release tag. Review the proposed release and notes before publishing.

## GitHub Pages APK

The landing page links to `docs/app-hearth-latest.apk`. Replace that file only with the tested, signed APK you intend to serve from Pages. GitHub Releases and the Pages APK are separate artifacts; update both when publishing a new app version.
