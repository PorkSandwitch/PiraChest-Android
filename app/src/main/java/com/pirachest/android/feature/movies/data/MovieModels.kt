package com.pirachest.android.feature.movies.data

import com.pirachest.android.feature.anime.data.VideoStreamSource

/** A movie from the TMDB catalog. [tmdbId] is the key every stream provider is queried with. */
data class MovieItem(
    val tmdbId: Int,
    val title: String,
    val year: String? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val overview: String? = null,
    val genres: List<String> = emptyList(),
    val runtimeMinutes: Int? = null,
    /** TMDB vote_average, 0..10 */
    val rating: Double? = null,
    val imdbId: String? = null
) {
    val subtitle: String
        get() = listOfNotNull(year, runtimeMinutes?.let { "${it / 60}h ${it % 60}m" }).joinToString(" • ")
}

data class MovieHomeSections(
    val trending: List<MovieItem> = emptyList(),
    val popular: List<MovieItem> = emptyList(),
    val nowPlaying: List<MovieItem> = emptyList(),
    val topRated: List<MovieItem> = emptyList()
)

/**
 * Anything that can turn a movie into playable URLs. Same contract as the anime
 * providers so [com.pirachest.android.feature.anime.data.StreamPicker], the player
 * overlay and the downloader work unchanged.
 */
interface MovieStreamProvider {
    val id: String
    val name: String
    suspend fun resolveMovieStreams(movie: MovieItem): List<VideoStreamSource>
}
