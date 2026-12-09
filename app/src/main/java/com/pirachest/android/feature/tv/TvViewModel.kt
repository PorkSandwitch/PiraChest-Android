package com.pirachest.android.feature.tv

import android.app.Application
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pirachest.android.core.preferences.AppPreferences
import com.pirachest.android.feature.anime.ProviderOption
import com.pirachest.android.feature.anime.data.AudioChoice
import com.pirachest.android.feature.anime.data.QualityChoice
import com.pirachest.android.feature.anime.data.StreamPicker
import com.pirachest.android.feature.anime.data.VideoStreamSource
import com.pirachest.android.feature.tv.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class TvUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val home: TvHomeSections = TvHomeSections(),
    val searchResults: List<TvShow> = emptyList(),
    val selected: TvShow? = null,
    val season: Int = 1,
    val episodes: List<TvEpisode> = emptyList(),
    val isLoadingEpisodes: Boolean = false,
    val watched: Set<String> = emptySet(),
    val providers: List<ProviderOption> = emptyList(),
    val selectedProviderId: String = "auto",
    val quality: QualityChoice = QualityChoice.BEST,
    val resolving: TvEpisode? = null,
    val playing: TvEpisode? = null,
    val activeStream: VideoStreamSource? = null,
    val availableStreams: List<VideoStreamSource> = emptyList(),
    val playingMaxHeight: Int? = null,
    val continueWatching: List<TvHistoryEntry> = emptyList()
)

class TvViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = TvRepository(application)
    private val history = TvHistoryStore(application)
    private val episodeCache = mutableMapOf<String, List<TvEpisode>>()
    private var searchJob: Job? = null
    private var debounceJob: Job? = null
    private var detailJob: Job? = null
    private var episodesJob: Job? = null
    private var resolveJob: Job? = null
    private var resolveRequest = 0L
    /** Set when we need to start playing as soon as a season's episodes arrive (Continue / next season). */
    private var pendingPlay: Pair<Int, Int>? = null

    private val _ui = MutableStateFlow(
        TvUiState(
            providers = listOf(ProviderOption("auto", "All Providers (Auto)")) + repository.streamProviders.map { ProviderOption(it.id, it.name) },
            quality = QualityChoice.fromId(AppPreferences.tvQuality(application)),
            continueWatching = history.load()
        )
    )
    val uiState: StateFlow<TvUiState> = _ui.asStateFlow()

    init { loadHome() }

    fun loadHome() {
        viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, error = null) }
            repository.getHomeSections()
                .onSuccess { s -> _ui.update { it.copy(isLoading = false, home = s) } }
                .onFailure { e -> _ui.update { it.copy(isLoading = false, error = "Catalog error: ${e.message}") } }
        }
    }

    fun onQueryChange(q: String) {
        _ui.update { it.copy(query = q, isSearching = q.isNotBlank(), error = null) }
        debounceJob?.cancel()
        if (q.isBlank()) {
            searchJob?.cancel()
            _ui.update { it.copy(isLoading = false, searchResults = emptyList()) }
            return
        }
        debounceJob = viewModelScope.launch { delay(400); runSearch(q.trim()) }
    }

    fun clearSearch() {
        debounceJob?.cancel()
        searchJob?.cancel()
        _ui.update { it.copy(query = "", isSearching = false, isLoading = false, searchResults = emptyList(), error = null) }
    }

    /** Called by the keyboard's Search key: skips the debounce and searches right now. */
    fun search() {
        val q = _ui.value.query.trim()
        if (q.isEmpty()) return clearSearch()
        debounceJob?.cancel()
        runSearch(q)
    }

    private fun runSearch(q: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _ui.update { it.copy(isLoading = true, isSearching = true, error = null) }
            var result = repository.search(q)
            if (result.isFailure) { delay(600); result = repository.search(q) } // one retry for flaky networks
            // Ignore the answer if the user has typed something else in the meantime.
            if (_ui.value.query.trim() != q) return@launch
            result
                .onSuccess { r -> _ui.update { it.copy(isLoading = false, searchResults = r, error = if (r.isEmpty()) "No shows found for \"$q\"" else null) } }
                .onFailure { e -> _ui.update { it.copy(isLoading = false, searchResults = emptyList(), error = "Search failed: ${e.message ?: "check your connection"}") } }
        }
    }

    fun select(show: TvShow, startSeason: Int = 1) {
        _ui.update {
            it.copy(selected = show, season = startSeason, episodes = emptyList(), isLoadingEpisodes = true,
                watched = history.watchedFor(show.tmdbId), error = null, notice = null)
        }
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            val full = repository.details(show).getOrNull() ?: show
            if (_ui.value.selected?.tmdbId != show.tmdbId) return@launch
            _ui.update { it.copy(selected = full) }
            val season = startSeason.takeIf { s -> full.seasons.isEmpty() || full.seasons.any { it.number == s } }
                ?: full.seasons.first().number
            selectSeason(season)
        }
    }

    fun selectSeason(season: Int) {
        val show = _ui.value.selected ?: return
        val key = "${show.tmdbId}|$season"
        _ui.update { it.copy(season = season, error = null) }
        episodeCache[key]?.let { cached ->
            _ui.update { it.copy(episodes = cached, isLoadingEpisodes = false) }
            consumePending(cached)
            return
        }
        _ui.update { it.copy(episodes = emptyList(), isLoadingEpisodes = true) }
        episodesJob?.cancel()
        episodesJob = viewModelScope.launch {
            repository.episodes(show.tmdbId, season)
                .onSuccess { list ->
                    episodeCache[key] = list
                    if (_ui.value.selected?.tmdbId == show.tmdbId && _ui.value.season == season) {
                        _ui.update { it.copy(episodes = list, isLoadingEpisodes = false, error = if (list.isEmpty()) "No episodes listed for this season." else null) }
                        consumePending(list)
                    }
                }
                .onFailure { e -> _ui.update { it.copy(isLoadingEpisodes = false, error = "Failed to load episodes: ${e.message}") } }
        }
    }

    private fun consumePending(list: List<TvEpisode>) {
        val (s, e) = pendingPlay ?: return
        pendingPlay = null
        val show = _ui.value.selected ?: return
        val target = list.firstOrNull { it.season == s && it.number == e }
        when {
            target != null -> play(target)
            // Past the end of this season: roll into the next one.
            show.seasons.any { it.number == s + 1 } -> { pendingPlay = (s + 1) to 1; selectSeason(s + 1) }
            else -> list.firstOrNull()?.let(::play)
        }
    }

    fun clearSelected() {
        detailJob?.cancel(); episodesJob?.cancel(); pendingPlay = null; closePlayer()
        _ui.update { it.copy(selected = null, episodes = emptyList(), isLoadingEpisodes = false, error = null, notice = null) }
    }

    fun cancelPendingWork() { searchJob?.cancel(); debounceJob?.cancel(); detailJob?.cancel(); episodesJob?.cancel(); closePlayer() }

    fun setQuality(q: QualityChoice) {
        AppPreferences.setTvQuality(getApplication(), q.id)
        _ui.update { it.copy(quality = q) }
    }

    fun selectProvider(id: String) {
        if (_ui.value.selectedProviderId == id) return
        _ui.update { it.copy(selectedProviderId = id, error = null) }
        _ui.value.playing?.let(::play)
    }

    fun setWatched(ep: TvEpisode, watched: Boolean) {
        val show = _ui.value.selected ?: return
        history.setWatched(show, ep.season, ep.number, watched)
        _ui.update { it.copy(watched = history.watchedFor(show.tmdbId), continueWatching = history.load()) }
    }

    fun onEpisodeEnded() { _ui.value.playing?.let { setWatched(it, true) } }

    fun onEmbedEpisodeChanged(season: Int, episode: Int) {
        val show = _ui.value.selected ?: return
        val current = _ui.value.episodes.firstOrNull { it.season == season && it.number == episode }
            ?: TvEpisode(season = season, number = episode, title = "Episode $episode")
        history.recordStarted(show, season, episode)
        _ui.update {
            it.copy(
                season = season,
                playing = current,
                resolving = null,
                continueWatching = history.load()
            )
        }
    }

    fun refreshHistory() = _ui.update { it.copy(continueWatching = history.load()) }

    fun removeFromHistory(e: TvHistoryEntry) {
        history.remove(e.show.tmdbId)
        _ui.update { it.copy(continueWatching = history.load()) }
    }

    fun continueWatching(e: TvHistoryEntry) {
        pendingPlay = e.continueSeason to e.continueEpisode
        select(e.show, e.continueSeason)
    }

    /** The big Watch button: resume where you left off, else play S1E1. */
    fun watchOrContinue() {
        val show = _ui.value.selected ?: return
        val entry = history.load().firstOrNull { it.show.tmdbId == show.tmdbId }
        if (entry == null) {
            val first = show.seasons.firstOrNull()?.number ?: 1
            pendingPlay = first to 1
            selectSeason(first)
        } else {
            pendingPlay = entry.continueSeason to entry.continueEpisode
            selectSeason(entry.continueSeason)
        }
    }

    private fun toast(msg: String) = Toast.makeText(getApplication<Application>(), msg, Toast.LENGTH_LONG).show()

    fun play(ep: TvEpisode) {
        val snap = _ui.value
        val show = snap.selected ?: return
        if (repository.streamProviders.isEmpty()) {
            _ui.update { it.copy(error = "No stream providers configured. Add one in TvProviders.kt.") }
            return
        }
        val quality = snap.quality
        val request = ++resolveRequest
        history.recordStarted(show, ep.season, ep.number)
        resolveJob?.cancel()
        _ui.update {
            it.copy(resolving = ep, playing = ep, activeStream = null, availableStreams = emptyList(),
                playingMaxHeight = quality.maxHeight, continueWatching = history.load(), error = null)
        }
        resolveJob = viewModelScope.launch {
            try {
                var gotAny = false
                withTimeoutOrNull(60_000L) {
                    repository.resolveStreamsProgressive(show, ep.season, ep.number, snap.selectedProviderId).collect { batch ->
                        if (request != resolveRequest || batch.isEmpty()) return@collect
                        val merged = (_ui.value.availableStreams + batch).distinctBy { it.url }
                        val pick = StreamPicker.choose(merged, AudioChoice.SUB, quality) ?: return@collect
                        val first = !gotAny
                        gotAny = true
                        _ui.update {
                            it.copy(resolving = null, availableStreams = merged,
                                activeStream = if (first) pick.stream else it.activeStream, error = null)
                        }
                    }
                }
                if (request != resolveRequest) return@launch
                if (!gotAny) _ui.update { it.copy(resolving = null, playing = null, error = "No stream found for ${show.name} ${ep.code}") }
                else StreamPicker.choose(_ui.value.availableStreams, AudioChoice.SUB, quality)?.note?.let(::toast)
            } catch (c: CancellationException) {
                throw c
            } catch (e: Throwable) {
                if (request == resolveRequest)
                    _ui.update { it.copy(resolving = null, playing = null, error = "Could not load ${ep.code}: ${e.message ?: "Unknown error"}") }
            }
        }
    }

    fun playNext() {
        val cur = _ui.value.playing ?: return
        val next = _ui.value.episodes.filter { it.number > cur.number }.minByOrNull { it.number }
        if (next != null) { play(next); return }
        val show = _ui.value.selected ?: return
        if (show.seasons.any { it.number == cur.season + 1 }) {
            closePlayer()
            pendingPlay = (cur.season + 1) to 1
            selectSeason(cur.season + 1)
        }
    }

    val hasNext: Boolean
        get() {
            val s = _ui.value
            val cur = s.playing ?: return false
            return s.episodes.any { it.number > cur.number } || s.selected?.seasons?.any { it.number == cur.season + 1 } == true
        }

    fun selectStream(s: VideoStreamSource) = _ui.update { it.copy(activeStream = s) }

    fun closePlayer() {
        ++resolveRequest
        resolveJob?.cancel()
        _ui.update { it.copy(activeStream = null, availableStreams = emptyList(), resolving = null, playing = null) }
    }

    fun clearNotice() = _ui.update { it.copy(notice = null) }
}
