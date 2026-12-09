<div align="center">

<img src="app/src/main/res/drawable-nodpi/pirachest_logo.png" width="110" alt="PiraChest logo"/>

# PiraChest for Android

**Anime, Movies, TV Shows and YouTube in one app.**

[![Release](https://img.shields.io/github/v/release/PorkSandwitch/PiraChest-Android?style=for-the-badge&color=B48CFF&label=Latest)](https://github.com/PorkSandwitch/PiraChest-Android/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](#install)
[![Stars](https://img.shields.io/github/stars/PorkSandwitch/PiraChest-Android?style=for-the-badge&color=FFB300)](https://github.com/PorkSandwitch/PiraChest-Android/stargazers)
[![License](https://img.shields.io/badge/License-PolyForm%20NC-orange?style=for-the-badge)](#license)

<br/>

<a href="https://github.com/PorkSandwitch/PiraChest-Android/releases/latest"><img src="https://img.shields.io/badge/%E2%AC%87%20%20Download%20APK-B48CFF?style=for-the-badge&labelColor=1a1a2e" height="44" alt="Download APK"/></a>
&nbsp;
<a href="https://t.me/pirachestandroid"><img src="https://img.shields.io/badge/Join%20on%20Telegram-26A5E4?style=for-the-badge&logo=telegram&logoColor=white" height="44" alt="Join on Telegram"/></a>

<br/>

[Features](#features) · [Screenshots](#screenshots) · [Build from source](#build-from-source) · [Install](#install) · [Community](#community) · [Report a bug](https://github.com/PorkSandwitch/PiraChest-Android/issues)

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

<table>
<tr>
<td width="33%" valign="top">

### 🎌 Anime
Browse the AniList catalogue, pick episodes and providers, and watch in the built-in player.

- Episode browsing and server selection
- Fullscreen and screen rotation
- Episode downloads where a source allows it

</td>
<td width="33%" valign="top">

### 🎬 Movies and TV
Trending, popular and top-rated titles from TMDB, with search and one-tap watching.

- Hosted players inside the app
- Per-episode watched tracking
- Continue and automatic next season

</td>
<td width="33%" valign="top">

### ▶️ YouTube
Paste a link and download exactly what you want.

- Video and audio downloads
- Format and quality selection
- Details and thumbnail preview

</td>
</tr>
</table>

### Everything else

| | |
|---|---|
| ⏯️ **Recently Watched** | Resume movies, shows and anime from Home or from each tab. |
| 📥 **Download manager** | Live queue with progress, full history and local playback. |
| 🖼️ **Picture-in-picture** | Keep watching while you use other apps. |
| 🎨 **Make it yours** | Light and dark themes, plus a bottom bar you can rearrange. |
| 🔄 **Built-in updates** | A banner on launch checks GitHub Releases. Choose **Update now** or **Later**. |
| 👋 **Quick tour** | A short first-launch walkthrough, shown once. |

> [!NOTE]
> Movies and TV Shows are streaming only. Downloads are not available for them.

## Install

1. Open the [latest release](https://github.com/PorkSandwitch/PiraChest-Android/releases/latest).
2. Download `PiraChest-v0.2.0.apk`.
3. Open it on your phone. Android may ask you to allow installs from your browser or file manager.

Requires Android 8.0 (API 26) or newer. Updating from an earlier version keeps your data.

> [!IMPORTANT]
> **Coming from v0.1.0?** Install this APK manually once. From 0.2.0 onward, the app updates itself.

## How it works

- **yt-dlp** extracts YouTube links and handles media downloads.
- **FFmpeg** is bundled for media processing and format handling.
- **Anime and movie sources** come from third-party providers inside the app. Availability depends on those websites and can change without notice.

## Built with

<table>
<tr>
<td><b>App</b></td>
<td>
<img src="https://img.shields.io/badge/Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin"/>
<img src="https://img.shields.io/badge/Jetpack%20Compose-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose"/>
<img src="https://img.shields.io/badge/Material%203-757575?style=flat-square&logo=materialdesign&logoColor=white" alt="Material 3"/>
<img src="https://img.shields.io/badge/Coil-2B2B2B?style=flat-square" alt="Coil"/>
</td>
</tr>
<tr>
<td><b>Playback</b></td>
<td>
<img src="https://img.shields.io/badge/AndroidX%20Media3-3DDC84?style=flat-square&logo=android&logoColor=white" alt="AndroidX Media3"/>
<img src="https://img.shields.io/badge/ExoPlayer%20%2B%20HLS-3DDC84?style=flat-square&logo=android&logoColor=white" alt="ExoPlayer and HLS"/>
<img src="https://img.shields.io/badge/WebView-4285F4?style=flat-square&logo=googlechrome&logoColor=white" alt="WebView"/>
</td>
</tr>
<tr>
<td><b>Networking</b></td>
<td>
<img src="https://img.shields.io/badge/OkHttp-3E6B8A?style=flat-square" alt="OkHttp"/>
<img src="https://img.shields.io/badge/Jsoup-F7A41D?style=flat-square" alt="Jsoup"/>
<img src="https://img.shields.io/badge/Kotlin%20Coroutines-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin Coroutines"/>
</td>
</tr>
<tr>
<td><b>Media tools</b></td>
<td>
<img src="https://img.shields.io/badge/yt--dlp-FF0000?style=flat-square&logo=youtube&logoColor=white" alt="yt-dlp"/>
<img src="https://img.shields.io/badge/FFmpeg-007808?style=flat-square&logo=ffmpeg&logoColor=white" alt="FFmpeg"/>
</td>
</tr>
<tr>
<td><b>Data</b></td>
<td>
<img src="https://img.shields.io/badge/AniList-02A9FF?style=flat-square&logo=anilist&logoColor=white" alt="AniList"/>
<img src="https://img.shields.io/badge/TMDB-01B4E4?style=flat-square&logo=themoviedatabase&logoColor=white" alt="TMDB"/>
</td>
</tr>
</table>

## Build from source

**You need:** Android Studio, JDK 17, Android SDK Platform 36, and a device or emulator on API 26 or newer.

```bash
git clone https://github.com/PorkSandwitch/PiraChest-Android.git
```

1. Open the project in Android Studio and set the Gradle JDK to 17.
2. Install SDK Platform 36 if prompted, then sync Gradle.
3. Run the `app` configuration.

Android Studio creates `local.properties` for your SDK path. Do not commit it.

## Community

<div align="center">

<a href="https://t.me/pirachestandroid"><img src="https://img.shields.io/badge/Join%20the%20PiraChest%20Telegram-26A5E4?style=for-the-badge&logo=telegram&logoColor=white" height="48" alt="Join the PiraChest Telegram"/></a>

**Join the Telegram channel for:**

📢 **Update announcements** &nbsp;·&nbsp; 🐞 **Bug reports and fixes** &nbsp;·&nbsp; 💡 **Feature requests** &nbsp;·&nbsp; 🆘 **Help from other users**

<sub>New versions are announced there first. You can also report bugs on [GitHub](https://github.com/PorkSandwitch/PiraChest-Android/issues).</sub>

</div>

## Project status

Version **0.2.0**. This is an early release, so some features may be incomplete, and changes to third-party providers can affect streams and downloads.

Found a bug? Tell us on [Telegram](https://t.me/pirachestandroid) or [open an issue](https://github.com/PorkSandwitch/PiraChest-Android/issues) with your device model, Android version, steps to reproduce, and any error message. Please don't post passwords or account tokens.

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
