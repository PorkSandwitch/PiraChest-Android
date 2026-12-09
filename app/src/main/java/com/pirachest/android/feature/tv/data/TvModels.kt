package com.pirachest.android.feature.tv.data

import com.pirachest.android.feature.anime.data.VideoStreamSource

data class TvSeason(val number: Int, val name: String, val episodeCount: Int)

data class TvShow(
    val tmdbId: Int,
    val name: String,
    val year: String? = null,
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val overview: String? = null,
    val genres: List<String> = emptyList(),
    val rating: Double? = null,
    val imdbId: String? = null,
    /** Filled by the detail call. Season 0 (specials) is excluded. */
    val seasons: List<TvSeason> = emptyList()
)

data class TvEpisode(
    val season: Int,
    val number: Int,
    val title: String,
    val overview: String? = null,
    val stillUrl: String? = null,
    val runtimeMinutes: Int? = null,
    val airDate: String? = null
) {
    val code: String get() = "S%02dE%02d".format(season, number)
}

data class TvHomeSections(
    val trending: List<TvShow> = emptyList(),
    val popular: List<TvShow> = emptyList(),
    val onTheAir: List<TvShow> = emptyList(),
    val topRated: List<TvShow> = emptyList()
)

/** Turns one episode into playable URLs. Register implementations in [TvProviders]. */
interface TvStreamProvider {
    val id: String
    val name: String
    suspend fun resolveEpisodeStreams(show: TvShow, season: Int, episode: Int): List<VideoStreamSource>
}
