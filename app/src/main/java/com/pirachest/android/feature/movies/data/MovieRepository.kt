package com.pirachest.android.feature.movies.data

import android.content.Context
import android.util.Log
import com.pirachest.android.core.tmdb.TmdbHttp
import com.pirachest.android.feature.anime.data.AnimeDownloader
import com.pirachest.android.feature.anime.data.VideoStreamSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class MovieRepository(context: Context) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val catalog = MovieCatalogClient(TmdbHttp(http))

    /** Reused as-is: it only needs a [VideoStreamSource], nothing anime-specific. */
    val downloader = AnimeDownloader(context.applicationContext)

    /**
     * Register stream providers here. Each one implements [MovieStreamProvider] and is
     * queried in parallel; the first result starts playback, the rest fill the server list.
     */
    val streamProviders: List<MovieStreamProvider> = MovieProviders.create(context.applicationContext, http)

    suspend fun getHomeSections() = withContext(Dispatchers.IO) { runCatching { catalog.getHomeSections() } }
    suspend fun search(query: String) = withContext(Dispatchers.IO) { runCatching { catalog.search(query) } }
    suspend fun details(movie: MovieItem) = withContext(Dispatchers.IO) { runCatching { catalog.details(movie) } }

    private fun targets(preferred: String?) =
        if (preferred.isNullOrBlank() || preferred == "auto") streamProviders
        else streamProviders.filter { it.id == preferred }

    fun resolveStreamsProgressive(movie: MovieItem, preferred: String? = null): Flow<List<VideoStreamSource>> = channelFlow {
        supervisorScope {
            // Every provider is queried in parallel, but results are emitted in provider-list order
            // (Vidrift first), so "All Providers (Auto)" always tries the highest-priority one first
            // and only falls through to the next when that one returns nothing.
            val pending = targets(preferred).map { p ->
                async(Dispatchers.IO) {
                    runCatching { p.resolveMovieStreams(movie) }
                        .onFailure { Log.e("MovieRepo", "${p.name} failed", it) }
                        .getOrDefault(emptyList())
                }
            }
            pending.forEach { send(it.await()) }
        }
    }

    suspend fun resolveStreams(movie: MovieItem, preferred: String? = null): List<VideoStreamSource> =
        withContext(Dispatchers.IO) {
            supervisorScope {
                targets(preferred).map { p ->
                    async {
                        runCatching { p.resolveMovieStreams(movie) }
                            .onFailure { Log.e("MovieRepo", "${p.name} failed", it) }
                            .getOrDefault(emptyList())
                    }
                }.awaitAll().flatten()
            }
        }
}
