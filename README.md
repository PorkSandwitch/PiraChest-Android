<div align="center">

<img src="app/src/main/res/drawable-nodpi/pirachest_logo.png" width="110" alt="PiraChest logo"/>

# PiraChest for Android

**Anime, Movies, TV Shows and YouTube in one app.**

[![Release](https://img.shields.io/github/v/release/PorkSandwitch/PiraChest-Android?style=for-the-badge&color=B48CFF&label=Latest)](https://github.com/PorkSandwitch/PiraChest-Android/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/PorkSandwitch/PiraChest-Android/total?style=for-the-badge&color=7F52FF)](https://github.com/PorkSandwitch/PiraChest-Android/releases)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#install)
[![Kotlin](https://img.shields.io/badge/Kotlin-100%25-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](#built-with)
[![License](https://img.shields.io/badge/License-PolyForm%20NC-orange?style=for-the-badge)](#license)

[**Download**](https://github.com/PorkSandwitch/PiraChest-Android/releases/latest) · [Features](#features) · [Screenshots](#screenshots) · [Build from source](#build-from-source) · [Report a bug](https://github.com/PorkSandwitch/PiraChest-Android/issues)

</div>

---

An Android adaptation of [PiraChest](https://github.com/TheJustRun/PiraChest). It is a separate project, not the original desktop application and not an official release from the upstream maintainer.

> [!WARNING]
> **AI-assisted development:** free AI models and tools helped debug, refactor and improve parts of the code. Their suggestions were reviewed and tested, but can still be wrong. This is an early release, so please report bugs with clear reproduction steps.

## Screenshots

<p align="center">
  <img src="screenshots/s1.jpg" width="32%" alt="Home"/>
  <img src="screenshots/s3.jpg" width="32%" alt="YouTube"/>
  <img src="screenshots/s4.jpg" width="32%" alt="Settings"/>
</p>

## Features

| | |
|---|---|
| **Anime** | Catalogue from AniList, episode browsing, provider selection, built-in player, and episode downloads when a compatible source is available. |
| **Movies and TV Shows** | Trending, popular and top-rated titles from TMDB with search. Watch through hosted players inside the app, with per-episode tracking, Continue, and automatic next season. |
| **YouTube** | Paste a link to see video details and thumbnails, pick a format and quality, and download video or audio. |
| **Downloads** | Queue with progress, history, and local playback with picture-in-picture. |
| **Recently Watched** | Pick up where you left off from Home or from each tab. |
| **Customisable** | Light and dark themes, a bottom bar you can rearrange, and a quick tour on first launch. |
| **Auto updates** | A banner on launch checks GitHub Releases. Choose **Update now** or **Later**. |

Movies and TV Shows are streaming only. Downloads are not available for them.

## Install

1. Open the [latest release](https://github.com/PorkSandwitch/PiraChest-Android/releases/latest).
2. Download `PiraChest-v0.2.0.apk`.
3. Open it on your phone. Android may ask you to allow installs from your browser or file manager.

Requires Android 8.0 (API 26) or newer. Updating from an earlier version keeps your data.

## How it works

- **yt-dlp** extracts YouTube links and handles media downloads.
- **FFmpeg** is bundled for media processing and format handling.
- **Anime and movie sources** come from third-party providers inside the app. Availability depends on those websites and can change without notice.

## Built with

Kotlin · Jetpack Compose · Material 3 · AndroidX Media3 · OkHttp · Jsoup · yt-dlp · FFmpeg · AniList API · TMDB

## Build from source

**You need:** Android Studio, JDK 17, Android SDK Platform 36, and a device or emulator on API 26 or newer.

```bash
git clone https://github.com/PorkSandwitch/PiraChest-Android.git
```

1. Open the project in Android Studio and set the Gradle JDK to 17.
2. Install SDK Platform 36 if prompted, then sync Gradle.
3. Run the `app` configuration.

Android Studio creates `local.properties` for your SDK path. Do not commit it.

## Project status

Version **0.2.0**. This is an early release, so some features may be incomplete, and changes to third-party providers can affect streams and downloads.

Found a bug? [Open an issue](https://github.com/PorkSandwitch/PiraChest-Android/issues) with your device model, Android version, steps to reproduce, and any error message. Please don't post passwords or account tokens.

## Content disclaimer

> [!CAUTION]
> **PiraChest does not host any files or media.**
>
> - It does not upload, store or keep its own collection of videos, anime episodes or other media.
> - It only works with information and sources provided by third-party websites and services.
> - You are responsible for making sure your use of the app follows copyright law, website terms and your local rules.

## Credits

- [TheJustRun/PiraChest](https://github.com/TheJustRun/PiraChest), the original project this is based on
- [yt-dlp](https://github.com/yt-dlp/yt-dlp) and [FFmpeg](https://ffmpeg.org/)
- [AniList](https://anilist.co/) and [TMDB](https://www.themoviedb.org/) for catalogue data
- The developers and maintainers of the libraries used here

Android-specific issues belong in this repository. Issues with the original desktop app should go to the [upstream repository](https://github.com/TheJustRun/PiraChest).

## License

Based on the upstream PiraChest project, which uses the [PolyForm Noncommercial License 1.0.0](https://polyformproject.org/licenses/noncommercial/1.0.0/). This project uses the same license for portions derived from or covered by the upstream project. The license is noncommercial, so please read it before using, modifying or redistributing. Third-party libraries keep their own licenses.
