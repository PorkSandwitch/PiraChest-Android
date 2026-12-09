package com.pirachest.android.feature.tv.data

import com.pirachest.android.core.tmdb.TmdbHttp
import com.pirachest.android.core.tmdb.names
import com.pirachest.android.core.tmdb.str
import org.json.JSONObject

/** TV catalogue: shows, seasons and episode lists. */
class TvCatalogClient(private val http: TmdbHttp) {

    fun getHomeSections() = TvHomeSections(
        trending = list("/trending/tv/week"),
        popular = list("/tv/popular"),
        onTheAir = list("/tv/on_the_air"),
        topRated = list("/tv/top_rated")
    )

    fun search(query: String): List<TvShow> = list("/search/tv", "query" to query)

    fun details(show: TvShow): TvShow {
        val o = http.get("/tv/${show.tmdbId}", "append_to_response" to "external_ids")
        val base = parse(o)
        val seasons = o.optJSONArray("seasons")?.let { a ->
            List(a.length()) { a.getJSONObject(it) }
                .filter { it.optInt("season_number") > 0 && it.optInt("episode_count") > 0 }
                .map { TvSeason(it.getInt("season_number"), it.str("name") ?: "Season ${it.getInt("season_number")}", it.optInt("episode_count")) }
        } ?: emptyList()
        return base.copy(
            genres = o.optJSONArray("genres").names(),
            imdbId = o.optJSONObject("external_ids")?.str("imdb_id"),
            seasons = seasons,
            posterUrl = base.posterUrl ?: show.posterUrl,
            backdropUrl = base.backdropUrl ?: show.backdropUrl
        )
    }

    fun episodes(showId: Int, season: Int): List<TvEpisode> {
        val arr = http.get("/tv/$showId/season/$season").optJSONArray("episodes") ?: return emptyList()
        return List(arr.length()) { arr.getJSONObject(it) }.map {
            TvEpisode(
                season = season,
                number = it.getInt("episode_number"),
                title = it.str("name") ?: "Episode ${it.getInt("episode_number")}",
                overview = it.str("overview"),
                stillUrl = TmdbHttp.still(it.str("still_path")),
                runtimeMinutes = it.optInt("runtime").takeIf { r -> r > 0 },
                airDate = it.str("air_date")
            )
        }
    }

    private fun list(path: String, vararg params: Pair<String, String>) =
        http.results(path, *params).map(::parse).filter { it.name.isNotBlank() }

    private fun parse(o: JSONObject) = TvShow(
        tmdbId = o.getInt("id"),
        name = o.optString("name"),
        year = o.str("first_air_date")?.take(4),
        posterUrl = TmdbHttp.poster(o.str("poster_path")),
        backdropUrl = TmdbHttp.backdrop(o.str("backdrop_path")),
        overview = o.str("overview"),
        rating = if (o.isNull("vote_average")) null else o.optDouble("vote_average").takeIf { it > 0 }
    )
}
