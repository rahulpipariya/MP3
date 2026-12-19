# MP3 Downloader (Android)

A simple Android app for authorized direct MP3 URLs. YouTube URLs are handed to the YouTube app/browser and are not downloaded or extracted.

## Features in this starter build
- Dark/light theme toggle
- Direct HTTP(S) URLs ending in `.mp3`
- Android Download Manager download notifications and progress status refresh
- Download history
- Saves downloads under `Music/MP3 Downloader`

## Important limitations
- Pause/resume controls are not implemented in this starter build; Android's Download Manager manages transfers and may pause them according to system/network conditions.
- Only use audio you own, have permission to download, or that is offered for download by its rights holder.
- YouTube links open externally. The app does not extract audio from YouTube.

## Build an APK using GitHub Actions (can be done from a tablet browser)
1. Create/sign in to a GitHub account and create a **public** repository named `MP3Downloader`.
2. Extract this project ZIP. Upload the *contents* of the `MP3Downloader` folder to the repository root (so `app/`, `build.gradle.kts`, `settings.gradle.kts`, and `.github/` are at the top level).
3. Open the repository's **Actions** tab and allow workflows if GitHub asks.
4. The workflow named **Build MP3 Downloader APK** runs on the `main` branch. If it does not start automatically, open it and tap **Run workflow**.
5. When the run finishes successfully, open that run, scroll to **Artifacts**, and download `MP3-Downloader-debug-APK`.
6. Extract the artifact ZIP on your tablet and tap `app-debug.apk` to install. If Android asks, allow Chrome or Files to install unknown apps for this installation, then turn that permission off again if desired.

The workflow builds a debug APK; it is suitable for testing and personal installation, not Play Store publishing.
