/*
 * ArchiveTune (2026) — Apple Music Player Design Style for ExTunes
 * GPL-3.0 License
 */

package moe.rukamori.archivetune.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player.STATE_ENDED
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import moe.rukamori.archivetune.extensions.togglePlayPause
import moe.rukamori.archivetune.models.MediaMetadata
import moe.rukamori.archivetune.playback.PlayerConnection
import moe.rukamori.archivetune.ui.utils.highRes
import moe.rukamori.archivetune.ui.utils.navigateToAlbum
import moe.rukamori.archivetune.ui.utils.navigateToArtist
import moe.rukamori.archivetune.utils.makeTimeString

@Composable
fun AppleMusicPlayerContent(
    mediaMetadata: MediaMetadata,
    playbackState: Int,
    isPlaying: Boolean,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    sliderPosition: Long?,
    position: Long,
    duration: Long,
    gradientColors: List<Color>,
    currentSongLiked: Boolean,
    volumeFraction: Float,
    onVolumeChange: (Float) -> Unit,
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
    val primaryBg by animateColorAsState(
        targetValue = gradientColors.firstOrNull() ?: Color(0xFF2B1218),
        animationSpec = tween(900),
        label = "amBgPrimary",
    )
    val secondaryBg by animateColorAsState(
        targetValue = gradientColors.getOrElse(1) { Color(0xFF14090C) },
        animationSpec = tween(900),
        label = "amBgSecondary",
    )

    // Animasi khas Apple Music: sampul sedikit mengecil saat pause & membesar membal saat play
    val artworkScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.86f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "amArtworkScale",
    )

    val backgroundBrush = remember(primaryBg, secondaryBg) {
        Brush.verticalGradient(
            colors = listOf(
                primaryBg.copy(alpha = 0.88f),
                secondaryBg.copy(alpha = 0.94f),
                Color(0xFF0A0A0D),
            ),
        )
    }

    val activePosition = sliderPosition ?: position
    val safeDuration = duration.coerceAtLeast(1L)
    val remainingMs = (duration - activePosition).coerceAtLeast(0L)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .padding(horizontal = 28.dp, vertical = 12.dp),
    ) {
        if (landscape) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    AppleMusicArtworkCard(
                        thumbnailUrl = mediaMetadata.thumbnailUrl?.highRes(),
                        scale = artworkScale,
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    AppleMusicHeaderRow(
                        mediaMetadata = mediaMetadata,
                        currentSongLiked = currentSongLiked,
                        onToggleLike = { playerConnection.toggleLike() },
                        onMenuClick = onMenuClick,
                        navController = navController,
                        onCollapseClick = onCollapseClick,
                    )
                    AppleMusicScrubber(
                        activePosition = activePosition,
                        duration = duration,
                        safeDuration = safeDuration,
                        remainingMs = remainingMs,
                        onSliderValueChange = onSliderValueChange,
                        onSliderValueChangeFinished = onSliderValueChangeFinished,
                    )
                    AppleMusicTransportControls(
                        playbackState = playbackState,
                        isPlaying = isPlaying,
                        canSkipPrevious = canSkipPrevious,
                        canSkipNext = canSkipNext,
                        playerConnection = playerConnection,
                    )
                    AppleMusicVolumeRow(
                        volumeFraction = volumeFraction,
                        onVolumeChange = onVolumeChange,
                    )
                    AppleMusicBottomActions(
                        onLyricsClick = onLyricsClick,
                        onQueueClick = onQueueClick,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Handle indikator atas khas iOS sheet
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(38.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.32f))
                        .clickable { onCollapseClick() },
                )

                // Sampul Album Besar Mengambang
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    AppleMusicArtworkCard(
                        thumbnailUrl = mediaMetadata.thumbnailUrl?.highRes(),
                        scale = artworkScale,
                    )
                }

                // Info Lagu + Kontrol Pemutar + Volume + Tombol Bawah
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    AppleMusicHeaderRow(
                        mediaMetadata = mediaMetadata,
                        currentSongLiked = currentSongLiked,
                        onToggleLike = { playerConnection.toggleLike() },
                        onMenuClick = onMenuClick,
                        navController = navController,
                        onCollapseClick = onCollapseClick,
                    )

                    AppleMusicScrubber(
                        activePosition = activePosition,
                        duration = duration,
                        safeDuration = safeDuration,
                        remainingMs = remainingMs,
                        onSliderValueChange = onSliderValueChange,
                        onSliderValueChangeFinished = onSliderValueChangeFinished,
                    )

                    AppleMusicTransportControls(
                        playbackState = playbackState,
                        isPlaying = isPlaying,
                        canSkipPrevious = canSkipPrevious,
                        canSkipNext = canSkipNext,
                        playerConnection = playerConnection,
                    )

                    AppleMusicVolumeRow(
                        volumeFraction = volumeFraction,
                        onVolumeChange = onVolumeChange,
                    )

                    AppleMusicBottomActions(
                        onLyricsClick = onLyricsClick,
                        onQueueClick = onQueueClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleMusicArtworkCard(
    thumbnailUrl: String?,
    scale: Float,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 28.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = Color.Black.copy(alpha = 0.75f),
            )
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF1C1C22)),
    ) {
        AsyncImage(
            model = thumbnailUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun AppleMusicHeaderRow(
    mediaMetadata: MediaMetadata,
    currentSongLiked: Boolean,
    onToggleLike: () -> Unit,
    onMenuClick: () -> Unit,
    navController: NavController,
    onCollapseClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = mediaMetadata.title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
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
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = mediaMetadata.artists.joinToString { it.name },
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                color = Color.White.copy(alpha = 0.68f),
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

        // Tombol Favorit Bintang khas Apple Music
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .clickable { onToggleLike() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (currentSongLiked) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }

        // Tombol Menu ••• khas Apple Music
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
                .clickable { onMenuClick() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.MoreHoriz,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun AppleMusicScrubber(
    activePosition: Long,
    duration: Long,
    safeDuration: Long,
    remainingMs: Long,
    onSliderValueChange: (Long) -> Unit,
    onSliderValueChangeFinished: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Slider(
            value = activePosition.coerceIn(0L, safeDuration).toFloat(),
            valueRange = 0f..safeDuration.toFloat(),
            onValueChange = { onSliderValueChange(it.toLong()) },
            onValueChangeFinished = onSliderValueChangeFinished,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = Color.White.copy(alpha = 0.90f),
                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = makeTimeString(activePosition),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.55f),
            )
            Text(
                text = if (duration > 0L) "-${makeTimeString(remainingMs)}" else "--:--",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = Color.White.copy(alpha = 0.55f),
            )
        }
    }
}

@Composable
private fun AppleMusicTransportControls(
    playbackState: Int,
    isPlaying: Boolean,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    playerConnection: PlayerConnection,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = { playerConnection.seekToPrevious() },
            enabled = canSkipPrevious,
            modifier = Modifier.size(56.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.FastRewind,
                contentDescription = null,
                tint = Color.White.copy(alpha = if (canSkipPrevious) 0.95f else 0.35f),
                modifier = Modifier.size(40.dp),
            )
        }

        IconButton(
            onClick = {
                if (playbackState == STATE_ENDED) {
                    playerConnection.player.seekTo(0, 0)
                    playerConnection.player.playWhenReady = true
                } else {
                    playerConnection.player.togglePlayPause()
                }
            },
            modifier = Modifier.size(72.dp),
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(54.dp),
            )
        }

        IconButton(
            onClick = { playerConnection.seekToNext() },
            enabled = canSkipNext,
            modifier = Modifier.size(56.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.FastForward,
                contentDescription = null,
                tint = Color.White.copy(alpha = if (canSkipNext) 0.95f else 0.35f),
                modifier = Modifier.size(40.dp),
            )
        }
    }
}

@Composable
private fun AppleMusicVolumeRow(
    volumeFraction: Float,
    onVolumeChange: (Float) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(18.dp),
        )
        Slider(
            value = volumeFraction.coerceIn(0f, 1f),
            onValueChange = onVolumeChange,
            colors = SliderDefaults.colors(
                thumbColor = Color.Transparent,
                activeTrackColor = Color.White.copy(alpha = 0.85f),
                inactiveTrackColor = Color.White.copy(alpha = 0.22f),
            ),
            modifier = Modifier
                .weight(1f)
                .height(20.dp),
        )
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun AppleMusicBottomActions(
    onLyricsClick: () -> Unit,
    onQueueClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onLyricsClick) {
            Icon(
                imageVector = Icons.Rounded.Lyrics,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(22.dp),
            )
        }
        IconButton(onClick = onQueueClick) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
