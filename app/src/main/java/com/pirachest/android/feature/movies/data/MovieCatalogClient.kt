package com.pirachest.android.feature.movies.data

import com.pirachest.android.core.tmdb.TmdbHttp
import com.pirachest.android.core.tmdb.names
import com.pirachest.android.core.tmdb.str
import org.json.JSONObject

/** Movie catalogue: what the Movies home rows, search and detail page show. */
class MovieCatalogClient(private val http: TmdbHttp) {

    fun getHomeSections() = MovieHomeSections(
        trending = list("/trending/movie/week"),
        popular = list("/movie/popular"),
        nowPlaying = list("/movie/now_playing"),
        topRated = list("/movie/top_rated")
    )

    fun search(query: String): List<MovieItem> =
        list("/search/movie", "query" to query)

    fun details(movie: MovieItem): MovieItem {
        val o = http.get("/movie/${movie.tmdbId}")
        val base = parse(o)
        return base.copy(
            genres = o.optJSONArray("genres").names(),
            runtimeMinutes = o.optInt("runtime").takeIf { it > 0 },
            imdbId = o.str("imdb_id"),
            posterUrl = base.posterUrl ?: movie.posterUrl,
            backdropUrl = base.backdropUrl ?: movie.backdropUrl
        )
    }

    private fun list(path: String, vararg params: Pair<String, String>) =
        http.results(path, *params).map(::parse).filter { it.title.isNotBlank() }

    private fun parse(o: JSONObject) = MovieItem(
        tmdbId = o.getInt("id"),
        title = o.optString("title"),
        year = o.str("release_date")?.take(4),
        posterUrl = TmdbHttp.poster(o.str("poster_path")),
        backdropUrl = TmdbHttp.backdrop(o.str("backdrop_path")),
        overview = o.str("overview"),
        rating = if (o.isNull("vote_average")) null else o.optDouble("vote_average").takeIf { it > 0 }
    )
}
