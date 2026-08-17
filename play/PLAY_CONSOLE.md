# Ship Almirath to Google Play

Package: `com.zhk.faraid`  
Version: `1.0.0` (versionCode `1`)  
Target API: 36 (required for new apps from 31 August 2026)

## 1. One-time: upload key (already created on this PC)

The Play upload keystore lives **only on this machine**:

- `keystore/upload-keystore.jks`
- `keystore.properties` (passwords)

Copy both to an encrypted backup you control. If the key is lost, you cannot ship updates under this package name without a Play support identity check.

`keystore.properties` is gitignored. CI still builds an unsigned/debug-signed bundle as a smoke test.

## 2. Build the Play artifact

```powershell
$env:JAVA_HOME = "C:\Users\zkhan\.jdks\ms-17.0.18"
.\gradlew.bat :app:bundleRelease
```

Output:

`app/build/outputs/bundle/release/app-release.aab`

That is what you upload. Do not upload the debug APK (`com.zhk.faraid.debug`).

## 3. Play Console

1. Open [Google Play Console](https://play.google.com/console) with a developer account (one-time $25 if you do not have one).
2. Create app → name **Almirath** → app → free.
3. **Let Google manage Play App Signing.** Upload this AAB; Google keeps the distribution key. You keep the upload key above.
4. Paste copy from [`STORE_LISTING.md`](STORE_LISTING.md).
5. Privacy policy URL: the GitHub file in that same document.
6. Data safety: nothing is collected (no internet permission; saves never leave the device).
7. Content rating questionnaire: complete IARC.
8. Target audience: 18+.
9. Start with **internal testing** (add your Gmail), install from the testing link, then promote to production.

## 4. After you upload

Play will run pre-launch checks. Common first-time flags this app should already satisfy:

- Target API 36
- No cleartext traffic (no network)
- AAB, not APK
- 16 KB page size (no native libraries)

Each later release: raise `versionCode` by 1 in `app/build.gradle.kts`, then `bundleRelease` again.

iOS App Store and security notes: [Almirath-iOS](https://github.com/ZeeshanHKhan/Almirath-iOS).
