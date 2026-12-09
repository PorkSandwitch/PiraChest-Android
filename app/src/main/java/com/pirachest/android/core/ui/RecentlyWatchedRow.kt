package com.pirachest.android.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage

/** One tile in a "Recently Watched" row. [payload] carries the original history entry back to the caller. */
data class RecentItem(
    val key: String,
    val title: String,
    val posterUrl: String?,
    /** Short label drawn on the poster, e.g. "S2 E5" or "Watched". */
    val badge: String?,
    /** Small muted line under the title, e.g. "TV · 2h ago". */
    val subtitle: String,
    val updatedAt: Long,
    val payload: Any? = null
)

@Composable
fun RecentlyWatchedRow(
    items: List<RecentItem>,
    onOpen: (RecentItem) -> Unit,
    onRemove: (RecentItem) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Recently Watched"
) {
    if (items.isEmpty()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(items, key = { it.key }) { item ->
                Column(
                    Modifier.width(128.dp).clip(RoundedCornerShape(14.dp)).clickable { onOpen(item) },
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        AsyncImage(item.posterUrl, item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        // Bottom scrim so the badge stays readable on bright posters.
                        Box(
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth().aspectRatio(2.4f)
                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))))
                        )
                        Surface(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = CircleShape,
                            modifier = Modifier.align(Alignment.TopEnd).padding(5.dp).size(26.dp)
                        ) {
                            IconButton(onClick = { onRemove(item) }, modifier = Modifier.size(26.dp)) {
                                Icon(Icons.Default.Close, "Remove from history", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                        Row(
                            Modifier.align(Alignment.BottomStart).padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            item.badge?.let {
                                Text(
                                    it, color = Color.White, style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        item.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        item.subtitle, style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** "Just now", "5m ago", "3h ago", "Yesterday", "4d ago", or a short date for anything older. */
fun timeAgo(millis: Long, now: Long = System.currentTimeMillis()): String {
    if (millis <= 0L) return ""
    val minutes = ((now - millis) / 60_000L).coerceAtLeast(0)
    return when {
        minutes < 1 -> "Just now"
        minutes < 60 -> "${minutes}m ago"
        minutes < 24 * 60 -> "${minutes / 60}h ago"
        minutes < 48 * 60 -> "Yesterday"
        minutes < 14 * 24 * 60 -> "${minutes / (24 * 60)}d ago"
        else -> java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault()).format(java.util.Date(millis))
    }
}
