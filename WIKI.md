# SimpMusic Developer Wiki

Welcome to the comprehensive developer wiki for **SimpMusic**. This document provides a deep dive into the codebase, architecture, and inner workings of the application. It is designed to help new contributors understand how the app works and how to recreate or extend it.

## 1. Introduction

SimpMusic is a Free and Open Source Software (FOSS) YouTube Music client for Android and Desktop. It leverages **Kotlin Multiplatform (KMP)** and **Compose Multiplatform** to share code between platforms while providing a native-like experience.

Key features include:
-   Background playback
-   Ad-free experience
-   SponsorBlock integration
-   Return YouTube Dislike integration
-   Lyrics support (synced)
-   Offline playback (downloading)

## 2. Architecture

The project follows **Clean Architecture** principles and the **MVVM (Model-View-ViewModel)** design pattern. This ensures separation of concerns, testability, and maintainability.

### Layers

1.  **Presentation Layer (UI)**:
    -   Implemented using **Compose Multiplatform**.
    -   Located in `composeApp` (shared UI) and `androidApp` (Android-specific setup).
    -   **ViewModels** (using Koin for injection) mediate between the UI and the Domain layer.

2.  **Domain Layer**:
    -   Contains business logic, entities, and interface definitions.
    -   Pure Kotlin code, platform-agnostic (mostly).
    -   Located in `core/domain`.

3.  **Data Layer**:
    -   Handles data retrieval from APIs (YouTube Music, Spotify, etc.) and local storage (Room database, DataStore).
    -   Implements repositories defined in the Domain layer.
    -   Located in `core/data` and various service modules (`kotlinYtmusicScraper`, etc.).

## 3. Project Structure

The project is modularized to promote separation of concerns and build speed.

### Root Modules

-   **`androidApp`**: The Android application entry point. Contains `MainActivity`, `SimpMusicApplication`, and Android-specific configurations.
-   **`composeApp`**: The heart of the UI. Contains shared Compose code, screens, navigation graphs, and view models.
-   **`MediaServiceCore`**: A collection of modules related to media handling and external APIs.
    -   `mediaserviceinterfaces`: Interfaces for media services.
    -   `youtubeapi`: Likely legacy or specific YouTube API handling.
    -   `googleapi`: Google-related API handling.
-   **`core`**: The core application logic.
    -   `common`: Shared constants, extension functions, and utilities.
    -   `data`: Repositories, database (Room), and data sources.
    -   `domain`: Use cases, domain models, and repository interfaces.
    -   `media`: Media playback implementations.
        -   `media3`: Android implementation using Jetpack Media3 (ExoPlayer).
        -   `media-jvm`: Desktop implementation (likely using GStreamer/VLC).
    -   `service`: Integration with external services.
        -   `kotlinYtmusicScraper`: The core scraping engine for YouTube Music.
        -   `lyricsService`: Fetches lyrics.
        -   `spotify`: Spotify integration (Canvas, etc.).
        -   `aiService`: AI features.
        -   `ktorExt`: Extensions for Ktor networking.

### Shared Modules
-   **`common`**: Code shared across all modules.

## 4. Tech Stack

SimpMusic uses a modern stack centered around Kotlin.

### Core
-   **Language**: Kotlin 2.0+
-   **Multiplatform**: Kotlin Multiplatform (Android, JVM/Desktop).

### UI
-   **Framework**: Jetpack Compose (Android) / Compose Multiplatform (Desktop).
-   **Navigation**: Jetpack Navigation for Compose.
-   **Image Loading**: Coil 3.
-   **Theming**: Material3.

### Data & Networking
-   **Networking**: Ktor 3 (Multiplatform HTTP client).
-   **Serialization**: Kotlinx Serialization.
-   **Database**: Room (Android) / SQLite (via Room/SQLDelight patterns).
-   **Dependency Injection**: Koin.
-   **Scraping**: Custom scraper (`kotlinYtmusicScraper`), `NewPipeExtractor`, `KSoup`.

### Media
-   **Android**: Jetpack Media3 (ExoPlayer).
-   **Desktop**: GStreamer (via `gst1-java-core`).

### Other
-   **Crash Reporting**: Sentry.
-   **Logging**: Kermit, SLF4J.
-   **Concurrency**: Kotlin Coroutines & Flow.


## 5. Core Components Deep Dive

### 5.1 UI Layer (Compose Multiplatform)

The UI is built primarily in the `composeApp` module, maximizing code sharing between Android and Desktop.

-   **Entry Point**: `App.kt` is the main Composable entry point. It sets up the `Scaffold`, `AppBottomNavigationBar`, `AppNavigationRail` (for tablets/desktop), and the `AppNavigationGraph`.
-   **Navigation**: The app uses Jetpack Navigation Compose. The graph is defined in `ui/navigation/graph/AppNavigationGraph.kt`. Destinations are type-safe objects (e.g., `HomeDestination`, `PlayerDestination`).
-   **Screens**:
    -   `HomeScreen`: Displays recommendations, charts, etc.
    -   `NowPlayingScreen`: The full-screen player UI.
    -   `MiniPlayer`: The persistent player bar at the bottom.
    -   `LibraryScreen`: User's playlists, songs, albums.
-   **Adaptive Layout**: The app adapts to different screen sizes (Mobile vs Tablet/Desktop) using `currentWindowAdaptiveInfo()`. It switches between a Bottom Bar and a Navigation Rail accordingly.
-   **Global State**: `SharedViewModel` holds global states like `nowPlayingState`, `sleepTimerState`, and intent handling.

### 5.2 Data Layer (Scraping & APIs)

SimpMusic does not use the official YouTube Music API (which requires an API key and has quotas). Instead, it uses a custom scraper and internal APIs.

#### `kotlinYtmusicScraper` Module
This is the workhorse for fetching data.
-   **`Ytmusic` Class**: The main entry point. It mimics a browser or mobile client to communicate with `https://music.youtube.com/youtubei/v1/`.
-   **Internal Clients**: It supports simulating different clients:
    -   `WEB_REMIX` (Web browser)
    -   `IOS` (iOS App)
    -   `TVHTML5` (Smart TV)
-   **Authentication**: It handles cookies (passed via headers) and generates the required `SAPISIDHASH` authorization header for authenticated requests.
-   **Extraction**:
    -   It uses `Extractor` class to integrate with `NewPipeExtractor` and `yt-dlp`.
    -   This is crucial for getting the actual audio stream URLs (adaptive formats, different bitrates).
-   **Key Methods**:
    -   `search()`: Performs search queries.
    -   `browse()`: Fetches home page, artist pages, albums (using `browseId`).
    -   `player()`: Fetches playback metadata (next track, related tracks).
    -   `getQueue()`: Gets the playing queue.

### 5.3 Media Playback (The Engine)

The playback logic is platform-specific but abstracted via common interfaces.

#### Android Implementation (`media3` module)
-   **`SimpleMediaService`**: This service extends `MediaLibraryService` from Jetpack Media3. It runs in the background and survives app destruction (to a degree).
    -   **Injection**: Uses Koin to inject `ExoPlayer` and `MediaPlayerHandler`.
    -   **Notification**: Manages the media notification using `PlayerNotificationManager`.
    -   **Session**: Maintains a `MediaLibrarySession` which allows external controllers (like Bluetooth headsets, Android Auto) to control playback.
-   **`ExoPlayer`**: The underlying player. It is configured to handle various audio formats and streaming protocols.
-   **`MediaPlayerHandler`**: Acts as a bridge between the UI/ViewModel and the Service/Player. It handles commands like play, pause, skip, and seek.

#### Playback Flow
1.  **User Action**: User clicks a song in the UI.
2.  **ViewModel**: `SharedViewModel` calls `loadSharedMediaItem(videoId)`.
3.  **Data Fetch**: `Ytmusic` fetches the stream URL (using `yt-dlp` or internal API).
4.  **Media Item**: A `MediaItem` is created and passed to the `MediaController` (which talks to `SimpleMediaService`).
5.  **Service**: `SimpleMediaService` tells `ExoPlayer` to prepare and play the source.

## 6. Key Features Implementation

### Search & Browse
-   **Search**: Sends a request to the `search` endpoint. The response is parsed into lists of Songs, Albums, Videos, and Artists.
-   **Home**: Fetches the `browse` endpoint with specific parameters to get the "Home" feed.

### Lyrics
-   Lyrics are fetched from multiple sources:
    -   **SimpMusic Lyrics**: A custom service.
    -   **LRCLIB**: An open-source lyrics database.
    -   **Spotify**: Requires user login.
    -   **YouTube Transcript**: Fallback.
-   The app tries to match the song duration and title to find the best synced lyrics.

### SponsorBlock
-   The app queries the SponsorBlock API with the video ID.
-   It receives a list of segments to skip (Intro, Outro, Sponsor, etc.).
-   During playback, the player monitors the current position and automatically seeks past these segments if enabled.

### Downloading (Offline)
-   Implemented in `Ytmusic.download()`.
-   It streams the file to the local file system.
-   For video downloads (if supported), it merges audio and video streams using FFmpeg (via `ffmpeg-kit-audio`).


## 7. Setup & Build Guide

### Prerequisites
-   **JDK 17+**: Required for building Kotlin Multiplatform projects.
-   **Android Studio**: Latest Koala or Ladybug version recommended (with KMP support).
-   **Xcode** (Optional): For building the iOS/macOS parts (if applicable).
-   **Git**: Version control.

### Steps to Build

1.  **Clone the Repository**:
    ```bash
    git clone https://github.com/maxrave-dev/SimpMusic.git
    cd SimpMusic
    ```

2.  **Initialize Submodules** (Important):
    The project relies on submodules for `MediaServiceCore` and others.
    ```bash
    git submodule update --init --recursive
    ```

3.  **Open in Android Studio**:
    -   Select "Open" and choose the `SimpMusic` folder.
    -   Wait for Gradle Sync to complete. This might take a while as it downloads dependencies and configures the KMP targets.

4.  **Configuration**:
    -   Check `gradle/libs.versions.toml` for dependency versions.
    -   Ensure you have the Android SDK 34+ installed.

5.  **Run the Android App**:
    -   Select the `androidApp` configuration.
    -   Choose a connected device or emulator.
    -   Click "Run".

6.  **Run the Desktop App**:
    -   Open the Gradle tool window.
    -   Navigate to `composeApp > Tasks > application > run`.
    -   Double-click `run` to launch the desktop version.

### Troubleshooting
-   **Gradle Sync Failures**: Often due to network issues or missing SDK components. Check the build logs.
-   **Missing Files**: Ensure you ran the git submodule command. `kotlinYtmusicScraper` is likely in a submodule or a separate directory structure that needs to be present.

## 8. Suggestions for Improvement

Based on the deep dive into the codebase, here are several suggestions to improve the application's quality, performance, and maintainability.

### 8.1 Architecture & Code Quality

1.  **Dependency Injection Standardization**:
    -   The project currently uses Koin. Ensure that module loading is consistent. In `MainActivity.kt`, there is manual unloading/reloading of modules (`unloadKoinModules(viewModelModule)`). This is a code smell and suggests potential state leaks or incorrect scoping.
    -   **Suggestion**: Refactor ViewModels to not hold onto Activity/Context references directly or reset state properly instead of reloading the DI module.

2.  **Error Handling**:
    -   The `Ytmusic` scraper uses `runCatching` in some places but propagates generic exceptions in others.
    -   **Suggestion**: Introduce a `Result<T>` wrapper or a sealed class hierarchy (e.g., `NetworkError`, `ParseError`) for domain-layer return types to handle errors more gracefully in the UI.

3.  **Hardcoded Strings & Constants**:
    -   Some URLs and keys (like `poTokenChallengeRequestKey`) are hardcoded in the source.
    -   **Suggestion**: Move these to `BuildConfig` or a secure configuration file to allow for easier updates without changing code.

### 8.2 Performance

1.  **Image Loading**:
    -   Coil is used efficiently, but list scrolling performance can often be improved.
    -   **Suggestion**: Ensure `AsyncImage` calls use proper `contentScale` and fixed sizes where possible to avoid layout thrashing. Verify that the disk cache size in `SimpMusicApplication.kt` (512MB) is optimal for the target devices.

2.  **Database Optimization**:
    -   Room is used. Ensure that complex queries (like search or filtering large playlists) are indexed properly.
    -   **Suggestion**: Run database inspection and check query plans for the Library screen.

### 8.3 Features

1.  **Testing**:
    -   The test coverage appears low for the UI layer.
    -   **Suggestion**: Add more UI tests using Compose Test Rule to verify critical flows (Play, Pause, Navigate). Add Unit tests for the `Ytmusic` scraper to ensure it handles API changes gracefully.

2.  **Modularization**:
    -   The `androidApp` module contains a mix of UI setup and Service logic.
    -   **Suggestion**: Move `SimpleMediaService` and related handler logic into a pure Android Library module that doesn't depend on the UI. This would make the "Core" truly separate from the "App".

3.  **Scraper Robustness**:
    -   YouTube Music APIs change frequently.
    -   **Suggestion**: Implement a remote config mechanism (e.g., Firebase Remote Config or a simple JSON on GitHub) to update the `clientVersion` or user-agent strings dynamically without releasing a new app version.
