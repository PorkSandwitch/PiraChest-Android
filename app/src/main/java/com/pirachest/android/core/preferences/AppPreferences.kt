package com.pirachest.android.core.preferences

import android.content.Context

object AppPreferences {
    private const val FILE = "pirachest_preferences"
    private const val THEME_ID = "theme_id"
    private const val THEME_MODE = "theme_mode"
    private const val DOWNLOAD_TREE_URI = "download_tree_uri"
    private const val SOFTWARE_DECODING = "software_decoding"
    private const val YTDLP_LAST_CHECK = "ytdlp_last_update_check"

    fun themeId(context: Context): String = prefs(context).getString(THEME_ID, "desktop_light") ?: "desktop_light"
    fun themeMode(context: Context): String = prefs(context).getString(THEME_MODE, "system") ?: "system"
    fun downloadTreeUri(context: Context): String? = prefs(context).getString(DOWNLOAD_TREE_URI, null)

    fun softwareDecoding(context: Context): Boolean = prefs(context).getBoolean(SOFTWARE_DECODING, false)
    fun ytDlpLastCheck(context: Context): Long = prefs(context).getLong(YTDLP_LAST_CHECK, 0L)

    fun setThemeId(context: Context, value: String) = prefs(context).edit().putString(THEME_ID, value).apply()
    fun setThemeMode(context: Context, value: String) = prefs(context).edit().putString(THEME_MODE, value).apply()
    fun setDownloadTreeUri(context: Context, value: String?) = prefs(context).edit().putString(DOWNLOAD_TREE_URI, value).apply()

    fun setSoftwareDecoding(context: Context, value: Boolean) = prefs(context).edit().putBoolean(SOFTWARE_DECODING, value).apply()
    fun setYtDlpLastCheck(context: Context, value: Long) = prefs(context).edit().putLong(YTDLP_LAST_CHECK, value).apply()

    fun playbackPosition(context: Context, key: String): Long = prefs(context).getLong("pos_$key", 0L)
    fun setPlaybackPosition(context: Context, key: String, ms: Long) =
        prefs(context).edit().putLong("pos_$key", ms).apply()

    fun animeAudio(context: Context): String = prefs(context).getString("anime_audio", "sub") ?: "sub"
    fun animeQuality(context: Context): String = prefs(context).getString("anime_quality", "best") ?: "best"
    fun setAnimeAudio(context: Context, value: String) = prefs(context).edit().putString("anime_audio", value).apply()
    fun setAnimeQuality(context: Context, value: String) = prefs(context).edit().putString("anime_quality", value).apply()

    fun movieQuality(context: Context): String = prefs(context).getString("movie_quality", "best") ?: "best"
    fun setMovieQuality(context: Context, value: String) = prefs(context).edit().putString("movie_quality", value).apply()

    fun tvQuality(context: Context): String = prefs(context).getString("tv_quality", "best") ?: "best"
    fun setTvQuality(context: Context, value: String) = prefs(context).edit().putString("tv_quality", value).apply()

    /** Which optional tabs appear in the bottom bar. Home and Downloads are always shown. */
    val ALL_NAV_TABS = listOf("ANIME", "MOVIES", "TV", "YOUTUBE")
    fun navTabs(context: Context): Set<String> =
        prefs(context).getStringSet("nav_tabs", null)?.filter { it in ALL_NAV_TABS }?.toSet() ?: setOf("ANIME", "YOUTUBE")
    fun setNavTabs(context: Context, value: Set<String>) =
        prefs(context).edit().putStringSet("nav_tabs", value.toSet()).apply()

    fun showHomeLibrary(context: Context): Boolean = prefs(context).getBoolean("show_home_library", true)
    fun setShowHomeLibrary(context: Context, value: Boolean) =
        prefs(context).edit().putBoolean("show_home_library", value).apply()

    fun onboardingDone(context: Context): Boolean = prefs(context).getBoolean("onboarding_done", false)
    fun setOnboardingDone(context: Context, value: Boolean) = prefs(context).edit().putBoolean("onboarding_done", value).apply()

    /** "Later" on the update banner hides that version for a day, then it reappears. */
    fun isUpdateSnoozed(context: Context, version: String): Boolean {
        val p = prefs(context)
        return p.getString("update_snooze_version", null) == version &&
            System.currentTimeMillis() < p.getLong("update_snooze_until", 0L)
    }
    fun snoozeUpdate(context: Context, version: String, millis: Long = 24L * 60 * 60 * 1000) =
        prefs(context).edit().putString("update_snooze_version", version)
            .putLong("update_snooze_until", System.currentTimeMillis() + millis).apply()

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}
