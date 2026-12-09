package com.pirachest.android.feature.tv.data

import android.content.Context
import com.pirachest.android.feature.anime.data.VideoStreamSource
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient

/** Register hosted and direct TV stream providers here. */
object TvProviders {
    fun create(context: Context, client: OkHttpClient): List<TvStreamProvider> = listOf(
        VidriftTvProvider(),
        VidoraTvProvider(),
        RiveStreamTvProvider(),
        VidyTvProvider()
    )
}

private class VidriftTvProvider : TvStreamProvider {
    override val id = "vidrift"
    override val name = "Vidrift"

    override suspend fun resolveEpisodeStreams(show: TvShow, season: Int, episode: Int): List<VideoStreamSource> {
        val url = "https://embed.vidrift.net".toHttpUrl().newBuilder()
            .addPathSegments("embed/tv/${show.tmdbId}/$season/$episode")
            .addQueryParameter("title", "${show.name} • S${season}E${episode}")
            .addQueryParameter("brand", "PiraChest")
            .addQueryParameter("brandColor", "#B48CFF")
            .addQueryParameter("exit", "1")
            .addQueryParameter("showTitle", "1")
            .build().toString()
        return listOf(VideoStreamSource(providerName = name, url = url, quality = "Auto", isHls = false, isEmbed = true))
    }
}

private class VidoraTvProvider : TvStreamProvider {
    override val id = "vidora"
    override val name = "Vidora"

    override suspend fun resolveEpisodeStreams(show: TvShow, season: Int, episode: Int): List<VideoStreamSource> {
        val url = "https://vidora.ac".toHttpUrl().newBuilder()
            .addPathSegments("tv/${show.tmdbId}/$season/$episode").build().toString()
        return listOf(VideoStreamSource(providerName = name, url = url, quality = "Auto", isHls = false, isEmbed = true))
    }
}

private class VidyTvProvider : TvStreamProvider {
    override val id = "vidy"
    override val name = "Vidy"

    override suspend fun resolveEpisodeStreams(show: TvShow, season: Int, episode: Int): List<VideoStreamSource> {
        val url = "https://vidy.st".toHttpUrl().newBuilder()
            .addPathSegments("tv/${show.tmdbId}/$season/$episode")
            .addQueryParameter("color", "B48CFF")
            .addQueryParameter("nextEpisode", "true")
            .addQueryParameter("episodeSelector", "true")
            .addQueryParameter("autoplayNextEpisode", "true")
            .build().toString()
        return listOf(VideoStreamSource(providerName = name, url = url, quality = "Auto", isHls = false, isEmbed = true))
    }
}

private class RiveStreamTvProvider : TvStreamProvider {
    override val id = "rivestream"
    override val name = "RiveStream"

    override suspend fun resolveEpisodeStreams(show: TvShow, season: Int, episode: Int): List<VideoStreamSource> {
        val url = "https://www.rivestream.app".toHttpUrl().newBuilder()
            .addPathSegments("embed")
            .addQueryParameter("type", "tv")
            .addQueryParameter("id", show.tmdbId.toString())
            .addQueryParameter("season", season.toString())
            .addQueryParameter("episode", episode.toString())
            .build().toString()
        return listOf(VideoStreamSource(providerName = name, url = url, quality = "Auto", isHls = false, isEmbed = true))
    }
}
