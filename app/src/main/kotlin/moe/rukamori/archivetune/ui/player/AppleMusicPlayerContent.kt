/*
 * ArchiveTune (2026) — Authentic Apple Music iOS Player Style for ExTunes
 * Supports both floating square cover & full-bleed animated cover (CanvasVideo)
 * GPL-3.0 License
 */

package moe.rukamori.archivetune.ui.player

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player.STATE_ENDED
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.canvas.CanvasVideo
import moe.rukamori.archivetune.canvas.CanvasSource
import moe.rukamori.archivetune.extensions.togglePlayPause
import moe.rukamori.archivetune.models.MediaMetadata
import moe.rukamori.archivetune.playback.PlayerConnection
import moe.rukamori.archivetune.ui.utils.highRes
import moe.rukamori.archivetune.ui.utils.navigateToAlbum
import moe.rukamori.archivetune.ui.utils.navigateToArtist
import moe.rukamori.archivetune.utils.makeTimeString
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AppleMusicPlayerContent(
    mediaMetadata: MediaMetadata,
    canvasSource: CanvasSource?, 
    canvasPrimaryUrl: String?,
    canvasFallbackUrl: String?,
    isPlayerExpanded: Boolean,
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
    val activeCanvasUrl = canvasPrimaryUrl?.takeIf { it.isNotBlank() } ?: canvasFallbackUrl?.takeIf { it.isNotBlank() }
    val hasAnimatedCover = activeCanvasUrl != null

    val c1 by animateColorAsState(
        targetValue = gradientColors.getOrElse(0) { Color(0xFF3E3B39) },
        animationSpec = tween(1000),
        label = "amC1",
    )
    val c2 by animateColorAsState(
        targetValue = gradientColors.getOrElse(1) { Color(0xFF252322) },
        animationSpec = tween(1000),
        label = "amC2",
    )
    val c3 by animateColorAsState(
        targetValue = gradientColors.getOrElse(2) { Color(0xFF141313) },
        animationSpec = tween(1000),
        label = "amC3",
    )

    val infiniteTransition = rememberInfiniteTransition(label = "amMesh")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "amMeshAngle",
    )

    val artworkScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.85f,
        animationSpec = spring(
            dampingRatio = 0.70f,
            stiffness = Spring.StiffnessLow,
        ),
        label = "amArtworkScale",
    )

    val activePosition = sliderPosition ?: position
    val safeDuration = duration.coerceAtLeast(1L)
    val progress = (activePosition.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val remainingMs = (duration - activePosition).coerceAtLeast(0L)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF121214))
            .drawBehind {
                val r = size.maxDimension * 0.8f
                val cx1 = size.width * 0.5f + cos(angle) * size.width * 0.25f
                val cy1 = size.height * 0.30f + sin(angle) * size.height * 0.12f
                val cx2 = size.width * 0.5f - cos(angle) * size.width * 0.25f
                val cy2 = size.height * 0.70f - sin(angle) * size.height * 0.12f

                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(c1.copy(alpha = 0.72f), Color.Transparent),
                        center = Offset(cx1, cy1),
                        radius = r,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(c2.copy(alpha = 0.62f), Color.Transparent),
                        center = Offset(cx2, cy2),
                        radius = r,
                    ),
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.15f),
                            c3.copy(alpha = 0.50f),
                            Color.Black.copy(alpha = 0.65f),
                        ),
                    ),
                )
            },
    ) {
        // MODE 2 (Seperti A$AP Rocky): Full-bleed Animated Cover jika lagu punya CanvasVideo!
        if (hasAnimatedCover && canvasSource != null && !landscape) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.68f)
                    .align(Alignment.TopCenter),
            ) {
                CanvasVideo(
                    source = canvasSource,
                    animated = canvasPrimaryUrl,
                    animatedVertical = null, 
                    videoUrl = canvasFallbackUrl,
                    videoUrlVertical = null, 
                    static = null, 
                    isPlaying = isPlaying && isPlayerExpanded,
                    modifier = Modifier.fillMaxSize(),
                )
                // Gradasi lebur halus di bagian bawah video cover ke warna latar belakang
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.18f),
                                0.50f to Color.Transparent,
                                0.80f to c2.copy(alpha = 0.78f),
                                1.0f to c3.copy(alpha = 0.98f),
                            ),
                        ),
                )
            }
        }

        // Lapisan Konten UI Utama
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(
                    WindowInsets.systemBars.only(
                        WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                    ),
                )
                .padding(horizontal = 28.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Grabber pill tipis khas iOS sheet di paling atas
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .width(36.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.38f))
                    .clickable { onCollapseClick() },
            )

            // MODE 1 (Seperti Playboi Carti): Sampul Album Kotak Membulat Besar jika tidak ada Animated Cover
            if (!hasAnimatedCover || landscape) {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.95f)
                            .aspectRatio(1f)
                            .graphicsLayer {
                                scaleX = artworkScale
                                scaleY = artworkScale
                            }
                            .shadow(
                                elevation = if (isPlaying) 30.dp else 10.dp,
                                shape = RoundedCornerShape(14.dp),
                                ambientColor = Color.Black.copy(alpha = 0.65f),
                                spotColor = Color.Black.copy(alpha = 0.80f),
                            )
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1C1C20)),
                    ) {
                        AsyncImage(
                            model = mediaMetadata.thumbnailUrl?.highRes(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            // Kontrol Bawah Khas Apple Music iOS
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = mediaMetadata.title,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    letterSpacing = (-0.3).sp,
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .basicMarquee()
                                    .clickable(enabled = mediaMetadata.album != null) {
                                        mediaMetadata.album?.let {
                                            navController.navigateToAlbum(it.id)
                                            onCollapseClick()
                                        }
                                    },
                            )
                            if (mediaMetadata.explicit) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color.White.copy(alpha = 0.65f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "E",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                        ),
                                        color = Color(0xFF18181A),
                                    )
                                }
                            }
                        }
                        Text(
                            text = mediaMetadata.artists.joinToString { it.name },
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Normal,
                            ),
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

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable { playerConnection.toggleLike() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (currentSongLiked) Icons.Rounded.Star else Icons.Outlined.StarOutline,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable { onMenuClick() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreHoriz,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // Scrubber Kapsul Tipis iOS
                Column(modifier = Modifier.fillMaxWidth()) {
                    IosPillSlider(
                        progress = progress,
                        onProgressChange = { frac ->
                            onSliderValueChange((frac * safeDuration).toLong())
                        },
                        onProgressChangeFinished = onSliderValueChangeFinished,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = makeTimeString(activePosition),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color.White.copy(alpha = 0.52f),
                        )
                        Text(
                            text = if (duration > 0L) "-${makeTimeString(remainingMs)}" else "--:--",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color.White.copy(alpha = 0.52f),
                        )
                    }
                }

                // Tombol Play/Pause Besar Tanpa Lingkaran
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
                            tint = Color.White.copy(alpha = if (canSkipPrevious) 0.95f else 0.32f),
                            modifier = Modifier.size(42.dp),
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
                            modifier = Modifier.size(56.dp),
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
                            tint = Color.White.copy(alpha = if (canSkipNext) 0.95f else 0.32f),
                            modifier = Modifier.size(42.dp),
                        )
                    }
                }

                // Slider Volume Kapsul Tipis iOS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.52f),
                        modifier = Modifier.size(16.dp),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        IosPillSlider(
                            progress = volumeFraction.coerceIn(0f, 1f),
                            onProgressChange = onVolumeChange,
                            onProgressChangeFinished = {},
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.52f),
                        modifier = Modifier.size(16.dp),
                    )
                }

                // Ikon Lirik & Queue Halus di Bagian Bawah
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onLyricsClick) {
                        Icon(
                            painter = painterResource(R.drawable.lyrics),
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.58f),
                            modifier = Modifier.size(21.dp),
                        )
                    }
                    IconButton(onClick = onQueueClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.58f),
                            modifier = Modifier.size(23.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IosPillSlider(
    progress: Float,
    onProgressChange: (Float) -> Unit,
    onProgressChangeFinished: () -> Unit,
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress) }
    val displayFraction = if (isDragging) dragFraction else progress

    val barHeight by animateDpAsState(
        targetValue = if (isDragging) 11.dp else 6.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "iosBarHeight",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(22.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                    onProgressChange(frac)
                    onProgressChangeFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        isDragging = true
                        dragFraction = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onProgressChange(dragFraction)
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        dragFraction = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        onProgressChange(dragFraction)
                    },
                    onDragEnd = {
                        isDragging = false
                        onProgressChangeFinished()
                    },
                    onDragCancel = {
                        isDragging = false
                        onProgressChangeFinished()
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(barHeight)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = if (isDragging) 0.32f else 0.22f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(displayFraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = if (isDragging) 1f else 0.78f)),
            )
        }
    }
}
