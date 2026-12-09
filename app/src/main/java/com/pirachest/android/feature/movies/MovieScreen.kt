package com.pirachest.android.feature.movies

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.pirachest.android.feature.anime.ProviderDropdownSelector
import com.pirachest.android.feature.anime.data.QualityChoice
import com.pirachest.android.feature.movies.player.MoviePlayerOverlay
import com.pirachest.android.core.player.EmbedPlayerScreen
import com.pirachest.android.feature.movies.data.MovieHistoryEntry
import com.pirachest.android.feature.movies.data.MovieItem
import com.pirachest.android.core.ui.RecentItem
import com.pirachest.android.core.ui.RecentlyWatchedRow
import com.pirachest.android.core.ui.timeAgo

@Composable
fun MovieScreen(
    modifier: Modifier = Modifier,
    resume: MovieHistoryEntry? = null,
    onResumeHandled: () -> Unit = {},
    viewModel: MovieViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Keep the "Recently Watched" row in sync with edits made elsewhere (e.g. removed from Home).
    LaunchedEffect(Unit) { viewModel.refreshHistory() }
    // Home's "Recently Watched" row opens this tab and asks us to resume a title.
    LaunchedEffect(resume) {
        if (resume != null) { viewModel.continueWatching(resume); onResumeHandled() }
    }

    DisposableEffect(viewModel) { onDispose { viewModel.cancelPendingWork() } }

    state.activeStream?.let { stream ->
        val movie = state.selected
        Dialog(
            onDismissRequest = viewModel::closePlayer,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                if (stream.isEmbed) {
                    EmbedPlayerScreen(
                        title = movie?.let { m -> m.year?.let { "${m.title} ($it)" } ?: m.title }.orEmpty(),
                        embedUrl = stream.url,
                        playerName = stream.providerName,
                        onEnded = viewModel::onEnded,
                        onClose = viewModel::closePlayer
                    )
                } else {
                    MoviePlayerOverlay(
                        title = movie?.let { m -> m.year?.let { "${m.title} ($it)" } ?: m.title }.orEmpty(),
                        stream = stream,
                        availableStreams = state.availableStreams,
                        providers = state.providers,
                        selectedProviderId = state.selectedProviderId,
                        isResolving = state.isResolving,
                        onSelectProvider = viewModel::selectProvider,
                        onSelectStream = viewModel::selectStream,
                        onEnded = viewModel::onEnded,
                        preferredMaxHeight = state.playingMaxHeight,
                        onClose = viewModel::closePlayer
                    )
                }
            }
        }
        return
    }

    val selected = state.selected
    if (selected != null) {
        BackHandler { viewModel.clearSelected() }
        MovieDetailView(modifier, state, selected, viewModel)
    } else {
        MovieBrowseView(modifier, state, viewModel)
    }
}

@Composable
private fun MovieBrowseView(modifier: Modifier, state: MovieUiState, vm: MovieViewModel) {
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = state.query,
            onValueChange = vm::onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
            placeholder = { Text("Search movies...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (state.query.isNotEmpty()) IconButton(onClick = vm::clearSearch) { Icon(Icons.Default.Close, "Clear") }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.search() })
        )
        if (state.isLoading) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp)) }

        if (state.isSearching) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(140.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(state.searchResults, key = { it.tmdbId }) { m ->
                    PosterCard(m, Modifier.fillMaxWidth()) { vm.select(m) }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(20.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                if (state.continueWatching.isNotEmpty()) item {
                    val now = System.currentTimeMillis()
                    RecentlyWatchedRow(
                        items = state.continueWatching.map { e ->
                            RecentItem(
                                key = "movie:${e.movie.tmdbId}", title = e.movie.title, posterUrl = e.movie.posterUrl,
                                badge = if (e.watched) "Watched" else "Resume",
                                subtitle = listOfNotNull(e.movie.year, timeAgo(e.updatedAt, now).ifBlank { null }).joinToString(" · "),
                                updatedAt = e.updatedAt, payload = e
                            )
                        },
                        onOpen = { vm.continueWatching(it.payload as MovieHistoryEntry) },
                        onRemove = { vm.removeFromHistory(it.payload as MovieHistoryEntry) }
                    )
                }
                val h = state.home
                listOf("Trending This Week" to h.trending, "Popular" to h.popular, "In Theaters" to h.nowPlaying, "Top Rated" to h.topRated)
                    .filter { it.second.isNotEmpty() }
                    .forEach { (title, list) -> item(key = title) { SectionRow(title, list, vm::select) } }
            }
        }
    }
}

@Composable
private fun SectionRow(title: String, items: List<MovieItem>, onSelect: (MovieItem) -> Unit) {
    Column {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { "${title}_${it.tmdbId}" }) { m -> PosterCard(m, Modifier.width(138.dp)) { onSelect(m) } }
        }
    }
}

@Composable
private fun PosterCard(movie: MovieItem, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(190.dp)) {
                AsyncImage(movie.posterUrl, movie.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                movie.rating?.let { r ->
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(bottomStart = 8.dp),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Row(Modifier.padding(horizontal = 6.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, null, tint = Color(0xFFFFC107), modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(2.dp))
                            Text(String.format("%.1f", r), style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
            }
            Column(Modifier.padding(10.dp)) {
                Text(movie.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                movie.year?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun MovieDetailView(modifier: Modifier, state: MovieUiState, movie: MovieItem, vm: MovieViewModel) {
    var expandSynopsis by remember(movie.tmdbId) { mutableStateOf(false) }

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(210.dp)) {
                AsyncImage(movie.backdropUrl ?: movie.posterUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), MaterialTheme.colorScheme.background))))
                FilledTonalIconButton(onClick = vm::clearSelected, modifier = Modifier.padding(12.dp).align(Alignment.TopStart)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
                Row(Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.Bottom) {
                    AsyncImage(movie.posterUrl, movie.title, contentScale = ContentScale.Crop,
                        modifier = Modifier.width(96.dp).height(136.dp).clip(RoundedCornerShape(10.dp)))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(movie.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        if (movie.subtitle.isNotEmpty()) Text(movie.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        movie.rating?.let {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, null, tint = Color(0xFFFFC107), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(String.format("%.1f", it), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        // One-click actions — the whole point of the page.
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = vm::watch, enabled = !state.isResolving, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                    if (state.isResolving) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp)); Text("Finding stream…")
                    } else {
                        Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text("Watch")
                    }
                }
            }
        }

        item {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                state.notice?.let {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Row(Modifier.padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(it, Modifier.weight(1f).padding(vertical = 10.dp), style = MaterialTheme.typography.bodySmall)
                            IconButton(onClick = vm::clearNotice) { Icon(Icons.Default.Close, "Dismiss") }
                        }
                    }
                }
                state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

                if (state.providers.size > 1) {
                    ProviderDropdownSelector(state.providers, state.selectedProviderId, vm::selectProvider)
                }
                if (state.selectedProviderId in setOf("vidrift", "vidora", "vidy", "rivestream") ||
                    state.providers.none { it.id !in setOf("auto", "vidrift", "vidora", "vidy", "rivestream") }) {
                    Text(
                        "Quality, audio and subtitles are inside the player. Can't find the one you want? Try a different provider from the dropdown above.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        QualityChoice.entries.forEach { q ->
                            FilterChip(selected = state.quality == q, onClick = { vm.setQuality(q) }, label = { Text(q.label) })
                        }
                    }
                }
                if (movie.genres.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        movie.genres.forEach { AssistChip(onClick = {}, label = { Text(it) }) }
                    }
                }
                movie.overview?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = if (expandSynopsis) Int.MAX_VALUE else 5,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable { expandSynopsis = !expandSynopsis })
                }
                TextButton(onClick = { vm.setWatched(!state.watched) }) {
                    Icon(if (state.watched) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked, null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.watched) "Watched" else "Mark as watched")
                }
            }
        }
    }
}
