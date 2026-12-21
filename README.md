# Dance Musick

Native Android music-discovery app built with Kotlin + Jetpack Compose. Features a Spotify-inspired dark interface, animated liquid-glass surfaces, a pulsing splash screen, search, favorites, mini-player, and a full player backed by the standard YouTube embedded player.

> **Important:** YouTube Data API provides search results and metadata, not an unrestricted audio stream. Playback is via the embedded YouTube player and follows YouTube's player policies. This app does not extract or download audio.

## Build the APK

Requirements: Android Studio (or JDK 17 + Android SDK) and Android Gradle Plugin 8.7.3.

```bash
gradle assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`. Run JVM unit tests with `gradle testDebugUnitTest`. GitHub Actions also builds and uploads a `Dance-Musick-APK` artifact on manual dispatch and relevant pushes.

## YouTube Data API v3 key

1. Create/select a project in [Google Cloud Console](https://console.cloud.google.com/).
2. Enable **YouTube Data API v3**.
3. Create an API key under **APIs & Services → Credentials**. Restrict it to YouTube Data API v3 and suitable app restrictions.
4. Launch Dance Musick, open **Settings**, and paste the key. The key is stored locally using Android DataStore.

For local builds, create an ignored `secrets.properties` file in the repo root containing `youtube.api.key=YOUR_KEY`, pass `-Pyoutube.api.key=YOUR_KEY`, or export `YOUTUBE_API_KEY` before building. Do not commit real keys. The value is available as a build-time fallback, while a key entered in Settings is stored locally on the device. Search uses the YouTube `search.list` and `videos.list` endpoints (Music category). Without a key, the app shows a small demo list and playback uses YouTube's embedded IFrame player. Playback, pause, progress, and seeking are controlled through YouTube's official IFrame Player API; live streams do not expose a seekable duration.

## App structure

- `app/src/main/java/com/dancemusick/app/MainActivity.kt` — Compose UI, splash, navigation, player.
- `data/YouTubeApi.kt` — YouTube Data API v3 Retrofit endpoints and DTOs.
- `data/MusicRepository.kt` — search/metadata repository.
- `data/PreferencesStore.kt` — locally stored key and favorites.
- `data/DemoTracks.kt` — starter tracks when no API key is configured.
