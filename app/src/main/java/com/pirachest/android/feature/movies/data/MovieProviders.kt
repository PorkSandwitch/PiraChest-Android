package com.pirachest.android.feature.movies.data

import android.content.Context
import com.pirachest.android.feature.anime.data.VideoStreamSource
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient

/**
 * Register movie providers here. Hosted iframe players are kept separate from
 * direct-stream providers because they must be rendered in the WebView player.
 */
object MovieProviders {
    fun create(context: Context, client: OkHttpClient): List<MovieStreamProvider> = listOf(
        VidriftMovieProvider(),
        VidoraMovieProvider(),
        RiveStreamMovieProvider(),
        VidyMovieProvider()
    )
}

private class VidriftMovieProvider : MovieStreamProvider {
    override val id = "vidrift"
    override val name = "Vidrift"

    override suspend fun resolveMovieStreams(movie: MovieItem): List<VideoStreamSource> {
        val url = "https://embed.vidrift.net".toHttpUrl().newBuilder()
            .addPathSegments("embed/movie/${movie.tmdbId}")
            .addQueryParameter("title", movie.title)
            .addQueryParameter("brand", "PiraChest")
            .addQueryParameter("brandColor", "#B48CFF")
            .addQueryParameter("exit", "1")
            .addQueryParameter("showTitle", "1")
            .build().toString()
        return listOf(VideoStreamSource(providerName = name, url = url, quality = "Auto", isHls = false, isEmbed = true))
    }
}

private class VidoraMovieProvider : MovieStreamProvider {
    override val id = "vidora"
    override val name = "Vidora"

    override suspend fun resolveMovieStreams(movie: MovieItem): List<VideoStreamSource> {
        val url = "https://vidora.ac".toHttpUrl().newBuilder()
            .addPathSegments("movie/${movie.tmdbId}").build().toString()
        return listOf(VideoStreamSource(providerName = name, url = url, quality = "Auto", isHls = false, isEmbed = true))
    }
}

private class VidyMovieProvider : MovieStreamProvider {
    override val id = "vidy"
    override val name = "Vidy"

    override suspend fun resolveMovieStreams(movie: MovieItem): List<VideoStreamSource> {
        val url = "https://vidy.st".toHttpUrl().newBuilder()
            .addPathSegments("movie/${movie.tmdbId}")
            .addQueryParameter("color", "B48CFF").build().toString()
        return listOf(VideoStreamSource(providerName = name, url = url, quality = "Auto", isHls = false, isEmbed = true))
    }
}

private class RiveStreamMovieProvider : MovieStreamProvider {
    override val id = "rivestream"
    override val name = "RiveStream"

    override suspend fun resolveMovieStreams(movie: MovieItem): List<VideoStreamSource> {
        val builder = "https://www.rivestream.app".toHttpUrl().newBuilder()
            .addPathSegments("embed")
            .addQueryParameter("type", "movie")
            .addQueryParameter("id", movie.tmdbId.toString())
        val url = builder.build().toString()
        return listOf(VideoStreamSource(providerName = name, url = url, quality = "Auto", isHls = false, isEmbed = true))
    }
}
