package com.pirachest.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.pirachest.android.R
import kotlinx.coroutines.launch

private enum class Slide { WELCOME, ANIME, MOVIES_TV, YOUTUBE, BOTTOM_BAR }

/**
 * First-launch feature tour. Shown once; [onFinish] is called for both "Skip" and "Get started".
 * The bottom-bar slide is interactive and edits the same setting as Settings → Bottom bar.
 */
@Composable
fun OnboardingScreen(
    navTabs: Set<String>,
    onNavTabsChange: (Set<String>) -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val slides = Slide.entries
    val pager = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == slides.lastIndex

    BackHandler(enabled = pager.currentPage > 0) {
        scope.launch { pager.animateScrollToPage(pager.currentPage - 1) }
    }

    Surface(modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                if (!last) TextButton(onClick = onFinish) { Text("Skip") }
            }

            HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { index ->
                SlideContent(slides[index], navTabs, onNavTabsChange)
            }

            Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                repeat(slides.size) { i ->
                    val selected = i == pager.currentPage
                    val width by animateDpAsState(if (selected) 22.dp else 8.dp, label = "dot")
                    Box(
                        Modifier.padding(horizontal = 3.dp).height(8.dp).width(width).clip(CircleShape)
                            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                    )
                }
            }

            Button(
                onClick = { if (last) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 20.dp).height(54.dp)
            ) { Text(if (last) "Get started" else "Next", fontWeight = FontWeight.SemiBold) }
        }
    }
}

@Composable
private fun SlideContent(slide: Slide, navTabs: Set<String>, onNavTabsChange: (Set<String>) -> Unit) {
    val (icon, title, body) = when (slide) {
        Slide.WELCOME -> Triple(
            Icons.Rounded.AutoAwesome, "Hey, welcome to PiraChest",
            "Anime, movies, TV shows and YouTube videos, all in one app. Here's a quick look around. It won't take long."
        )
        Slide.ANIME -> Triple(
            Icons.Rounded.Movie, "Anime, ready when you are",
            "Search for a show, pick an episode and hit play. If one provider is acting up, switch to another and try again."
        )
        Slide.MOVIES_TV -> Triple(
            Icons.Rounded.LiveTv, "Movies and TV shows",
            "Search or scroll through what's trending, then tap Watch. Whatever you were watching shows up under Recently Watched on Home, so you can jump right back in."
        )
        Slide.YOUTUBE -> Triple(
            Icons.Rounded.PlayCircle, "Save YouTube videos",
            "Paste a link, pick the exact quality you want, or grab just the audio as an MP3. Downloads keep going in the background, and you'll find them in the Downloads tab."
        )
        Slide.BOTTOM_BAR -> Triple(
            Icons.Rounded.Tune, "Your bottom bar, your way",
            "Pick the tabs you actually use. Home and Downloads always stay put, and anything you hide is still one tap away on the Home screen."
        )
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier.size(112.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            if (slide == Slide.WELCOME) {
                Image(painterResource(R.drawable.pirachest_logo), "PiraChest", Modifier.size(72.dp))
            } else {
                Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(54.dp))
            }
        }
        Spacer(Modifier.height(28.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(12.dp))
        Text(body, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)

        if (slide == Slide.BOTTOM_BAR) {
            Spacer(Modifier.height(24.dp))
            BottomBarPreview(navTabs)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                TAB_OPTIONS.take(2).forEach { TabChip(it, it.key in navTabs, navTabs, onNavTabsChange) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
                TAB_OPTIONS.drop(2).forEach { TabChip(it, it.key in navTabs, navTabs, onNavTabsChange) }
            }
            Spacer(Modifier.height(10.dp))
            Text("You can change this later in Settings → Bottom bar.", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (slide == Slide.MOVIES_TV) {
            Spacer(Modifier.height(20.dp))
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Lightbulb, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Can't find the quality or audio you want? Open the provider dropdown on the title page and try a different one.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

private data class TabOption(val key: String, val label: String, val icon: ImageVector)

private val TAB_OPTIONS = listOf(
    TabOption("ANIME", "Anime", Icons.Rounded.Movie),
    TabOption("MOVIES", "Movies", Icons.Rounded.LiveTv),
    TabOption("TV", "TV Shows", Icons.Rounded.Tv),
    TabOption("YOUTUBE", "YouTube", Icons.Rounded.PlayCircle)
)

@Composable
private fun TabChip(option: TabOption, selected: Boolean, navTabs: Set<String>, onNavTabsChange: (Set<String>) -> Unit) {
    FilterChip(
        selected = selected,
        onClick = { onNavTabsChange(if (selected) navTabs - option.key else navTabs + option.key) },
        label = { Text(option.label) },
        leadingIcon = { Icon(option.icon, null, modifier = Modifier.size(18.dp)) }
    )
}

/** A miniature of the real bottom bar that updates live as chips are toggled. */
@Composable
private fun BottomBarPreview(navTabs: Set<String>) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth().animateContentSize()
    ) {
        Row(Modifier.padding(vertical = 10.dp, horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            PreviewItem(Icons.Rounded.Home, "Home", highlighted = true, modifier = Modifier.weight(1f))
            TAB_OPTIONS.filter { it.key in navTabs }.forEach { PreviewItem(it.icon, it.label, false, Modifier.weight(1f)) }
            PreviewItem(Icons.Rounded.Download, "Downloads", false, Modifier.weight(1f))
        }
    }
}

@Composable
private fun PreviewItem(icon: ImageVector, label: String, highlighted: Boolean, modifier: Modifier) {
    val tint = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint, maxLines = 1)
    }
}
