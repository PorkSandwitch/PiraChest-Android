package com.pirachest.android.feature.tv

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import com.pirachest.android.feature.tv.data.TvEpisode
import com.pirachest.android.feature.tv.data.TvHistoryEntry
import com.pirachest.android.feature.tv.data.TvShow
import com.pirachest.android.core.ui.RecentItem
import com.pirachest.android.core.ui.RecentlyWatchedRow
import com.pirachest.android.core.ui.timeAgo
import com.pirachest.android.feature.tv.data.epKey
import com.pirachest.android.feature.tv.player.TvPlayerOverlay
import com.pirachest.android.core.player.EmbedPlayerScreen

@Composable
fun TvScreen(
    modifier: Modifier = Modifier,
    resume: TvHistoryEntry? = null,
    onResumeHandled: () -> Unit = {},
    viewModel: TvViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refreshHistory() }
    LaunchedEffect(resume) {
        if (resume != null) { viewModel.continueWatching(resume); onResumeHandled() }
    }
    DisposableEffect(viewModel) { onDispose { viewModel.cancelPendingWork() } }

    state.activeStream?.let { stream ->
        val ep = state.playing
        Dialog(
            onDismissRequest = viewModel::closePlayer,
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                if (stream.isEmbed) {
                    EmbedPlayerScreen(
                        title = "${state.selected?.name.orEmpty()} • ${ep?.code.orEmpty()} ${ep?.title.orEmpty()}".trim(),
                        embedUrl = stream.url,
                        playerName = stream.providerName,
                        onEnded = viewModel::onEpisodeEnded,
                        onEpisodeChanged = viewModel::onEmbedEpisodeChanged,
                        onClose = viewModel::closePlayer
                    )
                } else {
                    TvPlayerOverlay(
                        title = "${state.selected?.name.orEmpty()} • ${ep?.code.orEmpty()} ${ep?.title.orEmpty()}".trim(),
                        stream = stream,
                        availableStreams = state.availableStreams,
                        providers = state.providers,
                        selectedProviderId = state.selectedProviderId,
                        resolvingLabel = state.resolving?.code,
                        onSelectProvider = viewModel::selectProvider,
                        onSelectStream = viewModel::selectStream,
                        onNextEpisode = if (viewModel.hasNext) viewModel::playNext else null,
                        onEnded = viewModel::onEpisodeEnded,
                        preferredMaxHeight = state.playingMaxHeight,
                        onClose = viewModel::closePlayer
                    )
                }
            }
        }
        return
    }

    val show = state.selected
    if (show != null) {
        BackHandler { viewModel.clearSelected() }
        TvDetailView(modifier, state, show, viewModel)
    } else {
        TvBrowseView(modifier, state, viewModel)
    }
}

@Composable
private fun TvBrowseView(modifier: Modifier, state: TvUiState, vm: TvViewModel) {
    Column(modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        OutlinedTextField(
            value = state.query, onValueChange = vm::onQueryChange,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 12.dp),
            placeholder = { Text("Search TV shows...") }, singleLine = true, shape = RoundedCornerShape(14.dp),
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = { if (state.query.isNotEmpty()) IconButton(onClick = vm::clearSearch) { Icon(Icons.Default.Close, "Clear") } },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { vm.search() })
        )
        if (state.isLoading) Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(vertical = 8.dp)) }

        if (state.isSearching) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(140.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(bottom = 24.dp)
            ) { items(state.searchResults, key = { it.tmdbId }) { s -> ShowCard(s, Modifier.fillMaxWidth()) { vm.select(s) } } }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(20.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
                if (state.continueWatching.isNotEmpty()) item {
                    val now = System.currentTimeMillis()
                    RecentlyWatchedRow(
                        items = state.continueWatching.map { e ->
                            RecentItem(
                                key = "tv:${e.show.tmdbId}", title = e.show.name, posterUrl = e.show.posterUrl,
                                badge = "S${e.continueSeason} E${e.continueEpisode}",
                                subtitle = listOfNotNull(if (e.lastWatched) "Up next" else "Resume", timeAgo(e.updatedAt, now).ifBlank { null }).joinToString(" · "),
                                updatedAt = e.updatedAt, payload = e
                            )
                        },
                        onOpen = { vm.continueWatching(it.payload as TvHistoryEntry) },
                        onRemove = { vm.removeFromHistory(it.payload as TvHistoryEntry) }
                    )
                }
                val h = state.home
                listOf("Trending This Week" to h.trending, "Popular" to h.popular, "On The Air" to h.onTheAir, "Top Rated" to h.topRated)
                    .filter { it.second.isNotEmpty() }
                    .forEach { (title, list) ->
                        item(key = title) {
                            Column {
                                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 10.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    items(list, key = { "${title}_${it.tmdbId}" }) { s -> ShowCard(s, Modifier.width(138.dp)) { vm.select(s) } }
                                }
                            }
                        }
                    }
            }
        }
    }
}

@Composable
private fun ShowCard(show: TvShow, modifier: Modifier, onClick: () -> Unit) {
    Card(
        modifier = modifier.clickable(onClick = onClick), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column {
            Box(Modifier.fillMaxWidth().height(190.dp)) {
                AsyncImage(show.posterUrl, show.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                show.rating?.let { r ->
                    Surface(color = Color.Black.copy(alpha = 0.72f), shape = RoundedCornerShape(bottomStart = 8.dp), modifier = Modifier.align(Alignment.TopEnd)) {
                        Row(Modifier.padding(horizontal = 6.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Star, null, tint = Color(0xFFFFC107), modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(2.dp))
                            Text(String.format("%.1f", r), style = MaterialTheme.typography.labelSmall, color = Color.White)
                        }
                    }
                }
            }
            Column(Modifier.padding(10.dp)) {
                Text(show.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                show.year?.let { Spacer(Modifier.height(4.dp)); Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
    }
}

@Composable
private fun TvDetailView(modifier: Modifier, state: TvUiState, show: TvShow, vm: TvViewModel) {
    var expandSynopsis by remember(show.tmdbId) { mutableStateOf(false) }
    val hasHistory = state.continueWatching.any { it.show.tmdbId == show.tmdbId }

    LazyColumn(modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Box(Modifier.fillMaxWidth().height(210.dp)) {
                AsyncImage(show.backdropUrl ?: show.posterUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), MaterialTheme.colorScheme.background))))
                FilledTonalIconButton(onClick = vm::clearSelected, modifier = Modifier.padding(12.dp).align(Alignment.TopStart)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
                Row(Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.Bottom) {
                    AsyncImage(show.posterUrl, show.name, contentScale = ContentScale.Crop, modifier = Modifier.width(96.dp).height(136.dp).clip(RoundedCornerShape(10.dp)))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(show.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOfNotNull(show.year, show.seasons.size.takeIf { it > 0 }?.let { "$it seasons" }).joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = vm::watchOrContinue, enabled = state.resolving == null, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(12.dp)) {
                    if (state.resolving != null) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                        Spacer(Modifier.width(8.dp)); Text("Finding stream…")
                    } else {
                        Icon(Icons.Default.PlayArrow, null); Spacer(Modifier.width(6.dp)); Text(if (hasHistory) "Continue" else "Watch")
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
                if (state.providers.size > 1) ProviderDropdownSelector(state.providers, state.selectedProviderId, vm::selectProvider)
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
                show.overview?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = if (expandSynopsis) Int.MAX_VALUE else 4,
                        overflow = TextOverflow.Ellipsis, modifier = Modifier.clickable { expandSynopsis = !expandSynopsis })
                }
                if (show.seasons.isNotEmpty()) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        show.seasons.forEach { s -> FilterChip(selected = state.season == s.number, onClick = { vm.selectSeason(s.number) }, label = { Text("S${s.number}") }) }
                    }
                }
                if (state.isLoadingEpisodes) Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
        }
        items(state.episodes, key = { "${it.season}_${it.number}" }) { ep ->
            EpisodeRow(ep, epKey(ep.season, ep.number) in state.watched, state.resolving == ep, vm)
        }
    }
}

@Composable
private fun EpisodeRow(ep: TvEpisode, watched: Boolean, resolving: Boolean, vm: TvViewModel) {
    Row(
        Modifier.fillMaxWidth().clickable { vm.play(ep) }.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.width(112.dp).height(64.dp).clip(RoundedCornerShape(8.dp)).background(MaterialTheme.colorScheme.surfaceVariant)) {
            AsyncImage(ep.stillUrl, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            if (resolving) CircularProgressIndicator(Modifier.align(Alignment.Center).size(22.dp), strokeWidth = 2.dp)
            else Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.align(Alignment.Center).background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(50)))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("${ep.number}. ${ep.title}", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(ep.airDate, ep.runtimeMinutes?.let { "${it}m" }).joinToString(" • "),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = { vm.setWatched(ep, !watched) }) {
            Icon(if (watched) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked, "Toggle watched",
                tint = if (watched) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
