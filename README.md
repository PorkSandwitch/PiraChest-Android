<<<<<<< Updated upstream
![PiraChest Banner](https://github.com/user-attachments/assets/9ec37694-bbe5-410c-80bb-191f57f63eb1)
=======
# PiraChest for Android

An Android adaptation of PiraChest, focused on **Anime, Movies, TV Shows and YouTube**.

> [!WARNING]
> **AI-assisted development:** Free AI models and tools were used during development to help debug, refactor, and improve parts of the code. Their suggestions were reviewed and tested, but they can still be wrong. This is an early release, so please report bugs with clear reproduction steps.

This project is based on [TheJustRun/PiraChest](https://github.com/TheJustRun/PiraChest). It is a separate Android adaptation, not the original desktop application or an official release from the upstream maintainer.

---

## Features

### Anime
- Anime discovery and catalogue information from AniList.
- Episode browsing and provider selection.
- Built-in video playback.
- Fullscreen playback and screen rotation.
- Episode downloads when a compatible source is available.

### Movies and TV shows
- Browse trending, popular and top-rated titles from TMDB, and search.
- Watch through hosted embedded players inside the app.
- **Recently Watched** rows on Home and in each tab to pick up where you left off.
- Per-episode watched tracking for TV shows, with "Continue" and automatic next-season handling.

### YouTube
- YouTube video link fetching.
- Video and audio downloads.
- Available format and quality selection.
- Video information and thumbnail previews.
- yt-dlp integration for media extraction.

### Other features
- Download queue with progress information.
- Download history.
- Local media playback.
- FFmpeg integration for media processing.
- Update banner on app start (checks GitHub Releases; choose **Update now** or **Later**).
- App appearance and playback settings.
- Dark theme support.

---

## Screenshots
>>>>>>> Stashed changes

<p align="center">
  <a href="https://justrun.is-a.dev/pirachest/"><img src="https://cdn.jsdelivr.net/gh/JMcrafter26/badges@main/src/assets/documentation/website/cozy.svg" alt="Website"></a>
  <a href="https://discord.gg/kkPbmpgMTF"><img src="https://cdn.jsdelivr.net/gh/JMcrafter26/badges@main/src/assets/social/discord-plural/cozy.svg" alt="Discord"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/github/v/release/TheJustRun/PiraChest?label=Stable" alt="Stable Release">
  <img src="https://img.shields.io/github/v/release/TheJustRun/PiraChest?include_prereleases&label=Canary" alt="Canary Release">
  <img src="https://img.shields.io/github/downloads/TheJustRun/PiraChest/total?label=Downloads" alt="Total Downloads">
  <img src="https://img.shields.io/github/stars/TheJustRun/PiraChest?label=Stars" alt="Stars">
  <img src="https://img.shields.io/github/issues/TheJustRun/PiraChest?label=Issues" alt="Issues">
  <img src="https://img.shields.io/badge/Status-Stable-green" alt="Stable">
  <img src="https://img.shields.io/badge/Platform-Windows%20%7C%20Linux%20%7C%20macOS-blue" alt="Windows, Linux and macOS">
  <img src="https://img.shields.io/badge/License-PolyForm%20Noncommercial-lightgrey" alt="License">
</p>

**PiraChest is an all-in-one app for Windows, Linux and macOS: games, ROMs, music, anime, manga, movies, TV, downloads, torrents, and a whole lot of customization.**

The idea is simple: stop jumping between a million different apps and websites when you can have the stuff you actually use in one place.

<<<<<<< Updated upstream
And yes, you can customize the hell out of it.

<img src="https://cdn.jsdelivr.net/gh/JMcrafter26/badges@main/src/assets/built-with/python/cozy.svg" alt="madewithpython">
=======
PiraChest for Android currently focuses on these supported areas:

- **Anime** — browse catalogue information, view episodes, choose available providers, watch streams, and download episodes when a compatible source is available.
- **Movies and TV shows** — browse and stream through hosted players. Downloads are not available for movies and TV shows.
- **YouTube** — inspect supported YouTube links and download available video or audio formats.

Other sections shown as "Coming soon" are not currently supported download features.

Provider and stream availability depends on third-party websites and can change without notice.

---

## Content and hosting disclaimer

<table>
<tr>
<td>

### <img src="https://img.shields.io/badge/IMPORTANT-Content%20Disclaimer-orange?style=flat-square" alt="Important disclaimer"/>

**PiraChest does not host any files or media content.**

The application does not upload, store, or maintain its own collection of videos, anime episodes, or other downloadable media.

It works with information and media sources provided by third-party services and websites. Availability and access depend on those external sources.

Users are responsible for ensuring that their use of the application complies with applicable copyright laws, website terms, and local regulations.

</td>
</tr>
</table>

---

## How downloads work

- **yt-dlp** handles supported YouTube link extraction and media downloads.
- **FFmpeg** is bundled for supported media processing and format handling.
- Anime streams and episode downloads depend on the providers available in the app.

### Technologies used

- Kotlin
- Jetpack Compose
- Material 3
- AndroidX Media3
- yt-dlp
- FFmpeg
- OkHttp
- Jsoup
- AniList API

---
>>>>>>> Stashed changes

## Download

Get the latest build from [GitHub Releases](https://github.com/TheJustRun/PiraChest/releases).

<<<<<<< Updated upstream
[![Download](https://img.shields.io/badge/Download-Latest%20Release-brightgreen?style=for-the-badge)](https://github.com/TheJustRun/PiraChest/releases)
=======
**Current release:** [PiraChest v0.2.0](https://github.com/PorkSandwitch/PiraChest-Android/releases/tag/v0.2.0)
>>>>>>> Stashed changes

| Platform | Formats |
| --- | --- |
| Windows (x64) | Installer (`.exe`), Portable (`.zip`), Chocolatey |
| Linux (x64, arm64) | Debian package (`.deb`), Portable (`.tar.gz`) |
| macOS (Apple Silicon, Intel) | Disk image (`.dmg`), Portable (`.zip`) |

Linux `.deb` packages install under `/opt` and are managed by your package manager (they do not self-update). Extracted `.tar.gz` builds, portable ZIPs, DMGs and the Windows portable build keep the built-in updater.

macOS builds are ad-hoc signed, not notarized. On first launch, allow the app in **System Settings → Privacy & Security → Open Anyway**, or run:

```bash
xattr -dr com.apple.quarantine /Applications/PiraChest.app
```

Chocolatey support is out, installing it is as simple as:
For pre-releases (Canary)
```powershell
choco install pirachest --pre
```
For stable releases (Stable requires manual approval by Chocolatey, so don't be surprised if some releases come late or don't work through it)
```powershell
choco install pirachest 
```

## Features

### Home

There's a new Home page that acts as a central starting point for discovering content and getting to the main parts of PiraChest.

### Sailseek

A fast global search system that lets you search across the content and functionality PiraChest offers from one compact interface: movies, shows, games, music, anime, manga, settings, and more. Result cards show relevant metadata like artwork, name, source, and date where available. There's a customizable keyboard shortcut for opening it too.

### ROMs

A local SQLite-indexed catalog covering **70+ console platforms**. Filters include:

* No-Intro, Redump, and TOSEC
* Retail games and BIOS files
* Demos, prototypes, and homebrew
* Encrypted and decrypted ROMs

Because manually sorting thousands of ROMs sounds like a fantastic way to waste an entire weekend.

<<<<<<< Updated upstream
### PC Game Repacks
=======
To ship an update: bump `versionCode` and `versionName` in `app/build.gradle.kts`, build a signed release APK, then publish a GitHub release tagged `v<versionName>` (for example `v0.2.0`) with that APK attached. Installed apps show an update banner the next time they start.

---
>>>>>>> Stashed changes

Browse games in a grid, check game details, look at upcoming releases, and choose which files to download.

<<<<<<< Updated upstream
* Grid view and game details
* Upcoming games page
* Selective downloads
* Torrent integration

### Music
=======
**Version:** `0.2.0`

This is an early release. Some features may be incomplete, and changes to third-party providers or websites may affect stream discovery and downloads.
>>>>>>> Stashed changes

Search for music, play tracks, choose audio quality, and customize the lyrics panel.

### Manga and Books

Browse manga and books from available sources. Manga is considerably more developed; books are limited because finding reliable sources is a pain.

### Movies, TV Shows, IPTV and Anime

Browse and watch movies, TV shows, series, anime, and TV channels with metadata and details. Playback works now, and Watch Later is supported.

Vyla is built in for movie and show streams. PiraChest downloads a private Node.js runtime and the SDK dependencies on first use, so there is no separate SDK to install. DASH downloads use FFmpeg, if it is missing, PiraChest offers to download it before starting the download. PiraChest also has torrent support, you can select between direct or torrent sources.

### YouTube

Download videos or audio with metadata and quality selection.

### The Black Hole Bay (TBHB)

TBHB is currently the only torrent aggregator integrated into PiraChest, with its own dedicated page. More aggregators are planned.

### Download Manager

* Drag-and-drop queue reordering
* Live download speed and progress
* Seeding statistics
* Per-download settings
* Pause, resume, retry, and cancel
* Persistent downloads between sessions

### Torrent Engine

* Selective file downloading
* Persistent queue
* Pause, resume, retry, and cancel
* Download and upload speed limits
* Peer limits
* Seeding ratio and time limits
* Force recheck
* Many details 

### Customization

This is one of the things I care about most. I don't want you stuck with the same interface everyone else has.

You can customize things like:

* Themes and interface styling
* GPU shaders
* Photos and images
* GIFs and videos
* Custom title bars
* Sounds and icons
* Application backgrounds (with blur and darkness controls)
* Other visual details

Themes can now control their own appearance independently instead of being stuck to the global accent color, and they can follow your accent color if you want. They can also bring their own configurable settings, custom icons, images, GIFs, videos, and GPU shaders. Want to share your theme or show off what you've made? There's a [Discord server](https://discord.gg/kkPbmpgMTF) for that. Guides and documentation are on the [website](https://justrun.is-a.dev/pirachest/).

## Roadmap

Stuff that's done, stuff that's planned, and stuff that might take longer than I'd like.

* [x] ROM catalog and platform filters
* [x] PC game repacks browsing
* [x] Upcoming games page
* [x] Selective downloads
* [x] Music search and playback
* [x] Anime browsing and downloads
* [x] YouTube downloads
* [x] Download manager
* [x] Torrent engine
* [x] The Black Hole Bay integration
* [x] Advanced customization
* [x] Chocolatey support
* [ ] One unified Torrenting page
* [ ] Multiple torrent aggregators as tabs
* [ ] More fixes, improvements, and features

> [!IMPORTANT]
> A checked box means the feature is implemented, not that it's flawless. And an unchecked box doesn't mean it'll magically appear next Tuesday.

## Screenshots

### Home

![Home](https://github.com/user-attachments/assets/63da344d-f6d1-4155-ba71-37446c2386f8)

### Sailseek

![Sailseek](https://github.com/user-attachments/assets/22b1c541-5fbc-4941-ac78-e52fac67b7f5)

### PC Game Repacks

![Repacks](https://github.com/user-attachments/assets/87745b5d-50af-4b9a-be20-c4f91e2dda29)

![Repacks Selective Download](https://github.com/user-attachments/assets/eb7b18a3-0772-42c5-b649-abc208a83a6f)

![Repacks Details](https://github.com/user-attachments/assets/76336ec8-4e68-4512-9b01-f602e551429c)

![Repack Sources](https://github.com/user-attachments/assets/224a4474-69c0-422b-8c43-60e8d32fc1bc)

![GOG](https://github.com/user-attachments/assets/29680df6-3954-44ce-b4af-d0b793eeedff)

![Upcoming](https://github.com/user-attachments/assets/e3b07b4c-7c93-43b4-8321-5bfb226ba71c)

### Music

![Music](https://github.com/user-attachments/assets/ee4cd666-7cb0-4b56-8c6d-57540bc6b24b)

### Minerva

![Minerva](https://github.com/user-attachments/assets/bf773d12-1a87-48dd-8171-22c6ff44104b)

### Downloads

![Downloads](https://github.com/user-attachments/assets/9e48aff8-474f-4bf0-8586-1f19eb32a91b)

### Books

![Books](https://github.com/user-attachments/assets/3c5b7893-e5b5-4a79-a2a9-274199d9d261)

### Settings

![Settings](https://github.com/user-attachments/assets/b5ba2962-207a-4864-bdc8-21257c4b8cdb)

### YouTube

![YouTube](https://github.com/user-attachments/assets/d5036c06-b8d8-4c61-a9de-8388eb168ac1)

### Movies and TV

![TV](https://github.com/user-attachments/assets/464ca861-de93-43fa-8cf3-1a4a6a78a21b)

### The Black Hole Bay (TBHB)

![TBHB Search](https://github.com/user-attachments/assets/9e9e07d8-50b1-466b-8972-728c8d333ab3)

![TBHB Results](https://github.com/user-attachments/assets/fff44a0a-97e0-4659-a635-dcda5c718809)

## Current Limitations

PiraChest is in beta. Here's what isn't ready yet:

* Debrid support is unfinished and needs testing.
* Book support is not yet available.
* TBHB is currently the only integrated torrent aggregator.
* Some parts of the app are still rough or incomplete.

That's the honest version. I'd rather tell you what's missing than pretend everything is finished.

## Privacy

> [!IMPORTANT]
> **PiraChest itself collects no personal data and sends no telemetry.** No built-in analytics tracking what you do, no usage reports sent back to me. Your app activity isn't being secretly shipped off to the developer.

There is a difference between PiraChest itself and the services it connects to, though.

* External websites and services may log your IP address, requests, and other information needed to provide their services.
* Your ISP can see network activity and may be subject to local laws and data-retention requirements.
* Downloading or accessing something through PiraChest doesn't make that activity invisible.

> [!CAUTION]
> **PiraChest is not a VPN, proxy, or anonymity tool.** It does not hide you from your ISP, your government, or copyright enforcement. It does not protect you from copyright law, and it does not make illegal activity legal.
>
> Your connection is still your connection. Don't confuse an app that collects no telemetry with an app that makes you anonymous.

## AI-Assisted Development

This app has been AI-assisted using a local LLM (Qwen 3.6 35B) and other very limited free-tier AIs to help with the backend, stress testing, and polish. Without it, I probably wouldn't have gotten the torrent per-file downloading system working, and I would've shot myself dead.
tho things can break or introduce issues, that's why I don't rely on it a lot.

## Your Contribution is VERY welcome
Your contributions are needed and are very welcome no matter what or how. Contributions from localization (it's insanely easy, you just make a new JSON, change the name, and the app will pick it up automatically). I'm not proud of using AI-generated localizations for most of the app, I'm sorry and am planning to change that, but I need you, and also contributions such as donations, word of mouth, and all are welcome and appreciated.


## Support PiraChest

If you find PiraChest useful, consider supporting its development.

<table>
  <tr>
    <td align="center" width="33%">
      <strong>Bitcoin (BTC)</strong><br><br>
      <img src="https://github.com/user-attachments/assets/5d4220bc-2a6d-4eba-ac21-b92b10430380" width="140" alt="Bitcoin donation QR code"><br>
      <code>bc1qkghdq757u9lwntjr3029ljg3phwv9yffj926vv</code>
    </td>
    <td align="center" width="33%">
      <strong>Ethereum (ETH)</strong><br><br>
      <img src="https://github.com/user-attachments/assets/499a6be1-158a-434e-8727-93f3788ab8cc" width="140" alt="Ethereum donation QR code"><br>
      <code>0xD8e4d1408aF248B97C2cdCe85afbeD83e61Cc3f8xv</code>
    </td>
    <td align="center" width="33%">
      <strong>Litecoin (LTC)</strong><br><br>
      <img src="https://github.com/user-attachments/assets/ed9ed961-90dd-4a2d-8893-e49eaa45f5f7" width="140" alt="Litecoin donation QR code"><br>
      <code>Lb3qSpBgc8Bb1xAnBKpPvuCSEwFjMNeuPm</code>
    </td>
  </tr>
  <tr>
    <td align="center" width="33%">
      <strong>Solana (SOL)</strong><br><br>
      <img src="https://github.com/user-attachments/assets/0dec7f9c-4537-410b-8972-7d62be2e9240" width="140" alt="Solana donation QR code"><br>
      <code>Fe1JqgUTPkq45r7aSx9BYtz2nAbH6cPMSWztBJYu7Mc8</code>
    </td>
    <td align="center" width="33%">
      <strong>USD Coin (USDC)</strong><br><br>
      <img src="https://github.com/user-attachments/assets/ab47780b-b9cb-4e34-879b-3a104713d0ee" width="140" alt="USDC donation QR code"><br>
      <code>0xD8e4d1408aF248B97C2cdCe85afbeD83e61Cc3f8</code>
    </td>
    <td align="center" width="33%">
      <strong>Tether (USDT)</strong><br><br>
      <img src="https://github.com/user-attachments/assets/27570992-d974-42dc-82fc-79ea8be60f42" width="140" alt="USDT donation QR code"><br>
      <code>0xD8e4d1408aF248B97C2cdCe85afbeD83e61Cc3f8</code>
    </td>
  </tr>
</table>

**Please verify the cryptocurrency and network before sending.** USDC and USDT may use different networks, even when the receiving address is identical.

Donations are optional. You don't have to pay anything to use PiraChest.

## Credits

* **Logo:** [spicysaltysparty](https://www.reddit.com/user/spicysaltysparty/)
* **Torrent engine:** [libtorrent 2.1](https://www.libtorrent.org/)

## License

PiraChest uses the **[PolyForm Noncommercial License 1.0.0](https://polyformproject.org/licenses/noncommercial/1.0.0)**. The `LICENSE` file is included in the repository.

You can use, modify, and share the project under the license terms. **Commercial use requires separate permission.**

> [!IMPORTANT]
> If you want to use PiraChest commercially, read the license and get permission first. Don't just assume it's fine.

## Disclaimer

PiraChest does not host, upload, or distribute copyrighted content itself. It provides tools that interact with third-party websites, sources, and services.

I'm not encouraging piracy or copyright infringement. You're responsible for what you access, download, and do with the software, and for following the laws that apply where you live.

> [!WARNING]
> PiraChest doesn't magically erase the law because you clicked a button in an app. Use your brain, check your local laws, and understand what you're doing.
>
> If you misuse the software, **that's your responsibility. Fuck you.**


## Project Stats

<p align="center">
  <img src="https://img.shields.io/github/stars/TheJustRun/PiraChest?style=for-the-badge&logo=github&label=Stars" />
  <img src="https://img.shields.io/github/forks/TheJustRun/PiraChest?style=for-the-badge&logo=git&label=Forks" />
  <img src="https://img.shields.io/github/downloads/TheJustRun/PiraChest/total?style=for-the-badge&logo=github&label=Downloads" />
</p>

<p align="center">
  <img src="https://api.star-history.com/svg?repos=TheJustRun/PiraChest&type=Date" width="100%" />
</p>
