/*
 * ArchiveTune (2026) — Spotify Now Playing Design Style for ExTunes
 * Portrait & Landscape 2-column support + dynamic album gradient + CanvasArtworkPlayer + Spotify controls
 * GPL-3.0 License
 */

package moe.rukamori.archivetune.ui.player

import androidx.annotation.OptIn
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.canvas.CanvasSource
import moe.rukamori.archivetune.db.entities.FormatEntity
import moe.rukamori.archivetune.db.entities.codecLabel
import moe.rukamori.archivetune.db.entities.formattedBitrate
import moe.rukamori.archivetune.extensions.togglePlayPause
import moe.rukamori.archivetune.models.MediaMetadata
import moe.rukamori.archivetune.playback.PlayerConnection
import moe.rukamori.archivetune.ui.utils.highRes
import moe.rukamori.archivetune.ui.utils.navigateToAlbum
import moe.rukamori.archivetune.ui.utils.navigateToArtist
import moe.rukamori.archivetune.utils.makeTimeString

private val SpotifyGreen = Color(0xFF1ED760)
private val SpotifyDarkBase = Color(0xFF121212)

@OptIn(UnstableApi::class)
@Composable
fun SpotifyPlayerContent(
    mediaMetadata: MediaMetadata,
    currentFormat: FormatEntity?,
    canvasSource: CanvasSource? = null,
    canvasPrimaryUrl: String? = null,
    canvasFallbackUrl: String? = null,
    canvasVerticalUrl: String? = null,
    canvasVideoVerticalUrl: String? = null,
    isPlayerExpanded: Boolean = true,
    playbackState: Int,
    isPlaying: Boolean,
    repeatMode: Int,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    sliderPosition: Long?,
    position: Long,
    duration: Long,
    gradientColors: List<Color>,
    queueTitle: String?,
    currentSongLiked: Boolean,
    onCollapseClick: () -> Unit,
    onQueueClick: () -> Unit,
    onLyricsClick: () -> Unit,
    onSliderValueChange: (Long) -> Unit,
    onSliderValueChangeFinished: () -> Unit,
    onMenuClick: () -> Unit,
    playerConnection: PlayerConnection,
    navController: NavController,
    landscape: Boolean,
    modifier: Modifier = Modifier,
) {
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()

    val topTint by animateColorAsState(
        targetValue = gradientColors.firstOrNull() ?: Color(0xFF2A2A2A),
        animationSpec = tween(800),
        label = "spotifyTopTint",
    )

    val backgroundBrush = remember(topTint) {
        Brush.verticalGradient(
            colors = listOf(
                topTint.copy(alpha = 0.88f),
                topTint.copy(alpha = 0.36f),
                SpotifyDarkBase,
            ),
        )
    }

    val resolvedPrimaryUrl = if (!landscape) {
        canvasVerticalUrl?.takeIf { it.isNotBlank() } ?: canvasPrimaryUrl?.takeIf { it.isNotBlank() }
    } else {
        canvasPrimaryUrl?.takeIf { it.isNotBlank() } ?: canvasVerticalUrl?.takeIf { it.isNotBlank() }
    }
    val resolvedFallbackUrl = if (!landscape) {
        canvasVideoVerticalUrl?.takeIf { it.isNotBlank() } ?: canvasFallbackUrl?.takeIf { it.isNotBlank() }
    } else {
        canvasFallbackUrl?.takeIf { it.isNotBlank() } ?: canvasVideoVerticalUrl?.takeIf { it.isNotBlank() }
    }
    val hasCanvas = !resolvedPrimaryUrl.isNullOrBlank() || !resolvedFallbackUrl.isNullOrBlank()
    val highResUrl = remember(mediaMetadata.thumbnailUrl) { mediaMetadata.thumbnailUrl?.highRes() }

    val activePosition = sliderPosition ?: position
    val safeDuration = duration.coerceAtLeast(1L)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SpotifyDarkBase)
            .background(backgroundBrush),
    ) {
        if (hasCanvas && !landscape) {
            CanvasArtworkPlayer(
                source = canvasSource,
                primaryUrl = resolvedPrimaryUrl,
                fallbackUrl = resolvedFallbackUrl,
                isPlaying = isPlaying && isPlayerExpanded,
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.42f),
                            0.45f to Color.Black.copy(alpha = 0.18f),
                            0.72f to SpotifyDarkBase.copy(alpha = 0.85f),
                            1.0f to SpotifyDarkBase,
                        ),
                    ),
            )
        }

        if (landscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.systemBars.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                        ),
                    )
                    .padding(horizontal = 28.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(28.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight(0.88f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF282828)),
                    ) {
                        AsyncImage(
                            model = highResUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (hasCanvas) {
                            CanvasArtworkPlayer(
                                source = canvasSource,
                                primaryUrl = resolvedPrimaryUrl,
                                fallbackUrl = resolvedFallbackUrl,
                                isPlaying = isPlaying && isPlayerExpanded,
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    SpotifyControlsSection(
                        mediaMetadata = mediaMetadata,
                        currentFormat = currentFormat,
                        playbackState = playbackState,
                        isPlaying = isPlaying,
                        repeatMode = repeatMode,
                        shuffleModeEnabled = shuffleModeEnabled,
                        canSkipPrevious = canSkipPrevious,
                        canSkipNext = canSkipNext,
                        activePosition = activePosition,
                        duration = duration,
                        safeDuration = safeDuration,
                        topTint = topTint,
                        currentSongLiked = currentSongLiked,
                        onCollapseClick = onCollapseClick,
                        onQueueClick = onQueueClick,
                        onLyricsClick = onLyricsClick,
                        onSliderValueChange = onSliderValueChange,
                        onSliderValueChangeFinished = onSliderValueChangeFinished,
                        playerConnection = playerConnection,
                        navController = navController,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.systemBars.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                        ),
                    )
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onCollapseClick) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "PLAYING FROM",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                letterSpacing = 1.2.sp,
                            ),
                            color = Color.White.copy(alpha = 0.72f),
                        )
                        Text(
                            text = queueTitle?.takeIf { it.isNotBlank() } ?: mediaMetadata.album?.title ?: "ExTunes",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            ),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                    IconButton(onClick = onMenuClick) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                if (!hasCanvas) {
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = highResUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF282828)),
                        )
                    }
                } else {
                    Box(modifier = Modifier.weight(1f))
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SpotifyControlsSection(
                        mediaMetadata = mediaMetadata,
                        currentFormat = currentFormat,
                        playbackState = playbackState,
                        isPlaying = isPlaying,
                        repeatMode = repeatMode,
                        shuffleModeEnabled = shuffleModeEnabled,
                        canSkipPrevious = canSkipPrevious,
                        canSkipNext = canSkipNext,
                        activePosition = activePosition,
                        duration = duration,
                        safeDuration = safeDuration,
                        topTint = topTint,
                        currentSongLiked = currentSongLiked,
                        onCollapseClick = onCollapseClick,
                        onQueueClick = onQueueClick,
                        onLyricsClick = onLyricsClick,
                        onSliderValueChange = onSliderValueChange,
                        onSliderValueChangeFinished = onSliderValueChangeFinished,
                        playerConnection = playerConnection,
                        navController = navController,
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotifyControlsSection(
    mediaMetadata: MediaMetadata,
    currentFormat: FormatEntity?,
    playbackState: Int,
    isPlaying: Boolean,
    repeatMode: Int,
    shuffleModeEnabled: Boolean,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    activePosition: Long,
    duration: Long,
    safeDuration: Long,
    topTint: Color,
    currentSongLiked: Boolean,
    onCollapseClick: () -> Unit,
    onQueueClick: () -> Unit,
    onLyricsClick: () -> Unit,
    onSliderValueChange: (Long) -> Unit,
    onSliderValueChangeFinished: () -> Unit,
    playerConnection: PlayerConnection,
    navController: NavController,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = mediaMetadata.title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .basicMarquee()
                    .clickable(enabled = mediaMetadata.album != null) {
                        mediaMetadata.album?.let {
                            navController.navigateToAlbum(it.id)
                            onCollapseClick()
                        }
                    },
            )
            Text(
                text = mediaMetadata.artists.joinToString { it.name },
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp),
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .basicMarquee()
                    .clickable(enabled = mediaMetadata.artists.isNotEmpty()) {
                        mediaMetadata.artists.firstOrNull()?.id?.let {
                            navController.navigateToArtist(it)
                            onCollapseClick()
                        }
                    },
            )
        }

        IconButton(onClick = { playerConnection.toggleLike() }) {
            Icon(
                imageVector = if (currentSongLiked) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline,
                contentDescription = null,
                tint = if (currentSongLiked) SpotifyGreen else Color.White,
                modifier = Modifier.size(30.dp),
            )
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = activePosition.coerceIn(0L, safeDuration).toFloat(),
            valueRange = 0f..safeDuration.toFloat(),
            onValueChange = { onSliderValueChange(it.toLong()) },
            onValueChangeFinished = onSliderValueChangeFinished,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White,
                inactiveTrackColor = Color.White.copy(alpha = 0.24f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = makeTimeString(activePosition),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f),
            )
            if (currentFormat != null) {
                val badge = listOfNotNull(
                    currentFormat.codecLabel(),
                    currentFormat.formattedBitrate(),
                ).joinToString(" · ")
                if (badge.isNotBlank()) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = SpotifyGreen.copy(alpha = 0.90f),
                    )
                }
            }
            Text(
                text = if (duration > 0L) makeTimeString(duration) else "--:--",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.65f),
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { playerConnection.player.shuffleModeEnabled = !shuffleModeEnabled }) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = null,
                tint = if (shuffleModeEnabled) SpotifyGreen else Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(24.dp),
            )
        }

        IconButton(
            onClick = { playerConnection.seekToPrevious() },
            enabled = canSkipPrevious,
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = null,
                tint = Color.White.copy(alpha = if (canSkipPrevious) 1f else 0.35f),
                modifier = Modifier.size(38.dp),
            )
        }

        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(Color.White)
                .clickable {
                    if (playbackState == STATE_ENDED) {
                        playerConnection.player.seekTo(0, 0)
                        playerConnection.player.playWhenReady = true
                    } else {
                        playerConnection.player.togglePlayPause()
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.Black,
                modifier = Modifier.size(36.dp),
            )
        }

        IconButton(
            onClick = { playerConnection.seekToNext() },
            enabled = canSkipNext,
        ) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = null,
                tint = Color.White.copy(alpha = if (canSkipNext) 1f else 0.35f),
                modifier = Modifier.size(38.dp),
            )
        }

        IconButton(
            onClick = {
                val nextMode = when (repeatMode) {
                    REPEAT_MODE_OFF -> REPEAT_MODE_ALL
                    REPEAT_MODE_ALL -> REPEAT_MODE_ONE
                    else -> REPEAT_MODE_OFF
                }
                playerConnection.player.repeatMode = nextMode
            },
        ) {
            Icon(
                imageVector = if (repeatMode == REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                contentDescription = null,
                tint = if (repeatMode != REPEAT_MODE_OFF) SpotifyGreen else Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(24.dp),
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .background(topTint.copy(alpha = 0.55f))
                .clickable { onLyricsClick() }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.lyrics),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Lyrics",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.12f))
                .clickable { onQueueClick() }
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
