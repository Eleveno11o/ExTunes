/*
 * ArchiveTune (2026) — Unified Single-Screen Apple Music iOS Player & Synchronized Lyrics for ExTunes
 * Real CanvasArtworkPlayer + balanced wide left/right lyrics + DstIn edge feathering + auto-hide controls
 * GPL-3.0 License
 */

package moe.rukamori.archivetune.ui.player

import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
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
import moe.rukamori.archivetune.R
import moe.rukamori.archivetune.canvas.CanvasSource
import moe.rukamori.archivetune.constants.LyricsMode
import moe.rukamori.archivetune.constants.LyricsModeKey
import moe.rukamori.archivetune.db.entities.FormatEntity
import moe.rukamori.archivetune.db.entities.LyricsEntity
import moe.rukamori.archivetune.db.entities.codecLabel
import moe.rukamori.archivetune.db.entities.formattedBitrate
import moe.rukamori.archivetune.db.entities.formattedSampleRate
import moe.rukamori.archivetune.db.entities.needsRemoteFetch
import moe.rukamori.archivetune.extensions.togglePlayPause
import moe.rukamori.archivetune.models.MediaMetadata
import moe.rukamori.archivetune.playback.PlayerConnection
import moe.rukamori.archivetune.ui.component.LyricsEnhanced
import moe.rukamori.archivetune.ui.component.LyricsSearchingIndicator
import moe.rukamori.archivetune.ui.component.LyricsV2
import moe.rukamori.archivetune.ui.component.buildLyricsSourceLabel
import moe.rukamori.archivetune.ui.theme.rememberArchiveTuneLyricsFontFamily
import moe.rukamori.archivetune.ui.utils.highRes
import moe.rukamori.archivetune.ui.utils.navigateToAlbum
import moe.rukamori.archivetune.ui.utils.navigateToArtist
import moe.rukamori.archivetune.utils.makeTimeString
import moe.rukamori.archivetune.utils.rememberEnumPreference
import moe.rukamori.archivetune.viewmodels.LyricsRenderScreenState
import moe.rukamori.archivetune.viewmodels.LyricsRenderViewModel

@OptIn(UnstableApi::class)
@Suppress("UNUSED_PARAMETER")
@Composable
fun AppleMusicPlayerContent(
    mediaMetadata: MediaMetadata,
    currentFormat: FormatEntity?,
    canvasSource: CanvasSource?,
    canvasPrimaryUrl: String?,
    canvasFallbackUrl: String?,
    canvasVerticalUrl: String? = null,
    canvasVideoVerticalUrl: String? = null,
    isPlayerExpanded: Boolean,
    isLyricsVisible: Boolean = false,
    lyricsSyncOffset: Int = 0,
    onLyricsSyncOffsetChange: (Int) -> Unit = {},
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
    lyricsRenderViewModel: LyricsRenderViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val lyricsMode by rememberEnumPreference(LyricsModeKey, LyricsMode.ENHANCED)
    val currentLyrics by playerConnection.currentLyrics.collectAsStateWithLifecycle(initialValue = null)
    val lyricsRenderState by lyricsRenderViewModel.state.collectAsStateWithLifecycle()
    val backdropHazeState = rememberHazeState()

    var autoControlsVisible by remember { mutableStateOf(true) }
    var touchTick by remember { mutableIntStateOf(0) }
    val isScrubbing = sliderPosition != null

    LaunchedEffect(isLyricsVisible, isPlaying, isScrubbing, touchTick) {
        autoControlsVisible = true
        if (!isLyricsVisible || !isPlaying || isScrubbing) return@LaunchedEffect
        delay(3800L)
        autoControlsVisible = false
    }

    val lyricsHelper = remember(context) {
        EntryPointAccessors
            .fromApplication(
                context.applicationContext,
                moe.rukamori.archivetune.di.LyricsHelperEntryPoint::class.java,
            ).lyricsHelper()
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

    val lyricsSourceLabel = currentLyrics
        ?.takeIf { entity -> entity.lyrics != LyricsEntity.LYRICS_NOT_FOUND }
        ?.let { entity ->
            when {
                entity.source == LyricsEntity.Source.EMBEDDED.value -> {
                    AnnotatedString(
                        stringResource(R.string.lyrics_source_label, stringResource(R.string.lyrics_source_embedded)),
                    )
                }
                entity.provider != null -> {
                    val label = stringResource(R.string.lyrics_source_label, entity.provider)
                    remember(label, entity.provider, entity.providerUrl, entity.providerAuthor, entity.providerAuthorUrl) {
                        buildLyricsSourceLabel(
                            text = label,
                            providerName = entity.provider,
                            providerUrl = entity.providerUrl,
                            author = entity.providerAuthor,
                            authorUrl = entity.providerAuthorUrl,
                        )
                    }
                }
                else -> null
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
    val hasAnimatedCover = !resolvedPrimaryUrl.isNullOrBlank() || !resolvedFallbackUrl.isNullOrBlank()

    val highResUrl = remember(mediaMetadata.thumbnailUrl) { mediaMetadata.thumbnailUrl?.highRes() }

    val rawC3 = gradientColors.getOrElse(2) { gradientColors.firstOrNull() ?: Color(0xFF28282E) }
    val tunedC3 = remember(rawC3) { tuneAppleMusicBackdropColor(rawC3, targetMaxLuminance = 0.22f) }
    val c3 by animateColorAsState(targetValue = tunedC3, animationSpec = tween(900), label = "amC3")

    val artworkScale by animateFloatAsState(
        targetValue = if (isPlaying) 1.0f else 0.85f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessLow,
        ),
        label = "amArtworkScale",
    )

    val lyricsMorph by animateFloatAsState(
        targetValue = if (isLyricsVisible) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = 260f,
        ),
        label = "amUnifiedLyricsMorph",
    )

    val activePosition = sliderPosition ?: position
    val safeDuration = duration.coerceAtLeast(1L)
    val progress = (activePosition.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    val remainingMs = (duration - activePosition).coerceAtLeast(0L)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c3)
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    touchTick++
                }
            },
    ) {
        AppleMusicRotatingArtworkBackground(
            thumbnailUrl = mediaMetadata.thumbnailUrl,
            gradientColors = gradientColors,
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(backdropHazeState),
        )

        if (hasAnimatedCover && !landscape) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.72f)
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        alpha = (1f - lyricsMorph * 1.5f).coerceIn(0f, 1f)
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                0.0f to Color.Black,
                                0.62f to Color.Black,
                                1.0f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    },
            ) {
                AsyncImage(
                    model = highResUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                CanvasArtworkPlayer(
                    source = canvasSource,
                    primaryUrl = resolvedPrimaryUrl,
                    fallbackUrl = resolvedFallbackUrl,
                    isPlaying = isPlaying && isPlayerExpanded && !isLyricsVisible,
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
                    modifier = Modifier.fillMaxSize(),
                )
            }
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
                    .padding(horizontal = 32.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(32.dp),
            ) {
                Box(
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLyricsVisible) {
                        AppleMusicInlineLyricsPane(
                            lyricsMode = lyricsMode,
                            lyricsState = lyricsRenderState,
                            sliderPositionProvider = { sliderPosition },
                            sourceLabel = lyricsSourceLabel,
                            lyricsSyncOffset = lyricsSyncOffset,
                            backdropHazeState = backdropHazeState,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight(0.88f)
                                .aspectRatio(1f)
                                .graphicsLayer {
                                    scaleX = artworkScale
                                    scaleY = artworkScale
                                }
                                .shadow(
                                    elevation = if (isPlaying) 28.dp else 10.dp,
                                    shape = RoundedCornerShape(14.dp),
                                    ambientColor = Color.Black.copy(alpha = 0.65f),
                                    spotColor = Color.Black.copy(alpha = 0.80f),
                                )
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF1C1C20)),
                        ) {
                            AsyncImage(
                                model = highResUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            if (hasAnimatedCover) {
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
                }

                Column(
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    AppleMusicTrackHeaderRow(
                        mediaMetadata = mediaMetadata,
                        currentSongLiked = currentSongLiked,
                        onLikeClick = { playerConnection.toggleLike() },
                        onMenuClick = onMenuClick,
                        onCollapseClick = onCollapseClick,
                        navController = navController,
                    )
                    AppleMusicBottomControls(
                        currentFormat = currentFormat,
                        showAudioBadge = true,
                        playbackState = playbackState,
                        isPlaying = isPlaying,
                        isLyricsVisible = isLyricsVisible,
                        canSkipPrevious = canSkipPrevious,
                        canSkipNext = canSkipNext,
                        activePosition = activePosition,
                        duration = duration,
                        safeDuration = safeDuration,
                        progress = progress,
                        remainingMs = remainingMs,
                        volumeFraction = volumeFraction,
                        onVolumeChange = onVolumeChange,
                        onQueueClick = onQueueClick,
                        onLyricsClick = onLyricsClick,
                        onSliderValueChange = onSliderValueChange,
                        onSliderValueChangeFinished = onSliderValueChangeFinished,
                        playerConnection = playerConnection,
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
                    .padding(horizontal = 28.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(36.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.38f))
                        .clickable {
                            if (isLyricsVisible) onLyricsClick() else onCollapseClick()
                        },
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isLyricsVisible,
                        enter = fadeIn(tween(260, delayMillis = 80)),
                        exit = fadeOut(tween(160)),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 66.dp),
                    ) {
                        AppleMusicInlineLyricsPane(
                            lyricsMode = lyricsMode,
                            lyricsState = lyricsRenderState,
                            sliderPositionProvider = { sliderPosition },
                            sourceLabel = lyricsSourceLabel,
                            lyricsSyncOffset = lyricsSyncOffset,
                            backdropHazeState = backdropHazeState,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = isLyricsVisible,
                        enter = fadeIn(tween(260, delayMillis = 90)),
                        exit = fadeOut(tween(140)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .align(Alignment.TopStart)
                            .padding(start = 66.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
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
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                                    color = Color.White.copy(alpha = 0.68f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.basicMarquee(),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.18f))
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
                    }

                    if (!hasAnimatedCover || isLyricsVisible) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    val w = size.width
                                    val h = size.height
                                    if (w > 0f && h > 0f) {
                                        val largeSide = (w * 0.95f).coerceAtMost(h * 0.92f)
                                        val miniSide = 54.dp.toPx()
                                        val baseScale = if (isLyricsVisible) 1f else artworkScale
                                        val currentSide = (largeSide * baseScale) * (1f - lyricsMorph) + miniSide * lyricsMorph
                                        val s = (currentSide / largeSide).coerceIn(0.1f, 1.1f)

                                        val startLeft = (w - largeSide) / 2f
                                        val startTop = (h - largeSide) / 2f
                                        val curLeft = startLeft * (1f - lyricsMorph)
                                        val curTop = startTop * (1f - lyricsMorph)

                                        scaleX = s
                                        scaleY = s
                                        translationX = (curLeft + currentSide / 2f) - (w / 2f)
                                        translationY = (curTop + currentSide / 2f) - (h / 2f)
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            val cornerDp = (14f - 6f * lyricsMorph).dp
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.95f)
                                    .aspectRatio(1f)
                                    .shadow(
                                        elevation = if (isPlaying && !isLyricsVisible) 28.dp else 8.dp,
                                        shape = RoundedCornerShape(cornerDp),
                                        ambientColor = Color.Black.copy(alpha = 0.65f),
                                        spotColor = Color.Black.copy(alpha = 0.80f),
                                    )
                                    .clip(RoundedCornerShape(cornerDp))
                                    .background(Color(0xFF1C1C20))
                                    .clickable(enabled = isLyricsVisible) { onLyricsClick() },
                            ) {
                                AsyncImage(
                                    model = highResUrl,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = !isLyricsVisible,
                    enter = fadeIn(tween(240)),
                    exit = fadeOut(tween(140)),
                ) {
                    Column(modifier = Modifier.padding(bottom = 14.dp)) {
                        AppleMusicTrackHeaderRow(
                            mediaMetadata = mediaMetadata,
                            currentSongLiked = currentSongLiked,
                            onLikeClick = { playerConnection.toggleLike() },
                            onMenuClick = onMenuClick,
                            onCollapseClick = onCollapseClick,
                            navController = navController,
                        )
                    }
                }

                AnimatedVisibility(
                    visible = !isLyricsVisible || autoControlsVisible,
                    enter = expandVertically(
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 240f),
                        expandFrom = Alignment.Top,
                    ) + slideInVertically(
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 240f),
                        initialOffsetY = { it / 3 },
                    ) + fadeIn(tween(240)),
                    exit = shrinkVertically(
                        animationSpec = spring(dampingRatio = 0.90f, stiffness = 240f),
                        shrinkTowards = Alignment.Top,
                    ) + slideOutVertically(
                        animationSpec = spring(dampingRatio = 0.90f, stiffness = 240f),
                        targetOffsetY = { it / 3 },
                    ) + fadeOut(tween(200)),
                ) {
                    AppleMusicBottomControls(
                        currentFormat = currentFormat,
                        showAudioBadge = true,
                        playbackState = playbackState,
                        isPlaying = isPlaying,
                        isLyricsVisible = isLyricsVisible,
                        canSkipPrevious = canSkipPrevious,
                        canSkipNext = canSkipNext,
                        activePosition = activePosition,
                        duration = duration,
                        safeDuration = safeDuration,
                        progress = progress,
                        remainingMs = remainingMs,
                        volumeFraction = volumeFraction,
                        onVolumeChange = onVolumeChange,
                        onQueueClick = onQueueClick,
                        onLyricsClick = onLyricsClick,
                        onSliderValueChange = onSliderValueChange,
                        onSliderValueChangeFinished = onSliderValueChangeFinished,
                        playerConnection = playerConnection,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleMusicInlineLyricsPane(
    lyricsMode: LyricsMode,
    lyricsState: LyricsRenderScreenState,
    sliderPositionProvider: () -> Long?,
    sourceLabel: AnnotatedString?,
    lyricsSyncOffset: Int,
    backdropHazeState: dev.chrisbanes.haze.HazeState,
    modifier: Modifier = Modifier,
) {
    val balancedWideModifier = modifier.layout { measurable, constraints ->
        val extraPx = 16.dp.roundToPx()
        val placeable = measurable.measure(
            constraints.copy(
                minWidth = (constraints.minWidth + extraPx).coerceAtLeast(0),
                maxWidth = if (constraints.maxWidth == Constraints.Infinity) {
                    Constraints.Infinity
                } else {
                    constraints.maxWidth + extraPx
                },
            ),
        )
        layout(constraints.maxWidth, placeable.height) {
            placeable.placeRelative(x = -8.dp.roundToPx(), y = 0)
        }
    }

    when (lyricsMode) {
        LyricsMode.V2 -> {
            if (lyricsState is LyricsRenderScreenState.Loading) {
                val lyricsFontFamily = rememberArchiveTuneLyricsFontFamily()
                val searchingBaseStyle = MaterialTheme.typography.headlineSmall
                Box(
                    modifier = balancedWideModifier,
                    contentAlignment = Alignment.Center,
                ) {
                    LyricsSearchingIndicator(
                        textColor = Color.White,
                        textStyle = searchingBaseStyle.copy(
                            fontWeight = FontWeight.Bold,
                            fontFamily = lyricsFontFamily,
                            textAlign = TextAlign.Center,
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                }
            } else {
                LyricsV2(
                    lyricsState = lyricsState,
                    sliderPositionProvider = sliderPositionProvider,
                    lyricsSyncOffset = lyricsSyncOffset,
                    modifier = balancedWideModifier,
                    sourceLabel = sourceLabel,
                    textColorOverride = Color.White,
                    backdropHazeState = backdropHazeState,
                )
            }
        }

        LyricsMode.ENHANCED -> {
            LyricsEnhanced(
                lyricsState = lyricsState,
                sliderPositionProvider = sliderPositionProvider,
                lyricsSyncOffset = lyricsSyncOffset,
                modifier = balancedWideModifier,
                sourceLabel = sourceLabel,
                textColorOverride = Color.White,
                backdropHazeState = backdropHazeState,
            )
        }
    }
}

@Composable
private fun AppleMusicTrackHeaderRow(
    mediaMetadata: MediaMetadata,
    currentSongLiked: Boolean,
    onLikeClick: () -> Unit,
    onMenuClick: () -> Unit,
    onCollapseClick: () -> Unit,
    navController: NavController,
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

        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f))
                .clickable { onLikeClick() },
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
                .background(Color.White.copy(alpha = 0.18f))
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
}

@Composable
private fun AppleMusicBottomControls(
    currentFormat: FormatEntity?,
    showAudioBadge: Boolean,
    playbackState: Int,
    isPlaying: Boolean,
    isLyricsVisible: Boolean,
    canSkipPrevious: Boolean,
    canSkipNext: Boolean,
    activePosition: Long,
    duration: Long,
    safeDuration: Long,
    progress: Float,
    remainingMs: Long,
    volumeFraction: Float,
    onVolumeChange: (Float) -> Unit,
    onQueueClick: () -> Unit,
    onLyricsClick: () -> Unit,
    onSliderValueChange: (Long) -> Unit,
    onSliderValueChangeFinished: () -> Unit,
    playerConnection: PlayerConnection,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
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
                    color = Color.White.copy(alpha = 0.62f),
                )

                if (currentFormat != null && showAudioBadge) {
                    AppleMusicAudioQualityBadge(format = currentFormat)
                }

                Text(
                    text = if (duration > 0L) "-${makeTimeString(remainingMs)}" else "--:--",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = Color.White.copy(alpha = 0.62f),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 2.dp),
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.62f),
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
                tint = Color.White.copy(alpha = 0.62f),
                modifier = Modifier.size(16.dp),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onLyricsClick) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isLyricsVisible) Color.White.copy(alpha = 0.24f) else Color.Transparent)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.lyrics),
                        contentDescription = null,
                        tint = if (isLyricsVisible) Color.White else Color.White.copy(alpha = 0.68f),
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            IconButton(onClick = onQueueClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.68f),
                    modifier = Modifier.size(23.dp),
                )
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
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(5.dp))
                .background(Color.White.copy(alpha = 0.16f))
                .padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.GraphicEq,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.88f),
                modifier = Modifier.size(11.dp),
            )
            Text(
                text = codec,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp,
                ),
                color = Color.White.copy(alpha = 0.90f),
            )
        }

        if (specsText.isNotBlank()) {
            Text(
                text = specsText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp,
                ),
                color = Color.White.copy(alpha = 0.58f),
                maxLines = 1,
            )
        }
    }
}

private fun tuneAppleMusicBackdropColor(color: Color, targetMaxLuminance: Float): Color {
    val lum = color.luminance()
    return if (lum > targetMaxLuminance && lum > 0.001f) {
        val factor = (targetMaxLuminance / lum).coerceIn(0.45f, 0.92f)
        Color(
            red = (color.red * factor).coerceIn(0f, 1f),
            green = (color.green * factor).coerceIn(0f, 1f),
            blue = (color.blue * factor).coerceIn(0f, 1f),
            alpha = 1f,
        )
    } else if (lum < 0.08f) {
        Color(
            red = (color.red + 0.14f).coerceIn(0f, 1f),
            green = (color.green + 0.14f).coerceIn(0f, 1f),
            blue = (color.blue + 0.16f).coerceIn(0f, 1f),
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
internal fun ApplePlayPauseGlyph(
    isPlaying: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (isPlaying) {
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
                style = Stroke(
                    width = size.width * 0.06f,
                    join = StrokeJoin.Round,
                ),
            )
        }
    }
}

@Composable
internal fun AppleSkipGlyph(
    isNext: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val top = h * 0.22f
        val bottom = h * 0.78f
        val midY = h * 0.50f
        val triWidth = w * 0.45f
        val roundStroke = Stroke(
            width = w * 0.055f,
            join = StrokeJoin.Round,
        )

        if (isNext) {
            drawRoundedTriangle(color, w * 0.07f, w * 0.07f + triWidth, top, bottom, midY, true, roundStroke)
            drawRoundedTriangle(color, w * 0.48f, w * 0.48f + triWidth, top, bottom, midY, true, roundStroke)
        } else {
            drawRoundedTriangle(color, w * 0.07f, w * 0.07f + triWidth, top, bottom, midY, false, roundStroke)
            drawRoundedTriangle(color, w * 0.48f, w * 0.48f + triWidth, top, bottom, midY, false, roundStroke)
        }
    }
}

private fun DrawScope.drawRoundedTriangle(
    color: Color,
    left: Float,
    right: Float,
    top: Float,
    bottom: Float,
    midY: Float,
    pointRight: Boolean,
    stroke: Stroke,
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
    drawPath(path = path, color = color, style = stroke)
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

@Composable
fun AppleMusicRotatingArtworkBackground(
    thumbnailUrl: String?,
    gradientColors: List<Color>,
    modifier: Modifier = Modifier,
) {
    val highResUrl = remember(thumbnailUrl) { thumbnailUrl?.highRes() }
    val rawC3 = gradientColors.getOrElse(2) { gradientColors.firstOrNull() ?: Color(0xFF28282E) }
    val tunedC3 = remember(rawC3) { tuneAppleMusicBackdropColor(rawC3, targetMaxLuminance = 0.22f) }
    val c3 by animateColorAsState(targetValue = tunedC3, animationSpec = tween(900), label = "amLyricsC3")

    val infiniteTransition = rememberInfiniteTransition(label = "amLyricsArtworkMesh")
    val rotation1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "amLyricsRot1",
    )
    val rotation2 by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 36000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "amLyricsRot2",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(c3),
    ) {
        AsyncImage(
            model = highResUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 3.2f
                    scaleY = 3.2f
                    rotationZ = rotation1
                }
                .blur(90.dp),
        )
        AsyncImage(
            model = highResUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = 3.6f
                    scaleY = 3.6f
                    rotationZ = rotation2
                    alpha = 0.65f
                }
                .blur(100.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.16f),
                            Color.Black.copy(alpha = 0.24f),
                            Color.Black.copy(alpha = 0.36f),
                        ),
                    ),
                ),
        )
    }
}
