package com.pirachest.android.feature.movies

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
import com.pirachest.android.feature.movies.data.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

data class MovieUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val home: MovieHomeSections = MovieHomeSections(),
    val searchResults: List<MovieItem> = emptyList(),
    val selected: MovieItem? = null,
    val watched: Boolean = false,
    val providers: List<ProviderOption> = emptyList(),
    val selectedProviderId: String = "auto",
    val quality: QualityChoice = QualityChoice.BEST,
    val isResolving: Boolean = false,
    val activeStream: VideoStreamSource? = null,
    val availableStreams: List<VideoStreamSource> = emptyList(),
    val playingMaxHeight: Int? = null,
    val continueWatching: List<MovieHistoryEntry> = emptyList()
)

class MovieViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MovieRepository(application)
    private val history = MovieHistoryStore(application)
    private var searchJob: Job? = null
    private var debounceJob: Job? = null
    private var detailJob: Job? = null
    private var resolveJob: Job? = null
    private var resolveRequest = 0L

    private val _ui = MutableStateFlow(
        MovieUiState(
            providers = listOf(ProviderOption("auto", "All Providers (Auto)")) +
                repository.streamProviders.map { ProviderOption(it.id, it.name) },
            quality = QualityChoice.fromId(AppPreferences.movieQuality(application)),
            continueWatching = history.load()
        )
    )
    val uiState: StateFlow<MovieUiState> = _ui.asStateFlow()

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
                .onSuccess { r -> _ui.update { it.copy(isLoading = false, searchResults = r, error = if (r.isEmpty()) "No movies found for \"$q\"" else null) } }
                .onFailure { e -> _ui.update { it.copy(isLoading = false, searchResults = emptyList(), error = "Search failed: ${e.message ?: "check your connection"}") } }
        }
    }

    fun select(movie: MovieItem) {
        _ui.update { it.copy(selected = movie, watched = history.isWatched(movie.tmdbId), error = null, notice = null) }
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            repository.details(movie).onSuccess { full ->
                _ui.update { if (it.selected?.tmdbId == full.tmdbId) it.copy(selected = full) else it }
            }
        }
    }

    fun clearSelected() {
        detailJob?.cancel()
        closePlayer()
        _ui.update { it.copy(selected = null, error = null, notice = null) }
    }

    fun cancelPendingWork() {
        searchJob?.cancel(); debounceJob?.cancel(); detailJob?.cancel(); closePlayer()
    }

    fun selectProvider(id: String) {
        if (_ui.value.selectedProviderId == id) return
        _ui.update { it.copy(selectedProviderId = id, error = null) }
        if (_ui.value.activeStream != null || _ui.value.isResolving) watch()
    }

    fun setQuality(q: QualityChoice) {
        AppPreferences.setMovieQuality(getApplication(), q.id)
        _ui.update { it.copy(quality = q) }
    }

    fun setWatched(watched: Boolean) {
        val m = _ui.value.selected ?: return
        history.setWatched(m, watched)
        _ui.update { it.copy(watched = watched, continueWatching = history.load()) }
    }

    fun removeFromHistory(e: MovieHistoryEntry) {
        history.remove(e.movie.tmdbId)
        _ui.update { it.copy(continueWatching = history.load()) }
    }

    fun continueWatching(e: MovieHistoryEntry) { select(e.movie); watch() }

    fun refreshHistory() = _ui.update { it.copy(continueWatching = history.load()) }

    fun onEnded() = setWatched(true)

    private fun toast(msg: String) = Toast.makeText(getApplication<Application>(), msg, Toast.LENGTH_LONG).show()

    fun watch() {
        val snap = _ui.value
        val movie = snap.selected ?: return
        if (repository.streamProviders.isEmpty()) {
            _ui.update { it.copy(error = "No stream providers configured. Add one in MovieProviders.kt.") }
            return
        }
        val quality = snap.quality
        val request = ++resolveRequest
        history.recordStarted(movie)
        resolveJob?.cancel()
        _ui.update {
            it.copy(isResolving = true, activeStream = null, availableStreams = emptyList(),
                playingMaxHeight = quality.maxHeight, continueWatching = history.load(), error = null)
        }
        resolveJob = viewModelScope.launch {
            try {
                var gotAny = false
                withTimeoutOrNull(60_000L) {
                    repository.resolveStreamsProgressive(movie, snap.selectedProviderId).collect { batch ->
                        if (request != resolveRequest || batch.isEmpty()) return@collect
                        val merged = (_ui.value.availableStreams + batch).distinctBy { it.url }
                        val pick = StreamPicker.choose(merged, AudioChoice.SUB, quality) ?: return@collect
                        val first = !gotAny
                        gotAny = true
                        _ui.update {
                            it.copy(isResolving = false, availableStreams = merged,
                                activeStream = if (first) pick.stream else it.activeStream, error = null)
                        }
                    }
                }
                if (request != resolveRequest) return@launch
                if (!gotAny) {
                    _ui.update { it.copy(isResolving = false, error = "No stream found for ${movie.title}") }
                } else {
                    StreamPicker.choose(_ui.value.availableStreams, AudioChoice.SUB, quality)?.note?.let(::toast)
                }
            } catch (c: CancellationException) {
                throw c
            } catch (e: Throwable) {
                if (request == resolveRequest)
                    _ui.update { it.copy(isResolving = false, error = "Could not load ${movie.title}: ${e.message ?: "Unknown error"}") }
            }
        }
    }

    fun selectStream(s: VideoStreamSource) = _ui.update { it.copy(activeStream = s) }

    fun closePlayer() {
        ++resolveRequest
        resolveJob?.cancel()
        _ui.update { it.copy(activeStream = null, availableStreams = emptyList(), isResolving = false) }
    }

    fun clearNotice() = _ui.update { it.copy(notice = null) }
}
