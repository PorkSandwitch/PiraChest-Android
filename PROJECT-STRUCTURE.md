# Project structure

Application source lives under `app/src/main/java/com/pirachest/android/`.

- `core/downloads/` — shared download state, persistence, foreground service, and media publishing.
- `core/media/` — yt-dlp and FFmpeg runtime initialization and update handling.
- `core/player/` — shared player controls, gestures, picture-in-picture, screen-off handling, and the WebView host for hosted embed players.
- `core/tmdb/` — shared TMDB HTTP transport used by the Movies and TV catalogues.
- `core/preferences/` — persistent application preferences.
- `core/ui/` — shared UI such as the Recently Watched row.
- `core/update/` — GitHub release updater, startup check and update banner.
- `feature/anime/` — anime screens, view model, catalog, stream providers, download and playback logic.
- `feature/downloads/` — download list and management UI.
- `feature/movies/` — movie catalogue, hosted stream providers, watch history and player overlay.
- `feature/tv/` — TV catalogue, seasons and episodes, hosted stream providers, watch history and player overlay.
- `feature/settings/` — settings and appearance controls.
- `feature/youtube/` — YouTube inspection, download, and local playback.
- `ui/` — application shell, first-launch tour, and shared theme.
