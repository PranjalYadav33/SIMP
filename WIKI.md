# SimpMusic Wiki

Welcome to the deep-dive documentation of **SimpMusic**, a powerful, feature-rich, and open-source YouTube Music client built with **Kotlin Multiplatform (KMP)** and **Compose Multiplatform**.

This wiki is designed for developers, contributors, or anyone curious about how a modern, modular, cross-platform media app is built from the ground up.

---

## 1. Project Overview & Architecture

SimpMusic isn't just a simple wrapper; it's a sophisticated application that leverages the power of Kotlin Multiplatform to share core logic across Android and Desktop (Windows, macOS, Linux) while maintaining platform-specific optimizations where they matter most.

### 🏗 Architecture: Clean & Modular
The project strictly follows **Clean Architecture** principles and the **MVVM (Model-View-ViewModel)** pattern. This ensures that the business logic is decoupled from the UI and data sources, making the app highly maintainable and testable.

#### The Three Layers:
1.  **Domain Layer (`core:domain`)**:
    *   **Entities**: Business objects (e.g., `SongEntity`, `AlbumEntity`).
    *   **Repositories (Interfaces)**: Defines the "what" but not the "how" of data fetching.
    *   **Use Cases**: Not explicitly used as separate classes in all parts, but the logic is often encapsulated within ViewModels or Repository implementations.
2.  **Data Layer (`core:data`, `core:service`)**:
    *   **Repository Implementations**: Concrete classes that decide whether to fetch data from the network, database, or cache.
    *   *Data Sources**:
        *   **SQLDelight**: Used for the shared local database.
        *   **DataStore**: For persistent settings.
        *   **Ktor**: The core HTTP engine for all network requests.
3.  **UI Layer (`composeApp`)**:
    *   **Compose Multiplatform**: Shared UI code for Android and Desktop.
    *   **ViewModels**: Managed via `androidx.lifecycle.ViewModel` (shared) and injected using **Koin**.

### 🧩 Module Breakdown

The project is highly modularized, with many core modules residing in git submodules (`core` and `MediaServiceCore`).

| Module | Location | Description |
| :--- | :--- | :--- |
| `:composeApp` | Main Repo | Shared UI code, ViewModels, and App entry point. |
| `:androidApp` | Main Repo | Android-specific initialization and platform-specific resources. |
| `:core:common` | Submodule `core` | Shared constants, configuration, and base classes. |
| `:core:domain` | Submodule `core` | Core business logic, interfaces, and shared entities. |
| `:core:data` | Submodule `core` | Repository implementations and shared data logic. |
| `:core:service:kotlinYtmusicScraper` | Submodule `core` | The engine that scrapes and interacts with YouTube Music. |
| `:core:service:aiService` | Submodule `core` | Integration with OpenAI/Gemini for AI lyrics translation. |
| `:core:service:lyricsService` | Submodule `core` | Clients for SimpMusic Lyrics API and LRCLIB. |
| `:core:service:spotify` | Submodule `core` | Spotify Web API client for Canvas and Lyrics. |
| `:core:media:media3` | Submodule `core` | Android-specific player implementation using Media3/ExoPlayer. |
| `:core:media:media-jvm` | Submodule `core` | Desktop-specific player implementation using GStreamer. |
| `:MediaServiceCore:youtubeapi` | Submodule `MediaServiceCore` | Low-level InnerTube API interaction (shared with SmartTube). |

---

## 2. Deep Dive: Data Layer & APIs

SimpMusic relies on several external data sources to provide a rich music experience. The core of this is the YouTube Music interaction.

### 🎥 YouTube Music Scraper (`kotlinYtmusicScraper`)
The scraper is the heart of the app. It doesn't use official public APIs but instead interacts with **InnerTube**, YouTube's internal API.

-   **Client Spoofing**: To get the best data, the scraper spoofs various clients like `IOS`, `TVHTML5`, and `WEB_REMIX`. Each client has different characteristics (e.g., some provide better metadata, others are less restrictive).
-   **Authentication**: It implements `SAPISIDHASH` (a combination of a timestamp, `SAPISID` cookie, and a SHA-1 hash) to perform authenticated requests. This allows users to access their private playlists and history.
-   **Bot Detection (poToken)**: YouTube has rigorous bot detection. SimpMusic handles this by generating a `poToken` (Proof of Origin) through a challenge-response mechanism, ensuring that stream requests aren't blocked.
-   **Stream Extraction**: It uses a custom extractor that leverages techniques from projects like `SmartTube` and `NewPipe`. It also optionally uses `yt-dlp` on Desktop for higher quality or more reliable extraction.

### 📜 The Lyrics Ecosystem
SimpMusic features one of the most advanced lyrics systems in any open-source player:
1.  **SimpMusic Lyrics API**: A custom community-driven API for high-quality synced lyrics.
2.  **LRCLIB**: A fallback for synchronized lyrics.
3.  **Spotify**: Fetches synced lyrics and **Spotify Canvas** (the looping videos in the background) using a personal or client token.
4.  **YouTube Transcript**: Scrapes captions directly from the YouTube video.
5.  **AI Translation (`AiService`)**: If lyrics are in a foreign language, the app can use OpenAI (GPT-4o) or Google Gemini (Gemini 2.0 Flash) to translate them in real-time while preserving the synchronization timestamps.

### 🛠 Third-Party Integrations
-   **SponsorBlock**: Automatically skips non-music segments (sponsors, intros, outros) in YouTube videos using a crowd-sourced database.
-   **ReturnYouTubeDislike**: Fetches dislike counts, which are officially hidden by YouTube, providing better context for video quality.
-   **Discord Rich Presence**: (Desktop only) Shows what you're listening to on your Discord profile.

---

## 3. Deep Dive: Media & Playback

Handling media playback consistently across Android and Desktop is one of the most challenging parts of the project. This is achieved through a robust abstraction layer.

### 🎭 The Abstraction Layer
The domain layer defines `MediaPlayerHandler` and `MediaPlayerInterface`.
-   **`MediaPlayerHandler`**: High-level controller that manages the queue, state (shuffling, repeating), and communicates with the UI ViewModels.
-   **`MediaPlayerInterface`**: A low-level interface that abstracts the actual player engine.

### 🤖 Android Implementation (`media3`)
On Android, the app uses **Jetpack Media3** (the successor to ExoPlayer).
-   **`SimpleMediaService`**: A `MediaLibraryService` that allows playback to continue in the background. It manages the notification and the `MediaSession`.
-   **Loudness Enhancement**: Integrated `LoudnessEnhancer` (audio effect) is used to normalize volume across different tracks based on metadata.
-   **SponsorBlock Integration**: The handler monitors the current playback position and compares it against known sponsor segments, automatically seeking past them if enabled.

### 💻 Desktop Implementation (`media-jvm`)
On Desktop, where Media3 isn't available, the app uses **GStreamer** via JNA (Java Native Access).
-   **Custom State Machine**: `GstreamerPlayerAdapter` implements a complete state machine (`IDLE`, `PREPARING`, `READY`, `PLAYING`, `PAUSED`, `ENDED`, `ERROR`) to mimic ExoPlayer's behavior.
-   **Precaching System**: To ensure gapless playback and smooth transitions, the Desktop implementation has a background precaching system that prepares the next track in the queue before the current one finishes.
-   **Hardware Acceleration**: GStreamer is configured to use native hardware decoders (VAAPI, DXVA2, or VideoToolbox depending on the OS) for efficient playback.

---

## 4. Deep Dive: UI & State Management

SimpMusic's UI is built entirely with **Compose Multiplatform**, allowing for 95% code sharing between Android and Desktop.

### 🎨 The UI Layer
-   **Adaptive Design**: The app uses `WindowSizeClass` to adapt its layout between mobile and tablet/desktop modes (e.g., switching from a bottom navigation bar to a navigation rail).
-   **Haze (Blur Effects)**: The app uses the `Haze` library to create modern, translucent UI elements like the "Liquid Glass" bottom bar and blurred player backgrounds.
-   **Navigation**: Powered by `androidx-navigation`, the app handles complex navigation graphs, including deep links for YouTube URLs (`youtube.com/watch?v=...`, `music.youtube.com/playlist?list=...`).

### 🧠 State Management: `SharedViewModel`
The `SharedViewModel` is the "brain" of the UI layer. It:
-   Collects states from the `MediaPlayerHandler`.
-   Triggers lyrics and canvas fetching when the track changes.
-   Handles UI events (play/pause, skip, like).
-   Manages global states like sleep timers and update notifications.
-   Provides data to the `NowPlayingScreen`, which is the most complex screen in the app.

### 💉 Dependency Injection (Koin)
The project uses **Koin** for dependency injection. It's configured to handle multiplatform injections, providing platform-specific implementations (like the `MediaPlayerInterface`) while keeping the common logic clean.

---

## 5. Development & Build Guide

Want to build SimpMusic yourself? Follow these steps!

### 📋 Prerequisites
-   **JDK 17 or higher** (Amazon Corretto or zulu is recommended).
-   **Android Studio** (Koala or later) for Android development.
-   **IntelliJ IDEA** (2024.1 or later) for the best Desktop development experience.
-   **For Desktop playback**:
    -   **GStreamer**: Must be installed on your system.
    -   **Yt-dlp**: Recommended for high-quality streaming URLs.

### 📥 Cloning the Project
Since the project uses submodules, a simple clone isn't enough:
```bash
git clone --recursive https://github.com/maxrave-dev/SimpMusic.git
# Or if already cloned:
git submodule update --init --recursive
```

### 🔨 Building
#### Android
Use the provided `build_and_sign_apk.sh` script or run:
```bash
./gradlew :androidApp:assembleRelease
```

#### Desktop
To run the desktop app in development mode:
```bash
./gradlew :composeApp:run
```
To package the app for your current OS:
```bash
./gradlew :composeApp:package
# For specific formats: packageMsi (Win), packageDmg (macOS), packageDeb (Linux)
```

---

## 6. Future Improvements & Suggestions

SimpMusic is an ongoing project with a lot of potential for growth. Here are some areas where you can contribute:

### 🍏 Complete iOS Support
The project structure already has `iosMain` and `iosApp` (in some versions), but the data layer implementations for `MediaPlayerHandler` and others are currently marked as `TODO`. Implementing a native iOS player using `AVPlayer` would be a massive milestone.

### ⚡ Performance Optimizations
-   **Blur Effects**: The `Haze` library can be taxing on older Android devices. Implementing a "Low Power Mode" that disables real-time blurs would improve accessibility.
-   **Startup Time**: Further optimizing the `Ytmusic` scraper's initialization could lead to faster app launches.

### 💾 Improved Offline Mode
While caching is supported, a more robust "Download Manager" that works consistently across Desktop and Android would be beneficial. This includes better management of concurrent downloads and metadata tagging of downloaded files.

### 🧪 Testing Coverage
Increasing the unit test coverage for the `kotlinYtmusicScraper` and the `domain` logic would make the app more stable and easier to maintain as YouTube's internal APIs evolve.

### 🌐 Unified Lyrics Editor
Adding a way for users to directly contribute or fix lyrics within the app and sync them back to the SimpMusic Lyrics API would strengthen the community database.

---
