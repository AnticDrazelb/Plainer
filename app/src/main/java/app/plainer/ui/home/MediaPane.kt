package app.plainer.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.plainer.R
import app.plainer.media.MediaState
import app.plainer.media.NowPlaying
import app.plainer.ui.theme.PlainerDimens
import app.plainer.ui.theme.PlainerShapes

@Composable
fun MediaPane(
    state: MediaState,
    positionMs: Long,
    volume: Float,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectSource: (String) -> Unit,
    onOpenMediaApp: () -> Unit,
    onGrantAccess: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier, shape = PlainerShapes.panel, color = MaterialTheme.colorScheme.surface) {
        Row(Modifier.fillMaxSize().padding(16.dp)) {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                when {
                    !state.hasAccess -> PermissionPrompt(onGrantAccess)
                    state.nowPlaying == null -> EmptyState(onOpenMediaApp)
                    else -> NowPlayingContent(
                        state = state,
                        nowPlaying = state.nowPlaying,
                        positionMs = positionMs,
                        onPlayPause = onPlayPause,
                        onNext = onNext,
                        onPrevious = onPrevious,
                        onSeek = onSeek,
                        onSelectSource = onSelectSource,
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            VolumeBar(
                level = volume,
                onChange = onVolumeChange,
                modifier = Modifier.fillMaxHeight().width(18.dp),
            )
        }
    }
}

@Composable
private fun NowPlayingContent(
    state: MediaState,
    nowPlaying: NowPlaying,
    positionMs: Long,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onSelectSource: (String) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val artSize = minOf(maxWidth * 0.62f, maxHeight * 0.44f)

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SourceSelector(
                current = nowPlaying.appLabel,
                sources = state.sources,
                onSelect = onSelectSource,
            )

            Spacer(Modifier.height(18.dp))

            AlbumArt(nowPlaying, artSize.coerceAtLeast(96.dp))

            Spacer(Modifier.height(18.dp))

            Text(
                text = nowPlaying.title.ifBlank { stringResource(R.string.nothing_playing) },
                style = MaterialTheme.typography.headlineSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            if (nowPlaying.artist.isNotBlank()) {
                Text(
                    text = nowPlaying.artist,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                )
            }

            if (nowPlaying.duration > 0L) {
                SeekBar(
                    positionMs = positionMs,
                    durationMs = nowPlaying.duration,
                    accent = nowPlaying.accent ?: MaterialTheme.colorScheme.primary,
                    enabled = nowPlaying.canSeek,
                    onSeek = onSeek,
                    modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                )
            }

            Spacer(Modifier.weight(1f))

            TransportRow(
                isPlaying = nowPlaying.isPlaying,
                canSkipNext = nowPlaying.canSkipNext,
                canSkipPrevious = nowPlaying.canSkipPrevious,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onPrevious = onPrevious,
            )

            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SourceSelector(
    current: String,
    sources: List<app.plainer.media.MediaSource>,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(enabled = sources.size > 1) { expanded = true }
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = current,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (sources.size > 1) {
                Icon(Icons.Rounded.ExpandMore, contentDescription = "Change source")
            }
        }

        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            sources.forEach { source ->
                DropdownMenuItem(
                    text = { Text(source.label, style = MaterialTheme.typography.bodyLarge) },
                    onClick = {
                        expanded = false
                        onSelect(source.packageName)
                    },
                )
            }
        }
    }
}

@Composable
private fun AlbumArt(nowPlaying: NowPlaying, size: androidx.compose.ui.unit.Dp) {
    val accent = nowPlaying.accent
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(18.dp))
            .background(
                accent?.copy(alpha = 0.25f) ?: MaterialTheme.colorScheme.surfaceVariant
            ),
        contentAlignment = Alignment.Center,
    ) {
        val art = nowPlaying.art
        if (art != null) {
            Image(
                bitmap = art,
                contentDescription = nowPlaying.album.ifBlank { nowPlaying.title },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size * 0.4f),
            )
        }
    }
}

@Composable
private fun TransportRow(
    isPlaying: Boolean,
    canSkipNext: Boolean,
    canSkipPrevious: Boolean,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TransportButton(
            icon = Icons.Rounded.SkipPrevious,
            description = "Previous",
            enabled = canSkipPrevious,
            onClick = onPrevious,
        )
        Spacer(Modifier.width(24.dp))
        TransportButton(
            icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            description = if (isPlaying) "Pause" else "Play",
            enabled = true,
            large = true,
            onClick = onPlayPause,
        )
        Spacer(Modifier.width(24.dp))
        TransportButton(
            icon = Icons.Rounded.SkipNext,
            description = "Next",
            enabled = canSkipNext,
            onClick = onNext,
        )
    }
}

@Composable
private fun TransportButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
    large: Boolean = false,
) {
    val size = if (large) PlainerDimens.transportButton else 56.dp
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
            modifier = Modifier.size(if (large) 46.dp else 38.dp),
        )
    }
}

@Composable
private fun SeekBar(
    positionMs: Long,
    durationMs: Long,
    accent: Color,
    enabled: Boolean,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var widthPx by remember { mutableStateOf(1) }
    val fraction = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f

    Column(modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(PlainerShapes.pill)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .onSizeChanged { widthPx = it.width.coerceAtLeast(1) }
                .pointerInput(enabled, durationMs) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        onSeek((offset.x / widthPx * durationMs).toLong().coerceIn(0L, durationMs))
                    }
                },
        ) {
            if (fraction > 0f) {
                Box(
                    Modifier
                        .fillMaxWidth(fraction)
                        .fillMaxHeight()
                        .clip(PlainerShapes.pill)
                        .background(accent),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                formatDuration(positionMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                formatDuration(durationMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Vertical volume slider, mirroring the physical knob most units also have. */
@Composable
private fun VolumeBar(level: Float, onChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    var heightPx by remember { mutableStateOf(1) }

    fun fractionFor(y: Float): Float = (1f - (y / heightPx)).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .clip(PlainerShapes.pill)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .onSizeChanged { heightPx = it.height.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectTapGestures { offset -> onChange(fractionFor(offset.y)) }
            }
            .pointerInput(Unit) {
                detectVerticalDragGestures { change, _ -> onChange(fractionFor(change.position.y)) }
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        val filled = level.coerceIn(0f, 1f)
        if (filled > 0f) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(filled)
                    .clip(PlainerShapes.pill)
                    .background(Color.White),
            )
        }
    }
}

@Composable
private fun EmptyState(onOpenMediaApp: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(56.dp),
        )
        Text(
            text = stringResource(R.string.nothing_playing),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 12.dp),
        )
        Text(
            text = stringResource(R.string.tap_a_media_app),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onOpenMediaApp, modifier = Modifier.padding(top = 18.dp)) {
            Text("Open media app")
        }
    }
}

@Composable
private fun PermissionPrompt(onGrantAccess: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(R.string.media_access_rationale),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onGrantAccess, modifier = Modifier.padding(top = 18.dp)) {
            Text(stringResource(R.string.grant_media_access))
        }
    }
}
