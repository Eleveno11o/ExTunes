/*
 * ArchiveTune (2026) — Authentic Apple Music iOS Player Style for ExTunes
 * Dynamic cover color mesh gradient + Apple Music Lossless/Codec badge + custom iOS glyphs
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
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
import moe.rukamori.archivetune.canvas.CanvasSource
import moe.rukamori.archivetune.canvas.CanvasVideo
import moe.rukamori.archivetune.db.entities.FormatEntity
import moe.rukamori.archivetune.db.entities.codecLabel
import moe.rukamori.archivetune.db.entities.formattedBitrate
import moe.rukamori.archivetune.db.entities.formattedSampleRate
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
    currentFormat: FormatEntity?,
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

    val rawC1 = gradientColors.getOrElse(0) { Color(0xFF28355E) }
    val rawC2 = gradientColors.getOrElse(1) { rawC1.copy(alpha = 0.75f) }
    val rawC3 = gradientColors.getOrElse(2) { rawC2 }

    val tunedC1 = remember(rawC1) { tuneAppleMusicBackdropColor(rawC1, targetMaxLuminance = 0.28f) }
    val tunedC2 = remember(rawC2) { tuneAppleMusicBackdropColor(rawC2, targetMaxLuminance = 0.20f) }
    val tunedC3 = remember(rawC3) { tuneAppleMusicBackdropColor(rawC3, targetMaxLuminance = 0.13f) }

    val c1 by animateColorAsState(targetValue = tunedC1, animationSpec = tween(900), label = "amC1")
    val c2 by animateColorAsState(targetValue = tunedC2, animationSpec = tween(900), label = "amC2")
    val c3 by animateColorAsState(targetValue = tunedC3, animationSpec = tween(900), label = "amC3")

    val infiniteTransition = rememberInfiniteTransition(label = "amMesh")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 15000, easing = LinearEasing),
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
            .background(c3)
            .drawBehind {
                val r = size.maxDimension * 0.88f
                val cx1 = size.width * 0.5f + cos(angle) * size.width * 0.28f
                val cy1 = size.height * 0.28f + sin(angle) * size.height * 0.14f
                val cx2 = size.width * 0.5f - cos(angle) * size.width * 0.28f
                val cy2 = size.height * 0.72f - sin(angle) * size.height * 0.14f

                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(c1, c2, c3),
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(c1.copy(alpha = 0.92f), Color.Transparent),
                        center = Offset(cx1, cy1),
                        radius = r,
                    ),
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(c2.copy(alpha = 0.85f), Color.Transparent),
                        center = Offset(cx2, cy2),
                        radius = r,
                    ),
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.10f),
                            Color.Black.copy(alpha = 0.24f),
                            Color.Black.copy(alpha = 0.42f),
                        ),
                    ),
                )
            },
    ) {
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
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.16f),
                                0.52f to Color.Transparent,
                                0.80f to c2.copy(alpha = 0.82f),
                                1.0f to c3,
                            ),
                        ),
                )
            }
        }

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
            // Grabber pill tipis khas iOS
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .width(36.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.36f))
                    .clickable { onCollapseClick() },
            )

            // Sampul Album Kotak Membulat Besar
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

            // Bagian Kontrol Bawah Khas Apple Music iOS
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Judul + Badge [E] + Artis + Bintang & •••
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

                // Scrubber Kapsul Tipis iOS + Badge Codec & Detail (kbps · kHz · bit) di tengah bawahnya!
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
                        verticalAlignment = Alignment.Top,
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

                        // Badge Codec + Detail Teknis (kbps · kHz · bit) khas Apple Music iOS
                        if (currentFormat != null) {
                            AppleMusicAudioQualityBadge(format = currentFormat)
                        }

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

                // Kontrol Pemutar Khas Apple Music iOS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppleTransportButton(
                        enabled = canSkipPrevious,
                        onClick = { playerConnection.seekToPrevious() },
                        size = 54.dp,
                    ) { tint ->
                        AppleSkipGlyph(isNext = false, color = tint, modifier = Modifier.size(34.dp))
                    }

                    AppleTransportButton(
                        enabled = true,
                        onClick = {
                            if (playbackState == STATE_ENDED) {
                                playerConnection.player.seekTo(0, 0)
                                playerConnection.player.playWhenReady = true
                            } else {
                                playerConnection.player.togglePlayPause()
                            }
                        },
                        size = 68.dp,
                    ) { tint ->
                        ApplePlayPauseGlyph(isPlaying = isPlaying, color = tint, modifier = Modifier.size(42.dp))
                    }

                    AppleTransportButton(
                        enabled = canSkipNext,
                        onClick = { playerConnection.seekToNext() },
                        size = 54.dp,
                    ) { tint ->
                        AppleSkipGlyph(isNext = true, color = tint, modifier = Modifier.size(34.dp))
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
private fun AppleMusicAudioQualityBadge(format: FormatEntity) {
    val codec = remember(format) { format.codecLabel() }
    val specsText = remember(format) {
        val parts = buildList {
            format.formattedBitrate()?.let { add(it) }
            format.formattedSampleRate()?.let { add(it) }
            val bitDepth = when {
                codec.equals("Lossless", ignoreCase = true) && (format.sampleRate ?: 0) > 48000 -> "24-bit"
                codec.equals("Lossless", ignoreCase = true) -> "16-bit"
                else -> "16-bit"
            }
            add(bitDepth)
        }
        parts.joinToString(" · ")
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        // Kapsul Codec khas Apple Music (e.g. Lossless / OPUS / AAC)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.82f),
                modifier = Modifier.size(11.dp),
            )
            Text(
                text = codec,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp,
                ),
                color = Color.White.copy(alpha = 0.85f),
            )
        }

        // Detail kbps · kHz · bit tepat di bawah badge codec
        if (specsText.isNotBlank()) {
            Text(
                text = specsText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp,
                ),
                color = Color.White.copy(alpha = 0.48f),
                maxLines = 1,
            )
        }
    }
}

private fun tuneAppleMusicBackdropColor(color: Color, targetMaxLuminance: Float): Color {
    val lum = color.luminance()
    return if (lum > targetMaxLuminance && lum > 0.001f) {
        val factor = (targetMaxLuminance / lum).coerceIn(0.25f, 0.85f)
        Color(
            red = (color.red * factor).coerceIn(0f, 1f),
            green = (color.green * factor).coerceIn(0f, 1f),
            blue = (color.blue * factor).coerceIn(0f, 1f),
            alpha = 1f,
        )
    } else if (lum < 0.03f) {
        Color(
            red = (color.red + 0.06f).coerceIn(0f, 1f),
            green = (color.green + 0.06f).coerceIn(0f, 1f),
            blue = (color.blue + 0.08f).coerceIn(0f, 1f),
            alpha = 1f,
        )
    } else {
        color.copy(alpha = 1f)
    }
}

@Composable
private fun AppleTransportButton(
    enabled: Boolean,
    onClick: () -> Unit,
    size: androidx.compose.ui.unit.Dp,
    content: @Composable (Color) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "appleTransportPress",
    )
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (pressed) Color.White.copy(alpha = 0.14f) else Color.Transparent)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content(Color.White.copy(alpha = if (enabled) 0.96f else 0.30f))
    }
}

@Composable
private fun ApplePlayPauseGlyph(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (isPlaying) {
            // Dua batang vertikal tegas & agak kotak dengan sudut bulat tipis (persis contoh KWGT)
            val barWidth = size.width * 0.27f
            val barHeight = size.height * 0.78f
            val gap = size.width * 0.16f
            val totalWidth = barWidth * 2 + gap
            val startX = (size.width - totalWidth) / 2f
            val topY = (size.height - barHeight) / 2f
            val corner = CornerRadius(barWidth * 0.14f, barWidth * 0.14f)

            drawRoundRect(
                color = color,
                topLeft = Offset(startX, topY),
                size = Size(barWidth, barHeight),
                cornerRadius = corner,
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(startX + barWidth + gap, topY),
                size = Size(barWidth, barHeight),
                cornerRadius = corner,
            )
        } else {
            val left = size.width * 0.22f
            val right = size.width * 0.85f
            val top = size.height * 0.14f
            val bottom = size.height * 0.86f
            val midY = size.height * 0.50f
            val path = Path().apply {
                moveTo(left, top)
                lineTo(right, midY)
                lineTo(left, bottom)
                close()
            }
            drawPath(path = path, color = color)
            drawPath(
                path = path,
                color = color,
                style = androidx.compose.ui.graphics.drawscope.Stroke(
                    width = size.width * 0.06f,
                    join = androidx.compose.ui.graphics.StrokeJoin.Round,
                ),
            )
        }
    }
}

@Composable
private fun AppleSkipGlyph(
    isNext: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        // Dua segitiga rapat dengan sudut tumpul ringan & tanpa garis vertikal (persis contoh KWGT)
        val w = size.width
        val h = size.height
        val top = h * 0.22f
        val bottom = h * 0.78f
        val midY = h * 0.50f
        val triWidth = w * 0.45f
        val roundStroke = androidx.compose.ui.graphics.drawscope.Stroke(
            width = w * 0.055f,
            join = androidx.compose.ui.graphics.StrokeJoin.Round,
        )

        if (isNext) {
            drawRoundedTriangle(
                color = color,
                left = w * 0.07f,
                right = w * 0.07f + triWidth,
                top = top,
                bottom = bottom,
                midY = midY,
                pointRight = true,
                stroke = roundStroke,
            )
            drawRoundedTriangle(
                color = color,
                left = w * 0.48f,
                right = w * 0.48f + triWidth,
                top = top,
                bottom = bottom,
                midY = midY,
                pointRight = true,
                stroke = roundStroke,
            )
        } else {
            drawRoundedTriangle(
                color = color,
                left = w * 0.07f,
                right = w * 0.07f + triWidth,
                top = top,
                bottom = bottom,
                midY = midY,
                pointRight = false,
                stroke = roundStroke,
            )
            drawRoundedTriangle(
                color = color,
                left = w * 0.48f,
                right = w * 0.48f + triWidth,
                top = top,
                bottom = bottom,
                midY = midY,
                pointRight = false,
                stroke = roundStroke,
            )
        }
    }
}

private fun DrawScope.drawTriangle(
    color: Color,
    left: Float,
    right: Float,
    top: Float,
    bottom: Float,
    midY: Float,
    pointRight: Boolean,
) {
    val path = Path().apply {
        if (pointRight) {
            moveTo(left, top)
            lineTo(right, midY)
            lineTo(left, bottom)
        } else {
            moveTo(right, top)
            lineTo(left, midY)
            lineTo(right, bottom)
        }
        close()
    }
    drawPath(path = path, color = color)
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
