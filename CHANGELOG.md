# Changelog

## 0.2.0

- Added **Movies** and **TV Shows** (TMDB catalogue, search, hosted embedded players, watched tracking).
- Added **Recently Watched** rows on Home, Movies and TV Shows to resume where you left off.
- Added a modern update banner on app start with **Update now** / **Later** (Later hides that version for 24 hours).
- Update downloads continue automatically after granting the "install unknown apps" permission.
- The updater now ignores debug and unsigned APKs attached to a release.
- Downloads are not offered for movies and TV shows for now.
- New default appearance: PiraChest Light with system light/dark mode.
- "All Providers (Auto)" now tries Vidrift first for movies and TV shows.
- First-launch feature tour, including a live bottom-bar customiser (shown once).
- Ad popups from hosted players are now opened into a throw-away window that loads nothing and is closed instantly, so players that wait for a popup keep working and no browser ever opens.
- Removed Vidrift's in-player Download button (it opens a new tab, which the app blocks).
- Hint on movie/TV pages to switch provider when the quality or audio you want isn't available.
- YouTube: faster saving of large downloads (bigger copy buffer), metadata reused for 30 minutes, more parallel fragment downloads. Quality and format selection are unchanged.
- YouTube: video details start loading automatically when a full link is pasted, and the metadata request skips unused auto-translated subtitle tracks.

## 0.1.0

Initial public Android release.

- Native Kotlin and Jetpack Compose application.
- Anime discovery, episode stream selection, playback, and downloads.
- YouTube metadata inspection, format selection, and downloads using the Android yt-dlp/FFmpeg runtime.
- Download management, history, and media publishing.
- Local video playback, picture-in-picture, and playback controls.
- Settings, appearance themes, and download destination selection.
