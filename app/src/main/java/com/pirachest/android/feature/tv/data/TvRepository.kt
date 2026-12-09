package com.pirachest.android.feature.tv.data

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

class TvRepository(context: Context) {

    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).followRedirects(true).build()
    private val catalog = TvCatalogClient(TmdbHttp(http))

    val downloader = AnimeDownloader(context.applicationContext)
    val streamProviders: List<TvStreamProvider> = TvProviders.create(context.applicationContext, http)

    suspend fun getHomeSections() = withContext(Dispatchers.IO) { runCatching { catalog.getHomeSections() } }
    suspend fun search(q: String) = withContext(Dispatchers.IO) { runCatching { catalog.search(q) } }
    suspend fun details(show: TvShow) = withContext(Dispatchers.IO) { runCatching { catalog.details(show) } }
    suspend fun episodes(showId: Int, season: Int) = withContext(Dispatchers.IO) { runCatching { catalog.episodes(showId, season) } }

    private fun targets(preferred: String?) =
        if (preferred.isNullOrBlank() || preferred == "auto") streamProviders else streamProviders.filter { it.id == preferred }

    fun resolveStreamsProgressive(show: TvShow, season: Int, episode: Int, preferred: String?): Flow<List<VideoStreamSource>> = channelFlow {
        supervisorScope {
            // Parallel lookups, emitted in provider-list order so Auto tries Vidrift first.
            val pending = targets(preferred).map { p ->
                async(Dispatchers.IO) {
                    runCatching { p.resolveEpisodeStreams(show, season, episode) }
                        .onFailure { Log.e("TvRepo", "${p.name} failed", it) }.getOrDefault(emptyList())
                }
            }
            pending.forEach { send(it.await()) }
        }
    }

    suspend fun resolveStreams(show: TvShow, season: Int, episode: Int, preferred: String?): List<VideoStreamSource> =
        withContext(Dispatchers.IO) {
            supervisorScope {
                targets(preferred).map { p ->
                    async {
                        runCatching { p.resolveEpisodeStreams(show, season, episode) }
                            .onFailure { Log.e("TvRepo", "${p.name} failed", it) }.getOrDefault(emptyList())
                    }
                }.awaitAll().flatten()
            }
        }
}
