package com.pirachest.android.feature.movies.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class MovieHistoryEntry(val movie: MovieItem, val updatedAt: Long, val watched: Boolean)

class MovieHistoryStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("movie_history", Context.MODE_PRIVATE)

    @Synchronized
    fun load(): List<MovieHistoryEntry> = runCatching {
        val arr = JSONArray(prefs.getString(KEY, null) ?: return emptyList())
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val m = o.optJSONObject("movie") ?: continue
                add(MovieHistoryEntry(fromJson(m), o.optLong("updatedAt"), o.optBoolean("watched")))
            }
        }
    }.getOrDefault(emptyList())

    fun isWatched(id: Int) = load().firstOrNull { it.movie.tmdbId == id }?.watched ?: false

    @Synchronized fun recordStarted(movie: MovieItem) = put(movie, watched = isWatched(movie.tmdbId))
    @Synchronized fun setWatched(movie: MovieItem, watched: Boolean) = put(movie, watched)
    @Synchronized fun remove(id: Int) = save(load().filterNot { it.movie.tmdbId == id })

    private fun put(movie: MovieItem, watched: Boolean) {
        val rest = load().filterNot { it.movie.tmdbId == movie.tmdbId }
        save((listOf(MovieHistoryEntry(movie, System.currentTimeMillis(), watched)) + rest).take(MAX))
    }

    private fun save(entries: List<MovieHistoryEntry>) {
        val arr = JSONArray()
        entries.forEach {
            arr.put(JSONObject().put("movie", toJson(it.movie)).put("updatedAt", it.updatedAt).put("watched", it.watched))
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    private fun toJson(m: MovieItem) = JSONObject().apply {
        put("id", m.tmdbId); put("title", m.title); put("year", m.year); put("poster", m.posterUrl)
        put("backdrop", m.backdropUrl); put("overview", m.overview); put("genres", JSONArray(m.genres))
        put("runtime", m.runtimeMinutes ?: JSONObject.NULL); put("rating", m.rating ?: JSONObject.NULL)
        put("imdb", m.imdbId)
    }

    private fun str(o: JSONObject, k: String) = if (o.isNull(k)) null else o.optString(k).takeIf { it.isNotBlank() }

    private fun fromJson(o: JSONObject) = MovieItem(
        tmdbId = o.getInt("id"), title = o.optString("title"), year = str(o, "year"),
        posterUrl = str(o, "poster"), backdropUrl = str(o, "backdrop"), overview = str(o, "overview"),
        genres = o.optJSONArray("genres")?.let { a -> List(a.length()) { a.optString(it) } } ?: emptyList(),
        runtimeMinutes = if (o.isNull("runtime")) null else o.optInt("runtime"),
        rating = if (o.isNull("rating")) null else o.optDouble("rating"),
        imdbId = str(o, "imdb")
    )

    private companion object { const val KEY = "entries"; const val MAX = 30 }
}
