package com.pirachest.android.feature.tv.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class TvHistoryEntry(
    val show: TvShow,
    val lastSeason: Int,
    val lastEpisode: Int,
    val updatedAt: Long,
    /** Episode keys like "1:4" (season:episode). */
    val watched: Set<String>
) {
    val lastWatched get() = "$lastSeason:$lastEpisode" in watched
    /** Where "Continue" should land: the next episode if the last one was finished. */
    val continueSeason get() = lastSeason
    val continueEpisode get() = if (lastWatched) lastEpisode + 1 else lastEpisode
}

fun epKey(season: Int, episode: Int) = "$season:$episode"

class TvHistoryStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("tv_history", Context.MODE_PRIVATE)

    @Synchronized
    fun load(): List<TvHistoryEntry> = runCatching {
        val arr = JSONArray(prefs.getString(KEY, null) ?: return emptyList())
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val s = o.optJSONObject("show") ?: continue
                val w = o.optJSONArray("watched") ?: JSONArray()
                add(TvHistoryEntry(fromJson(s), o.optInt("season", 1), o.optInt("episode", 1), o.optLong("updatedAt"),
                    buildSet { for (j in 0 until w.length()) add(w.optString(j)) }))
            }
        }
    }.getOrDefault(emptyList())

    fun watchedFor(id: Int) = load().firstOrNull { it.show.tmdbId == id }?.watched ?: emptySet()

    @Synchronized fun recordStarted(show: TvShow, season: Int, episode: Int) = update(show) { old ->
        TvHistoryEntry(show, season, episode, now(), old?.watched ?: emptySet())
    }

    @Synchronized fun setWatched(show: TvShow, season: Int, episode: Int, watched: Boolean) = update(show) { old ->
        val k = epKey(season, episode)
        val set = (old?.watched ?: emptySet()).let { if (watched) it + k else it - k }
        TvHistoryEntry(show, old?.lastSeason ?: season, old?.lastEpisode ?: episode, now(), set)
    }

    @Synchronized fun remove(id: Int) = save(load().filterNot { it.show.tmdbId == id })

    private fun now() = System.currentTimeMillis()

    private fun update(show: TvShow, f: (TvHistoryEntry?) -> TvHistoryEntry) {
        val all = load()
        val updated = f(all.firstOrNull { it.show.tmdbId == show.tmdbId })
        save((listOf(updated) + all.filterNot { it.show.tmdbId == show.tmdbId }).take(MAX))
    }

    private fun save(entries: List<TvHistoryEntry>) {
        val arr = JSONArray()
        entries.forEach {
            arr.put(JSONObject().put("show", toJson(it.show)).put("season", it.lastSeason).put("episode", it.lastEpisode)
                .put("updatedAt", it.updatedAt).put("watched", JSONArray(it.watched.toList())))
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    // Seasons are deliberately not stored; they are re-fetched when the show is opened.
    private fun toJson(s: TvShow) = JSONObject().apply {
        put("id", s.tmdbId); put("name", s.name); put("year", s.year); put("poster", s.posterUrl)
        put("backdrop", s.backdropUrl); put("overview", s.overview); put("genres", JSONArray(s.genres))
        put("rating", s.rating ?: JSONObject.NULL); put("imdb", s.imdbId)
    }

    private fun str(o: JSONObject, k: String) = if (o.isNull(k)) null else o.optString(k).takeIf { it.isNotBlank() }

    private fun fromJson(o: JSONObject) = TvShow(
        tmdbId = o.getInt("id"), name = o.optString("name"), year = str(o, "year"), posterUrl = str(o, "poster"),
        backdropUrl = str(o, "backdrop"), overview = str(o, "overview"),
        genres = o.optJSONArray("genres")?.let { a -> List(a.length()) { a.optString(it) } } ?: emptyList(),
        rating = if (o.isNull("rating")) null else o.optDouble("rating"), imdbId = str(o, "imdb")
    )

    private companion object { const val KEY = "entries"; const val MAX = 30 }
}
