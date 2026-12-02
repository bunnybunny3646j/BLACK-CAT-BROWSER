# BLACK CAT BROWSER

Purple + Black Android browser starter project.

## Build
1. Install Android Studio on a computer.
2. Open this folder as an existing project.
3. Let Gradle sync, then build/run the `app` module on an Android device.

## Current features
- Android WebView browser with address/search bar
- Google search, back, refresh, home
- ZIP file picker and basic `manifest.json` content-script importer
- Purple/black UI and custom app icon asset

## Important extension limitation
Android System WebView is not Chromium with the Chrome Extensions platform. This starter imports a limited subset of unpacked-style ZIP extensions: `manifest.json` plus `content_scripts` JavaScript files and URL match patterns. It does **not** support arbitrary Chrome extensions, background service workers, popup pages, options pages, browser APIs (`chrome.*`), or full Chrome Web Store compatibility. Imported scripts run with page-level limitations and may fail on sites with strict Content Security Policy. Only install ZIPs from sources you trust.

This is a source project, not a prebuilt APK. A signed APK should be built and tested with Android Studio.

## Build a normal installable APK online (GitHub Actions)
1. Create a GitHub repository and upload the contents of this project ZIP.
2. Open the repository's **Actions** tab.
3. Select **Build BLACK CAT BROWSER APK** and tap **Run workflow**.
4. When the run finishes, open its summary and download the `BLACK-CAT-BROWSER-debug-apk` artifact.
5. Extract the artifact and install `app-debug.apk` on your Android phone. If Android asks, allow installs from that source.

This produces a normal installable debug APK. It is not a Play Store release or a signed release build.
