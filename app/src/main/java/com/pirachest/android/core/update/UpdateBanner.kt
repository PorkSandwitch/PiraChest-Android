package com.pirachest.android.core.update

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Floating "update available" card. Checks once per app start; the user picks
 * "Update now" (download + install) or "Later" (hidden for a day).
 */
@Composable
fun UpdateBanner(modifier: Modifier = Modifier, viewModel: UpdateViewModel = viewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.checkOnLaunch() }

    // After the "install unknown apps" screen, carry on with the download automatically.
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) viewModel.onResume() }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    val shown = state
    AnimatedVisibility(
        visible = shown !is UpdateUi.Hidden,
        modifier = modifier,
        enter = slideInVertically { it / 2 } + fadeIn(),
        exit = slideOutVertically { it / 2 } + fadeOut()
    ) {
        val info = when (shown) {
            is UpdateUi.Available -> shown.info
            is UpdateUi.NeedsPermission -> shown.info
            is UpdateUi.Downloading -> shown.info
            is UpdateUi.ReadyToInstall -> shown.info
            is UpdateUi.Failed -> shown.info
            UpdateUi.Hidden -> null
        }
        if (info != null) BannerCard(shown, info, onLater = viewModel::later, onUpdate = viewModel::updateNow)
    }
}

@Composable
private fun BannerCard(state: UpdateUi, info: UpdateInfo, onLater: () -> Unit, onUpdate: () -> Unit) {
    val failed = state is UpdateUi.Failed
    val accent = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(if (failed) Icons.Rounded.ErrorOutline else Icons.Rounded.SystemUpdate, null, tint = accent, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        when (state) {
                            is UpdateUi.Downloading -> "Downloading update…"
                            is UpdateUi.Failed -> "Update failed"
                            is UpdateUi.NeedsPermission -> "Allow installs to continue"
                            is UpdateUi.ReadyToInstall -> "Ready to install"
                            else -> "Update available"
                        },
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold
                    )
                    val size = info.apkSize.takeIf { it > 0 }?.let { " · %.1f MB".format(it / 1_048_576.0) }.orEmpty()
                    Text(
                        when (state) {
                            is UpdateUi.Failed -> state.message
                            is UpdateUi.NeedsPermission -> "Turn on “Allow from this source” for PiraChest, then come back."
                            else -> "PiraChest v${info.versionName}$size"
                        },
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (state is UpdateUi.Available && info.notes.isNotBlank()) {
                Text(
                    info.notes.lineSequence().map { it.trim().trimStart('-', '*', '#', ' ') }.firstOrNull { it.isNotBlank() }.orEmpty(),
                    style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }

            if (state is UpdateUi.Downloading) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                    )
                    Text("${(state.progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onLater) { Text(if (state is UpdateUi.Downloading) "Cancel" else "Later") }
                Spacer(Modifier.width(6.dp))
                if (state !is UpdateUi.Downloading) {
                    Button(onClick = onUpdate, shape = RoundedCornerShape(12.dp)) {
                        Text(
                            when (state) {
                                is UpdateUi.Failed -> "Retry"
                                is UpdateUi.ReadyToInstall -> "Install"
                                else -> "Update now"
                            }
                        )
                    }
                }
            }
        }
    }
}
