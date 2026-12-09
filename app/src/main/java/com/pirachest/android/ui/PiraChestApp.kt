package com.pirachest.android.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.pirachest.android.R
import com.pirachest.android.feature.anime.AnimeScreen
import com.pirachest.android.feature.movies.MovieScreen
import com.pirachest.android.feature.tv.TvScreen
import androidx.activity.compose.BackHandler
import com.pirachest.android.feature.downloads.DownloadsScreen
import com.pirachest.android.feature.youtube.YouTubeScreen
import com.pirachest.android.feature.youtube.player.DownloadedVideoPlayer
import com.pirachest.android.feature.settings.SettingsScreen
import com.pirachest.android.core.preferences.AppPreferences
import com.pirachest.android.ui.theme.PiraTheme
import androidx.compose.ui.platform.LocalContext
import com.pirachest.android.core.ui.RecentItem
import com.pirachest.android.core.ui.RecentlyWatchedRow
import com.pirachest.android.core.ui.timeAgo
import com.pirachest.android.core.update.UpdateBanner
import com.pirachest.android.feature.movies.data.MovieHistoryEntry
import com.pirachest.android.feature.movies.data.MovieHistoryStore
import com.pirachest.android.feature.tv.data.TvHistoryEntry
import com.pirachest.android.feature.tv.data.TvHistoryStore

private enum class Page(val label: String) {
    HOME("Home"), ANIME("Anime"), YOUTUBE("YouTube"), DOWNLOADS("Downloads"),
    MUSIC("Music"), MANGA("Manga"), MOVIES("Movies"), TV("TV Shows"), GAMES("Games"), SETTINGS("Settings")
}

@Composable
fun PiraChestApp() {
    val context = LocalContext.current
    var themeId by remember { mutableStateOf(AppPreferences.themeId(context)) }
    var themeMode by remember { mutableStateOf(AppPreferences.themeMode(context)) }
    var navTabs by remember { mutableStateOf(AppPreferences.navTabs(context)) }
    var showLibrary by remember { mutableStateOf(AppPreferences.showHomeLibrary(context)) }
    var page by remember { mutableStateOf(Page.HOME) }
    var showOnboarding by remember { mutableStateOf(!AppPreferences.onboardingDone(context)) }
    var playingFile by remember { mutableStateOf<String?>(null) }
    var playingTitle by remember { mutableStateOf<String?>(null) }
    // Set when a "Recently Watched" tile on Home is tapped; the Movies/TV screen consumes it and starts playing.
    var resumeMovie by remember { mutableStateOf<MovieHistoryEntry?>(null) }
    var resumeTv by remember { mutableStateOf<TvHistoryEntry?>(null) }

    val tabStateHolder = rememberSaveableStateHolder()
    // Movies and TV are opened from Home only. A screen's own BackHandler (detail -> list) runs first.
    BackHandler(enabled = page == Page.MOVIES || page == Page.TV || page == Page.SETTINGS) { page = Page.HOME }

    PiraTheme(themeId, themeMode) {

        playingFile?.let { file ->
            Dialog(
                onDismissRequest = { playingFile = null },
                properties = DialogProperties(
                    usePlatformDefaultWidth = false,
                    decorFitsSystemWindows = false
                )
            ) {
                Box(Modifier.fillMaxSize().background(Color.Black)) {
                    DownloadedVideoPlayer(
                        filePath = file,
                        title = playingTitle,
                        modifier = Modifier.fillMaxSize(),
                        onBack = { playingFile = null }
                    )
                }
            }
        }
        Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                if (page == Page.HOME) PiraTopBar(onSettings = { page = Page.SETTINGS })
                else SectionTopBar(page.label, onBack = if (page == Page.SETTINGS) ({ page = Page.HOME }) else null)
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp
                ) {
                    // Home is fixed on the left, Downloads fixed on the right; the rest follow Settings.
                    val barItems = listOf(Page.HOME) +
                        listOf(Page.ANIME, Page.MOVIES, Page.TV, Page.YOUTUBE).filter { it.name in navTabs } +
                        Page.DOWNLOADS
                    barItems.forEach { item ->
                        val icon = when (item) {
                            Page.HOME -> Icons.Rounded.Home
                            Page.ANIME -> Icons.Rounded.Movie
                            Page.MOVIES -> Icons.Rounded.LiveTv
                            Page.TV -> Icons.Rounded.Tv
                            Page.YOUTUBE -> Icons.Rounded.PlayCircle
                            else -> Icons.Rounded.Download
                        }
                        NavigationBarItem(
                            selected = page == item,
                            onClick = { page = item },
                            icon = { Icon(icon, contentDescription = item.label) },
                            label = { Text(item.label, maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        )
                    }
                }
            },
            containerColor = MaterialTheme.colorScheme.background
        ) { padding ->
            Box(Modifier.fillMaxSize()) {
            tabStateHolder.SaveableStateProvider(page.name) {
            when (page) {
                Page.HOME -> HomeScreen(
                    Modifier.padding(padding), showLibrary = showLibrary, onOpen = { page = it },
                    onResumeMovie = { resumeMovie = it; page = Page.MOVIES },
                    onResumeTv = { resumeTv = it; page = Page.TV }
                )
                Page.ANIME -> AnimeScreen(Modifier.padding(padding))
                Page.MOVIES -> MovieScreen(Modifier.padding(padding), resume = resumeMovie, onResumeHandled = { resumeMovie = null })
                Page.TV -> TvScreen(Modifier.padding(padding), resume = resumeTv, onResumeHandled = { resumeTv = null })
                Page.YOUTUBE -> YouTubeScreen(Modifier.padding(padding))
                Page.DOWNLOADS -> DownloadsScreen(
                    Modifier.padding(padding),
                    onPlay = { path, title -> playingTitle = title; playingFile = path }
                )
                Page.SETTINGS -> SettingsScreen(
                    modifier = Modifier.padding(padding),
                    selectedTheme = themeId,
                    themeMode = themeMode,
                    navTabs = navTabs,
                    onNavTabsChange = { navTabs = it; AppPreferences.setNavTabs(context, it) },
                    showHomeLibrary = showLibrary,
                    onShowHomeLibraryChange = { showLibrary = it; AppPreferences.setShowHomeLibrary(context, it) },
                    onThemeChange = { themeId = it; AppPreferences.setThemeId(context, it) },
                    onThemeModeChange = { themeMode = it; AppPreferences.setThemeMode(context, it) }
                )
                else -> ComingSoonScreen(Modifier.padding(padding), page.label)
            }
            }
            // Floats above the content, just over the bottom navigation bar.
            UpdateBanner(Modifier.align(Alignment.BottomCenter).padding(padding).padding(horizontal = 14.dp, vertical = 12.dp))
            }
        }
        // First-launch tour, drawn over everything. Shown once.
        if (showOnboarding) {
            OnboardingScreen(
                navTabs = navTabs,
                onNavTabsChange = { navTabs = it; AppPreferences.setNavTabs(context, it) },
                onFinish = { AppPreferences.setOnboardingDone(context, true); showOnboarding = false }
            )
        }
        }
    }
}

@Composable
private fun PiraTopBar(onSettings: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().height(58.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(R.drawable.pirachest_logo),
                contentDescription = "PiraChest",
                modifier = Modifier.size(34.dp)
            )
            Spacer(Modifier.width(11.dp))
            Text("PiraChest", fontSize = 19.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onSettings) { Icon(Icons.Rounded.Settings, contentDescription = "Settings") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SectionTopBar(title: String, onBack: (() -> Unit)? = null) {
    CenterAlignedTopAppBar(
        navigationIcon = {
            if (onBack != null) IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
        },
        title = {
            Text(
                title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground
        )
    )
}

@Composable
private fun HomeScreen(
    modifier: Modifier,
    showLibrary: Boolean,
    onOpen: (Page) -> Unit,
    onResumeMovie: (MovieHistoryEntry) -> Unit,
    onResumeTv: (TvHistoryEntry) -> Unit
) {
    val context = LocalContext.current
    // Re-read whenever Home is shown again; `refresh` bumps after a tile is removed.
    var refresh by remember { mutableIntStateOf(0) }
    val recents = remember(refresh) {
        val now = System.currentTimeMillis()
        val movies = MovieHistoryStore(context).load().map { e ->
            RecentItem(
                key = "movie:${e.movie.tmdbId}", title = e.movie.title, posterUrl = e.movie.posterUrl,
                badge = if (e.watched) "Watched" else "Resume",
                subtitle = "Movie · ${timeAgo(e.updatedAt, now)}", updatedAt = e.updatedAt, payload = e
            )
        }
        val shows = TvHistoryStore(context).load().map { e ->
            RecentItem(
                key = "tv:${e.show.tmdbId}", title = e.show.name, posterUrl = e.show.posterUrl,
                badge = "S${e.continueSeason} E${e.continueEpisode}",
                subtitle = "TV · ${timeAgo(e.updatedAt, now)}", updatedAt = e.updatedAt, payload = e
            )
        }
        (movies + shows).sortedByDescending { it.updatedAt }.take(15)
    }
    LazyColumn(
        modifier.fillMaxSize().padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Home", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text("Everything in one place.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (recents.isNotEmpty()) item {
            RecentlyWatchedRow(
                items = recents,
                onOpen = { item ->
                    when (val p = item.payload) {
                        is MovieHistoryEntry -> onResumeMovie(p)
                        is TvHistoryEntry -> onResumeTv(p)
                    }
                },
                onRemove = { item ->
                    when (val p = item.payload) {
                        is MovieHistoryEntry -> MovieHistoryStore(context).remove(p.movie.tmdbId)
                        is TvHistoryEntry -> TvHistoryStore(context).remove(p.show.tmdbId)
                    }
                    refresh++
                }
            )
        }
        item { HomeFeature("Anime", "Browse anime and watch", Icons.Rounded.Movie) { onOpen(Page.ANIME) } }
        item { HomeFeature("Movies", "Browse movies and watch in one tap", Icons.Rounded.LiveTv) { onOpen(Page.MOVIES) } }
        item { HomeFeature("TV Shows", "Browse series, pick a season and watch", Icons.Rounded.Tv) { onOpen(Page.TV) } }
        item { HomeFeature("YouTube", "Fetch YouTube video and download media", Icons.Rounded.PlayCircle) { onOpen(Page.YOUTUBE) } }
        if (showLibrary) {
        item {
            Text("Library", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 8.dp, bottom = 1.dp))
        }
        item { ComingSoonRow("Music", "Music discovery and downloads", Icons.Rounded.MusicNote) }
        item { ComingSoonRow("Manga & books", "Reading library", Icons.AutoMirrored.Rounded.MenuBook) }
        item { ComingSoonRow("Live channels", "Live TV channels", Icons.Rounded.LiveTv) }
        item { ComingSoonRow("Games & ROMs", "Games, repacks and emulation", Icons.Rounded.SportsEsports) }
        }
    }
}

@Composable
private fun HomeFeature(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun ComingSoonRow(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
    ) {
        Row(Modifier.padding(horizontal = 15.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(23.dp))
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Medium)
                Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            }
            Text("Coming soon", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun ComingSoonScreen(modifier: Modifier, name: String) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Rounded.Construction, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(38.dp))
            Text(name, style = MaterialTheme.typography.headlineSmall)
            Text("Coming soon", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
