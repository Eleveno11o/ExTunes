/*
 * ArchiveTune (2026) — Apple Music iOS 18 Single-Page Morphing Now Playing & Lyrics UI for ExTunes
 * Portrait & Landscape spring-animated album artwork morphing + compact top-left mini header + continuous Canvas
 * GPL-3.0 License
 */

package moe.rukamori.archivetune.ui.player

import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.rounded.Airplay
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Forward30
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import dagger.hilt.android.EntryPointAccessors
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import moe.rukamori.archivetune.LocalDatabase
import moe.rukamori.archivetune.canvas.CanvasSource
import moe.rukamori.archivetune.constants.LyricsMode
import moe.rukamori.archivetune.constants.LyricsModeKey
import moe.rukamori.archivetune.db.entities.FormatEntity
import moe.rukamori.archivetune.db.entities.codecLabel
import moe.rukamori.archivetune.db.entities.formattedBitrate
import moe.rukamori.archivetune.db.entities.formattedSampleRate
import moe.rukamori.archivetune.db.entities.needsRemoteFetch
import moe.rukamori.archivetune.di.LyricsHelperEntryPoint
import moe.rukamori.archivetune.extensions.togglePlayPause
import moe.rukamori.archivetune.models.MediaMetadata
import moe.rukamori.archivetune.playback.PlayerConnection
import moe.rukamori.archivetune.ui.component.LyricsEnhanced
import moe.rukamori.archivetune.ui.component.LyricsV2
import moe.rukamori.archivetune.ui.utils.highRes
import moe.rukamori.archivetune.ui.utils.navigateToAlbum
import moe.rukamori.archivetune.ui.utils.navigateToArtist
import moe.rukamori.archivetune.utils.makeTimeString
import moe.rukamori.archivetune.utils.rememberEnumPreference
import moe.rukamori.archivetune.viewmodels.LyricsRenderViewModel

@OptIn(UnstableApi::class)
@Composable
fun AppleMusicPlayerContent(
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
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    sliderPosition: Long?,
    position: Long,
    duration: Long,
    gradientColors: List<Color>,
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
    lyricsRenderViewModel: LyricsRenderViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val currentLyrics by playerConnection.currentLyrics.collectAsStateWithLifecycle(initialValue = null)
    val lyricsMode by rememberEnumPreference(LyricsModeKey, LyricsMode.ENHANCED)
    val lyricsRenderState by lyricsRenderViewModel.state.collectAsStateWithLifecycle()
    val backdropHazeState = rememberHazeState()

    val lyricsHelper = remember(context) {
        EntryPointAccessors
            .fromApplication(
                context.applicationContext,
                LyricsHelperEntryPoint::class.java,
            ).lyricsHelper()
    }

    var showInlineLyrics by remember { mutableStateOf(false) }
    var lyricsControlsVisible by remember { mutableStateOf(true) }
    var lastTouchTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(showInlineLyrics, lastTouchTick) {
        if (showInlineLyrics) {
            lyricsControlsVisible = true
            delay(4000L)
            lyricsControlsVisible = false
        } else {
            lyricsControlsVisible = true
        }
    }

    BackHandler(enabled = showInlineLyrics) {
        showInlineLyrics = false
    }

    LaunchedEffect(mediaMetadata.id, duration) {
        lyricsRenderViewModel.bind(mediaMetadata.id, duration.coerceAtLeast(0L))
    }

    LaunchedEffect(mediaMetadata.id, currentLyrics?.lyrics) {
        if (mediaMetadata.isPodcast) return@LaunchedEffect
        if (!currentLyrics.needsRemoteFetch()) return@LaunchedEffect
        try {
            val existingLyrics = withContext(Dispatchers.IO) {
                database.lyrics(mediaMetadata.id).first()
            }
            if (!existingLyrics.needsRemoteFetch()) return@LaunchedEffect
            val fetched = withContext(Dispatchers.IO) {
                lyricsHelper.getLyrics(mediaMetadata)
            }
            if (!fetched.isConclusive) return@LaunchedEffect
            withContext(Dispatchers.IO) {
                database.query {
                    saveFetchedLyrics(
                        id = mediaMetadata.id,
                        lyrics = fetched.lyrics,
                        provider = fetched.providerName,
                        providerUrl = fetched.providerUrl,
                        providerAuthor = fetched.author,
                        providerAuthorUrl = fetched.authorUrl,
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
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

    val highResUrl = remember(mediaMetadata.thumbnailUrl) {
        mediaMetadata.thumbnailUrl?.highRes()
    }

    val infiniteTransition = rememberInfiniteTransition(label = "appleBackdropMotion")
    val slowAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "appleMeshRotation",
    )

    val c1 = gradientColors.getOrElse(0) { Color(0xFF1D2434) }
    val c2 = gradientColors.getOrElse(1) { c1.copy(alpha = 0.85f) }

    val activePosition = sliderPosition ?: position
    val safeDuration = duration.coerceAtLeast(1L)
    val progress = (activePosition.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    var volumeFraction by remember { mutableFloatStateOf(0.68f) }
    val streamVolume by playerConnection.service.playerVolume.collectAsState()
    LaunchedEffect(streamVolume) {
        volumeFraction = streamVolume.coerceIn(0f, 1f)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0D))
            .pointerInput(showInlineLyrics) {
                if (showInlineLyrics) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (event.changes.any { it.pressed }) {
                                lastTouchTick++
                            }
                        }
                    }
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(backdropHazeState),
        ) {
            if (highResUrl != null) {
                AsyncImage(
                    model = highResUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.65f
                            scaleY = 1.65f
                            rotationZ = slowAngle
                        }
                        .blur(95.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to c1.copy(alpha = 0.42f),
                            0.55f to c2.copy(alpha = 0.38f),
                            1.0f to Color.Black.copy(alpha = 0.64f),
                        ),
                    ),
            )
            if (hasCanvas && !landscape && !showInlineLyrics) {
                CanvasArtworkPlayer(
                    source = canvasSource,
                    primaryUrl = resolvedPrimaryUrl,
                    fallbackUrl = resolvedFallbackUrl,
                    isPlaying = isPlayerExpanded,
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.25f),
                                0.48f to Color.Transparent,
                                0.78f to Color.Black.copy(alpha = 0.65f),
                                1.0f to Color.Black.copy(alpha = 0.85f),
                            ),
                        ),
                )
            }
        }

        if (landscape) {
            val landscapeMiniThumbSize by animateDpAsState(
                targetValue = if (showInlineLyrics) 48.dp else 0.dp,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                label = "appleLandscapeMiniThumb",
            )
            val landscapeArtworkFraction by animateFloatAsState(
                targetValue = if (showInlineLyrics) 0f else 0.76f,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                label = "appleLandscapeArtworkFraction",
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.systemBars.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                        ),
                    )
                    .padding(horizontal = 24.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(if (showInlineLyrics) 0.88f else 1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedVisibility(
                        visible = showInlineLyrics,
                        enter = fadeIn(tween(240)) + expandVertically(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)),
                        exit = fadeOut(tween(180)) + shrinkVertically(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(landscapeMiniThumbSize)
                                    .shadow(8.dp, RoundedCornerShape(8.dp))
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .clickable { showInlineLyrics = false },
                            ) {
                                AsyncImage(
                                    model = highResUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mediaMetadata.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.basicMarquee(),
                                )
                                Text(
                                    text = mediaMetadata.artists.joinToString { it.name },
                                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.basicMarquee(),
                                )
                            }

                            AppleGlassRoundButton(
                                icon = if (currentSongLiked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                size = 32.dp,
                                iconSize = 16.dp,
                                onClick = { playerConnection.toggleLike() },
                            )
                            AppleGlassRoundButton(
                                icon = Icons.Rounded.MoreHoriz,
                                size = 32.dp,
                                iconSize = 16.dp,
                                onClick = onMenuClick,
                            )
                        }
                    }

                    if (landscapeArtworkFraction > 0.02f) {
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxHeight(landscapeArtworkFraction)
                                .aspectRatio(1f)
                                .graphicsLayer {
                                    alpha = (landscapeArtworkFraction / 0.76f).coerceIn(0f, 1f)
                                    val s = 0.55f + 0.45f * (landscapeArtworkFraction / 0.76f)
                                    scaleX = s
                                    scaleY = s
                                }
                                .shadow(20.dp, RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .clickable { showInlineLyrics = true },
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
                                    isPlaying = isPlayerExpanded,
                                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    if (!showInlineLyrics) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mediaMetadata.title,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                        ),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.basicMarquee(),
                                    )
                                    Text(
                                        text = mediaMetadata.artists.joinToString { it.name },
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                        color = Color.White.copy(alpha = 0.68f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.basicMarquee(),
                                    )
                                }
                                AppleGlassRoundButton(
                                    icon = if (currentSongLiked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    size = 32.dp,
                                    iconSize = 16.dp,
                                    onClick = { playerConnection.toggleLike() },
                                )
                                AppleGlassRoundButton(
                                    icon = Icons.Rounded.MoreHoriz,
                                    size = 32.dp,
                                    iconSize = 16.dp,
                                    onClick = onMenuClick,
                                )
                            }

                            AppleMusicQualityBadge(
                                currentFormat = currentFormat,
                                modifier = Modifier.align(Alignment.CenterHorizontally),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppleMusicProgressSection(
                            activePosition = activePosition,
                            duration = duration,
                            safeDuration = safeDuration,
                            progress = progress,
                            onSliderValueChange = onSliderValueChange,
                            onSliderValueChangeFinished = onSliderValueChangeFinished,
                        )

                        AppleMusicTransportControls(
                            mediaMetadata = mediaMetadata,
                            playbackState = playbackState,
                            isPlaying = isPlaying,
                            canSkipPrevious = canSkipPrevious,
                            canSkipNext = canSkipNext,
                            playerConnection = playerConnection,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AppleBottomUtilityButton(
                                icon = Icons.Rounded.FormatQuote,
                                active = showInlineLyrics,
                                onClick = { showInlineLyrics = !showInlineLyrics },
                            )
                            AppleBottomUtilityButton(
                                icon = Icons.Rounded.Airplay,
                                active = false,
                                onClick = onMenuClick,
                            )
                            AppleBottomUtilityButton(
                                icon = Icons.AutoMirrored.Rounded.QueueMusic,
                                active = false,
                                onClick = onQueueClick,
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(if (showInlineLyrics) 1.25f else 0.92f)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp),
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.White.copy(alpha = 0.12f)),
                            ) {
                                AsyncImage(
                                    model = highResUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mediaMetadata.title,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = mediaMetadata.artists.joinToString { it.name },
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = Color.White.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .graphicsLayer {
                                    compositingStrategy = CompositingStrategy.Offscreen
                                }
                                .drawWithContent {
                                    drawContent()
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            0.0f to Color.Transparent,
                                            0.08f to Color.Black,
                                            0.90f to Color.Black,
                                            1.0f to Color.Transparent,
                                        ),
                                        blendMode = BlendMode.DstIn,
                                    )
                                },
                        ) {
                            when (lyricsMode) {
                                LyricsMode.V2 -> {
                                    LyricsV2(
                                        lyricsState = lyricsRenderState,
                                        sliderPositionProvider = { sliderPosition },
                                        lyricsSyncOffset = 0,
                                        modifier = Modifier.fillMaxSize(),
                                        sourceLabel = null,
                                        textColorOverride = Color.White,
                                        backdropHazeState = backdropHazeState,
                                    )
                                }
                                LyricsMode.ENHANCED -> {
                                    LyricsEnhanced(
                                        lyricsState = lyricsRenderState,
                                        sliderPositionProvider = { sliderPosition },
                                        lyricsSyncOffset = 0,
                                        modifier = Modifier.fillMaxSize(),
                                        sourceLabel = null,
                                        textColorOverride = Color.White,
                                        backdropHazeState = backdropHazeState,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val artworkSize by animateDpAsState(
                targetValue = if (showInlineLyrics) 54.dp else 296.dp,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                label = "appleArtworkSize",
            )
            val artworkCorner by animateDpAsState(
                targetValue = if (showInlineLyrics) 8.dp else 14.dp,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                label = "appleArtworkCorner",
            )
            val artworkShadow by animateDpAsState(
                targetValue = if (showInlineLyrics) 8.dp else 28.dp,
                animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
                label = "appleArtworkShadow",
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.systemBars.only(
                            WindowInsetsSides.Top + WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal,
                        ),
                    )
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.34f))
                            .clickable {
                                if (showInlineLyrics) {
                                    showInlineLyrics = false
                                } else {
                                    onCollapseClick()
                                }
                            },
                    )
                }

                if (showInlineLyrics) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(artworkSize)
                                .shadow(
                                    elevation = artworkShadow,
                                    shape = RoundedCornerShape(artworkCorner),
                                    ambientColor = Color.Black.copy(alpha = 0.55f),
                                    spotColor = Color.Black.copy(alpha = 0.75f),
                                )
                                .clip(RoundedCornerShape(artworkCorner))
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable { showInlineLyrics = false },
                        ) {
                            AsyncImage(
                                model = highResUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = mediaMetadata.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.basicMarquee(),
                            )
                            Text(
                                text = mediaMetadata.artists.joinToString { it.name },
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 14.sp,
                                ),
                                color = Color.White.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.basicMarquee(),
                            )
                        }

                        AppleGlassRoundButton(
                            icon = if (currentSongLiked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            size = 34.dp,
                            iconSize = 17.dp,
                            onClick = { playerConnection.toggleLike() },
                        )
                        AppleGlassRoundButton(
                            icon = Icons.Rounded.MoreHoriz,
                            size = 34.dp,
                            iconSize = 17.dp,
                            onClick = onMenuClick,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .graphicsLayer {
                                compositingStrategy = CompositingStrategy.Offscreen
                            }
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.07f to Color.Black,
                                        0.86f to Color.Black,
                                        1.0f to Color.Transparent,
                                    ),
                                    blendMode = BlendMode.DstIn,
                                )
                            },
                    ) {
                        when (lyricsMode) {
                            LyricsMode.V2 -> {
                                LyricsV2(
                                    lyricsState = lyricsRenderState,
                                    sliderPositionProvider = { sliderPosition },
                                    lyricsSyncOffset = 0,
                                    modifier = Modifier.fillMaxSize(),
                                    sourceLabel = null,
                                    textColorOverride = Color.White,
                                    backdropHazeState = backdropHazeState,
                                )
                            }
                            LyricsMode.ENHANCED -> {
                                LyricsEnhanced(
                                    lyricsState = lyricsRenderState,
                                    sliderPositionProvider = { sliderPosition },
                                    lyricsSyncOffset = 0,
                                    modifier = Modifier.fillMaxSize(),
                                    sourceLabel = null,
                                    textColorOverride = Color.White,
                                    backdropHazeState = backdropHazeState,
                                )
                            }
                        }
                    }
                } else {
                    if (!hasCanvas) {
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(artworkSize)
                                    .shadow(
                                        elevation = artworkShadow,
                                        shape = RoundedCornerShape(artworkCorner),
                                        ambientColor = Color.Black.copy(alpha = 0.55f),
                                        spotColor = Color.Black.copy(alpha = 0.75f),
                                    )
                                    .clip(RoundedCornerShape(artworkCorner))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .clickable { showInlineLyrics = true },
                            ) {
                                AsyncImage(
                                    model = highResUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mediaMetadata.title,
                                    style = MaterialTheme.typography.headlineSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 21.sp,
                                        letterSpacing = (-0.25).sp,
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
                                    style = MaterialTheme.typography.bodyLarge.copy(
                                        fontSize = 18.sp,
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

                            AppleGlassRoundButton(
                                icon = if (currentSongLiked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                size = 34.dp,
                                iconSize = 17.dp,
                                onClick = { playerConnection.toggleLike() },
                            )
                            AppleGlassRoundButton(
                                icon = Icons.Rounded.MoreHoriz,
                                size = 34.dp,
                                iconSize = 17.dp,
                                onClick = onMenuClick,
                            )
                        }

                        AppleMusicProgressSection(
                            activePosition = activePosition,
                            duration = duration,
                            safeDuration = safeDuration,
                            progress = progress,
                            onSliderValueChange = onSliderValueChange,
                            onSliderValueChangeFinished = onSliderValueChangeFinished,
                        )

                        AppleMusicQualityBadge(
                            currentFormat = currentFormat,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AnimatedVisibility(
                        visible = !showInlineLyrics || lyricsControlsVisible,
                        enter = fadeIn(tween(240)) + expandVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow)),
                        exit = fadeOut(tween(220)) + shrinkVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow)),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AppleMusicTransportControls(
                                mediaMetadata = mediaMetadata,
                                playbackState = playbackState,
                                isPlaying = isPlaying,
                                canSkipPrevious = canSkipPrevious,
                                canSkipNext = canSkipNext,
                                playerConnection = playerConnection,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.52f),
                                    modifier = Modifier.size(18.dp),
                                )
                                ApplePillSlider(
                                    progress = volumeFraction,
                                    trackHeight = 6.dp,
                                    expandedTrackHeight = 9.dp,
                                    onProgressChange = { frac ->
                                        volumeFraction = frac
                                        playerConnection.service.playerVolume.value = frac
                                    },
                                    onProgressChangeFinished = {},
                                    modifier = Modifier.weight(1f),
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.52f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppleBottomUtilityButton(
                            icon = Icons.Rounded.FormatQuote,
                            active = showInlineLyrics,
                            onClick = { showInlineLyrics = !showInlineLyrics },
                        )
                        AppleBottomUtilityButton(
                            icon = Icons.Rounded.Airplay,
                            active = false,
                            onClick = onMenuClick,
                        )
                        AppleBottomUtilityButton(
                            icon = Icons.AutoMirrored.Rounded.QueueMusic,
                            active = false,
                            onClick = onQueueClick,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleMusicProgressSection(
    activePosition: Long,
    duration: Long,
    safeDuration: Long,
    progress: Float,
    onSliderValueChange: (Long) -> Unit,
    onSliderValueChangeFinished: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        ApplePillSlider(
            progress = progress,
            trackHeight = 6.dp,
            expandedTrackHeight = 10.dp,
            onProgressChange = { frac ->
                onSliderValueChange((frac * safeDuration).toLong())
            },
            onProgressChangeFinished = onSliderValueChangeFinished,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = makeTimeString(activePosition),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = 0.52f),
            )
            val remaining = (duration - activePosition).coerceAtLeast(0L)
            Text(
                text = if (duration > 0L) "-${makeTimeString(remaining)}" else "--:--",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = 0.52f),
            )
        }
    }
}

@Composable
private fun AppleMusicQualityBadge(
    currentFormat: FormatEntity?,
    modifier: Modifier = Modifier,
) {
    val qualityLabel: String? = if (currentFormat == null) {
        null
    } else {
        val parts = ArrayList<String>(2)
        currentFormat.formattedBitrate()?.let { parts.add(it) }
        currentFormat.formattedSampleRate()?.let { parts.add(it) }
        val details = parts.joinToString(" · ")
        if (details.isNotBlank()) "Lossless  $details" else "Lossless  ${currentFormat.codecLabel()}"
    }

    if (qualityLabel != null) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White.copy(alpha = 0.14f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = qualityLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp,
                    ),
                    color = Color.White.copy(alpha = 0.90f),
                )
            }
        }
    }
}

@Composable
private fun AppleMusicTransportControls(
    mediaMetadata: MediaMetadata,
    playbackState: Int,
    isPlaying: Boolean,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    playerConnection: PlayerConnection,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppleTransportIconButton(
            icon = if (mediaMetadata.isPodcast) Icons.Rounded.Replay10 else Icons.Rounded.SkipPrevious,
            enabled = if (mediaMetadata.isPodcast) true else canSkipPrevious,
            size = 44.dp,
            onClick = {
                if (mediaMetadata.isPodcast) {
                    playerConnection.player.seekTo((playerConnection.player.currentPosition - 10_000L).coerceAtLeast(0L))
                } else {
                    playerConnection.seekToPrevious()
                }
            },
        )

        val playInteraction = remember { MutableInteractionSource() }
        val playPressed by playInteraction.collectIsPressedAsState()
        val playScale by animateFloatAsState(
            targetValue = if (playPressed) 0.86f else 1f,
            animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
            label = "applePlayScale",
        )

        Box(
            modifier = Modifier
                .size(64.dp)
                .graphicsLayer {
                    scaleX = playScale
                    scaleY = playScale
                }
                .clip(CircleShape)
                .clickable(
                    interactionSource = playInteraction,
                    indication = null,
                ) {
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
                tint = Color.White,
                modifier = Modifier.size(54.dp),
            )
        }

        AppleTransportIconButton(
            icon = if (mediaMetadata.isPodcast) Icons.Rounded.Forward30 else Icons.Rounded.SkipNext,
            enabled = if (mediaMetadata.isPodcast) true else canSkipNext,
            size = 44.dp,
            onClick = {
                if (mediaMetadata.isPodcast) {
                    playerConnection.player.seekTo(playerConnection.player.currentPosition + 30_000L)
                } else {
                    playerConnection.seekToNext()
                }
            },
        )
    }
}

@Composable
private fun ApplePillSlider(
    progress: Float,
    trackHeight: Dp,
    expandedTrackHeight: Dp,
    onProgressChange: (Float) -> Unit,
    onProgressChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress) }
    val displayFraction = (if (isDragging) dragFraction else progress).coerceIn(0f, 1f)

    val animatedHeight by animateDpAsState(
        targetValue = if (isDragging) expandedTrackHeight else trackHeight,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "applePillHeight",
    )

    Box(
        modifier = modifier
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
                .height(animatedHeight)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.22f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(displayFraction)
                    .fillMaxHeight()
                    .background(Color.White.copy(alpha = if (isDragging) 0.96f else 0.78f)),
            )
        }
    }
}

@Composable
private fun AppleGlassRoundButton(
    icon: ImageVector,
    size: Dp,
    iconSize: Dp,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.16f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun AppleTransportIconButton(
    icon: ImageVector,
    enabled: Boolean,
    size: Dp,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.85f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "appleTransportScale",
    )

    Box(
        modifier = Modifier
            .size(size + 12.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = enabled,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = if (enabled) 0.95f else 0.30f),
            modifier = Modifier.size(size),
        )
    }
}

@Composable
private fun AppleBottomUtilityButton(
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) Color.White.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) Color.White else Color.White.copy(alpha = 0.62f),
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun AppleMusicRotatingArtworkBackground(
    thumbnailUrl: String?,
    gradientColors: List<Color>,
    modifier: Modifier = Modifier,
) {
    val highResUrl = remember(thumbnailUrl) { thumbnailUrl?.highRes() }
    val infiniteTransition = rememberInfiniteTransition(label = "appleLyricsBackdropMotion")
    val slowAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "appleLyricsMeshRotation",
    )
    val c1 = gradientColors.getOrElse(0) { Color(0xFF1D2434) }
    val c2 = gradientColors.getOrElse(1) { c1.copy(alpha = 0.85f) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0D)),
    ) {
        if (highResUrl != null) {
            AsyncImage(
                model = highResUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.65f
                        scaleY = 1.65f
                        rotationZ = slowAngle
                    }
                    .blur(95.dp, edgeTreatment = BlurredEdgeTreatment.Unbounded),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to c1.copy(alpha = 0.42f),
                        0.55f to c2.copy(alpha = 0.38f),
                        1.0f to Color.Black.copy(alpha = 0.64f),
                    ),
                ),
        )
    }
}

@Composable
fun AppleSkipGlyph(
    forward: Boolean = true,
    isNext: Boolean = forward,
    color: Color = Color.White,
    tint: Color = color,
    modifier: Modifier = Modifier,
) {
    Icon(
        imageVector = if (isNext) Icons.Rounded.SkipNext else Icons.Rounded.SkipPrevious,
        contentDescription = null,
        tint = tint,
        modifier = modifier,
    )
}
