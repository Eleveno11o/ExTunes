/*
 * ArchiveTune (2026) — 120fps Lag-Free Scrollable 1:1 Spotify Now Playing & Full Lyrics UI for ExTunes
 * Fixed non-scrolling Canvas background + scrolling cards sliding over Canvas + high-contrast Lossless badge
 * GPL-3.0 License
 */

package moe.rukamori.archivetune.ui.player

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SpeakerGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Player.STATE_BUFFERING
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.common.Player.STATE_READY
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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import moe.rukamori.archivetune.LocalDatabase
import moe.rukamori.archivetune.LocalPlayerConnection
import moe.rukamori.archivetune.canvas.CanvasSource
import moe.rukamori.archivetune.constants.LyricsControlsVisibility
import moe.rukamori.archivetune.constants.LyricsControlsVisibilityKey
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
import moe.rukamori.archivetune.ui.component.LocalMenuState
import moe.rukamori.archivetune.ui.component.LyricsEnhanced
import moe.rukamori.archivetune.ui.component.LyricsV2
import moe.rukamori.archivetune.ui.menu.LyricsMenu
import moe.rukamori.archivetune.ui.utils.highRes
import moe.rukamori.archivetune.ui.utils.navigateToAlbum
import moe.rukamori.archivetune.ui.utils.navigateToArtist
import moe.rukamori.archivetune.utils.makeTimeString
import moe.rukamori.archivetune.utils.rememberEnumPreference
import moe.rukamori.archivetune.viewmodels.LyricsRenderScreenState
import moe.rukamori.archivetune.viewmodels.LyricsRenderViewModel

private val SpotifyGreen = Color(0xFF1ED760)
private val SpotifyDarkBase = Color(0xFF121212)
private val SpotifyCardSurface = Color(0xFF1E1E1E)

internal object SpotifySharedColors {
    var activeLyricsCardColor by mutableStateOf(Color(0xFF6B2A1A))
}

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
    lyricsRenderViewModel: LyricsRenderViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val database = LocalDatabase.current
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsState()
    val lyricsMode by rememberEnumPreference(LyricsModeKey, LyricsMode.ENHANCED)
    val currentLyrics by playerConnection.currentLyrics.collectAsStateWithLifecycle(initialValue = null)
    val lyricsRenderState by lyricsRenderViewModel.state.collectAsStateWithLifecycle()

    val lyricsHelper = remember(context) {
        EntryPointAccessors
            .fromApplication(
                context.applicationContext,
                LyricsHelperEntryPoint::class.java,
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

    val rawTint = gradientColors.firstOrNull() ?: Color(0xFF5A2323)
    val tunedTint = remember(rawTint) { tuneSpotifyBackdropColor(rawTint) }
    val topTint by animateColorAsState(
        targetValue = tunedTint,
        animationSpec = tween(750),
        label = "spotifyTopTint",
    )

    val lyricsCardColor by animateColorAsState(
        targetValue = tuneSpotifyLyricsCardColor(rawTint),
        animationSpec = tween(750),
        label = "spotifyLyricsCard",
    )

    LaunchedEffect(lyricsCardColor) {
        SpotifySharedColors.activeLyricsCardColor = lyricsCardColor
    }

    val backgroundBrush = remember(topTint) {
        Brush.verticalGradient(
            0.0f to topTint,
            0.52f to topTint.copy(alpha = 0.45f),
            0.78f to SpotifyDarkBase,
            1.0f to SpotifyDarkBase,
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
    val progress = (activePosition.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(SpotifyDarkBase)
            .background(backgroundBrush),
    ) {
        // Layer paling belakang (DIAM / TIDAK IKUT TERGULIR): Canvas & gradasi gelapnya
        if (hasCanvas && !landscape) {
            Box(modifier = Modifier.fillMaxSize()) {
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
                                0.0f to Color.Black.copy(alpha = 0.56f),
                                0.22f to Color.Black.copy(alpha = 0.14f),
                                0.44f to Color.Black.copy(alpha = 0.35f),
                                0.64f to SpotifyDarkBase.copy(alpha = 0.88f),
                                0.76f to SpotifyDarkBase,
                                1.0f to SpotifyDarkBase,
                            ),
                        ),
                )
            }
        }

        if (landscape) {
            val scrollState = rememberScrollState()
            val isPreviewVisible by remember { derivedStateOf { scrollState.value > 20 } }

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
                            .shadow(18.dp, RoundedCornerShape(8.dp))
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
                        .fillMaxHeight()
                        .verticalScroll(scrollState)
                        .padding(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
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
                        progress = progress,
                        currentSongLiked = currentSongLiked,
                        hasCanvasBackground = false,
                        onCollapseClick = onCollapseClick,
                        onQueueClick = onQueueClick,
                        onSliderValueChange = onSliderValueChange,
                        onSliderValueChangeFinished = onSliderValueChangeFinished,
                        playerConnection = playerConnection,
                        navController = navController,
                    )

                    SpotifyLyricsPreviewCard(
                        lyricsMode = lyricsMode,
                        lyricsRenderState = lyricsRenderState,
                        sliderPosition = sliderPosition,
                        lyricsCardColor = lyricsCardColor,
                        isVisible = isPreviewVisible,
                        onLyricsClick = onLyricsClick,
                    )

                    SpotifyCreditsCard(
                        mediaMetadata = mediaMetadata,
                        currentFormat = currentFormat,
                        onMenuClick = onMenuClick,
                        onCollapseClick = onCollapseClick,
                        navController = navController,
                    )

                    SpotifyExploreCard(
                        mediaMetadata = mediaMetadata,
                        topTint = topTint,
                        onCollapseClick = onCollapseClick,
                        navController = navController,
                    )
                }
            }
        } else {
            val listState = rememberLazyListState()
            val showStickyMiniHeader by remember {
                derivedStateOf {
                    listState.firstVisibleItemIndex > 0
                }
            }
            val isPreviewScrolledIntoView by remember {
                derivedStateOf {
                    listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 40
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(
                            WindowInsets.systemBars.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
                            ),
                        ),
                    contentPadding = PaddingValues(bottom = 36.dp),
                ) {
                    item(key = "spotify_hero") {
                        Column(
                            modifier = Modifier
                                .fillParentMaxHeight(0.89f)
                                .fillMaxWidth(),
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            // Header atas ikut tergulir ke atas bersama konten hero
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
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
                                            letterSpacing = 1.0.sp,
                                            fontWeight = FontWeight.Normal,
                                        ),
                                        color = Color.White.copy(alpha = 0.78f),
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
                                        .padding(horizontal = 24.dp, vertical = 8.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    AsyncImage(
                                        model = highResUrl,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .shadow(
                                                elevation = 22.dp,
                                                shape = RoundedCornerShape(8.dp),
                                                ambientColor = Color.Black.copy(alpha = 0.65f),
                                                spotColor = Color.Black.copy(alpha = 0.85f),
                                            )
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF282828)),
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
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
                                    progress = progress,
                                    currentSongLiked = currentSongLiked,
                                    hasCanvasBackground = hasCanvas,
                                    onCollapseClick = onCollapseClick,
                                    onQueueClick = onQueueClick,
                                    onSliderValueChange = onSliderValueChange,
                                    onSliderValueChangeFinished = onSliderValueChangeFinished,
                                    playerConnection = playerConnection,
                                    navController = navController,
                                )
                            }
                        }
                    }

                    // Latar belakang gelap solid di balik kartu bawah agar Canvas di belakang tertutupi mulus saat di-scroll!
                    item(key = "spotify_lyrics_preview") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.18f to SpotifyDarkBase,
                                        1.0f to SpotifyDarkBase,
                                    ),
                                )
                                .padding(horizontal = 16.dp, vertical = 6.dp),
                        ) {
                            SpotifyLyricsPreviewCard(
                                lyricsMode = lyricsMode,
                                lyricsRenderState = lyricsRenderState,
                                sliderPosition = sliderPosition,
                                lyricsCardColor = lyricsCardColor,
                                isVisible = isPreviewScrolledIntoView,
                                onLyricsClick = onLyricsClick,
                            )
                        }
                    }

                    item(key = "spotify_credits_card") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SpotifyDarkBase)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            SpotifyCreditsCard(
                                mediaMetadata = mediaMetadata,
                                currentFormat = currentFormat,
                                onMenuClick = onMenuClick,
                                onCollapseClick = onCollapseClick,
                                navController = navController,
                            )
                        }
                    }

                    item(key = "spotify_explore_card") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(SpotifyDarkBase)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            SpotifyExploreCard(
                                mediaMetadata = mediaMetadata,
                                topTint = topTint,
                                onCollapseClick = onCollapseClick,
                                navController = navController,
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = showStickyMiniHeader,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(150)),
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SpotifyDarkBase.copy(alpha = 0.96f))
                            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${mediaMetadata.title} • ${mediaMetadata.artists.joinToString { it.name }}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                    ),
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.basicMarquee(),
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SpeakerGroup,
                                        contentDescription = null,
                                        tint = SpotifyGreen,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = currentFormat?.codecLabel() ?: "ExTunes",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                        color = SpotifyGreen,
                                    )
                                }
                            }

                            IconButton(
                                onClick = { playerConnection.toggleLike() },
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = if (currentSongLiked) Icons.Rounded.CheckCircle else Icons.Rounded.AddCircleOutline,
                                    contentDescription = null,
                                    tint = if (currentSongLiked) SpotifyGreen else Color.White,
                                    modifier = Modifier.size(24.dp),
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
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .background(Color.White.copy(alpha = 0.16f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .fillMaxHeight()
                                    .background(SpotifyGreen),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifyLyricsPreviewCard(
    lyricsMode: LyricsMode,
    lyricsRenderState: LyricsRenderScreenState,
    sliderPosition: Long?,
    lyricsCardColor: Color,
    isVisible: Boolean,
    onLyricsClick: () -> Unit,
) {
    val previewHazeState = rememberHazeState()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onLyricsClick() },
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .hazeSource(previewHazeState)
                .background(lyricsCardColor),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Lyrics preview",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                ),
                color = Color.White,
            )

            if (isVisible) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(8.dp)),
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
                                backdropHazeState = previewHazeState,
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
                                backdropHazeState = previewHazeState,
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { onLyricsClick() }
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text(
                    text = "Show lyrics",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                    ),
                    color = Color.Black,
                )
            }
        }
    }
}

@Composable
private fun SpotifyCreditsCard(
    mediaMetadata: MediaMetadata,
    currentFormat: FormatEntity?,
    onMenuClick: () -> Unit,
    onCollapseClick: () -> Unit,
    navController: NavController,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SpotifyCardSurface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Credits",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                ),
                color = Color.White,
            )
            Text(
                text = "Audio details",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                ),
                color = SpotifyGreen,
                modifier = Modifier.clickable { onMenuClick() },
            )
        }

        mediaMetadata.artists.forEachIndexed { index, artist ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        navController.navigateToArtist(artist.id)
                        onCollapseClick()
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = artist.name,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                        ),
                        color = Color.White,
                    )
                    Text(
                        text = if (index == 0) "Main Artist" else "Featured Artist",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "View",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                    )
                }
            }
        }

        if (currentFormat != null) {
            val audioInfo = listOfNotNull(
                currentFormat.codecLabel(),
                currentFormat.formattedBitrate(),
                currentFormat.formattedSampleRate(),
            ).joinToString(" · ")
            if (audioInfo.isNotBlank()) {
                Column {
                    Text(
                        text = audioInfo,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                        ),
                        color = Color.White,
                    )
                    Text(
                        text = "Active Stream Quality",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = Color.White.copy(alpha = 0.65f),
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotifyExploreCard(
    mediaMetadata: MediaMetadata,
    topTint: Color,
    onCollapseClick: () -> Unit,
    navController: NavController,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SpotifyCardSurface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Explore ${mediaMetadata.artists.firstOrNull()?.name ?: "Music"}",
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
            ),
            color = Color.White,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            mediaMetadata.artists.firstOrNull()?.let { artist ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(topTint.copy(alpha = 0.65f))
                        .clickable {
                            navController.navigateToArtist(artist.id)
                            onCollapseClick()
                        }
                        .padding(12.dp),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.35f),
                        modifier = Modifier
                            .size(44.dp)
                            .align(Alignment.TopEnd),
                    )
                    Text(
                        text = "${artist.name} Page",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            mediaMetadata.album?.let { album ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(140.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF2B2B2B))
                        .clickable {
                            navController.navigateToAlbum(album.id)
                            onCollapseClick()
                        }
                        .padding(12.dp),
                    contentAlignment = Alignment.BottomStart,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Album,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.35f),
                        modifier = Modifier
                            .size(44.dp)
                            .align(Alignment.TopEnd),
                    )
                    Text(
                        text = "Album: ${album.title}",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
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
    progress: Float,
    currentSongLiked: Boolean,
    hasCanvasBackground: Boolean,
    onCollapseClick: () -> Unit,
    onQueueClick: () -> Unit,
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
                    letterSpacing = (-0.3).sp,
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
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (mediaMetadata.explicit) {
                    Box(
                        modifier = Modifier
                            .size(15.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.White.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "E",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = SpotifyDarkBase,
                        )
                    }
                }
                Text(
                    text = mediaMetadata.artists.joinToString { it.name },
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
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
        SpotifyThumbSlider(
            progress = progress,
            onProgressChange = { frac ->
                onSliderValueChange((frac * safeDuration).toLong())
            },
            onProgressChangeFinished = onSliderValueChangeFinished,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = makeTimeString(activePosition),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = Color.White.copy(alpha = 0.65f),
            )
            Text(
                text = if (duration > 0L) makeTimeString(duration) else "--:--",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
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

        val playInteraction = remember { MutableInteractionSource() }
        val playPressed by playInteraction.collectIsPressedAsState()
        val playScale by animateFloatAsState(
            targetValue = if (playPressed) 0.90f else 1f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
            label = "spotifyPlayScale",
        )

        Box(
            modifier = Modifier
                .size(64.dp)
                .graphicsLayer {
                    scaleX = playScale
                    scaleY = playScale
                }
                .clip(CircleShape)
                .background(Color.White)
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
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val badgeText = remember(currentFormat) {
            val parts = listOfNotNull(
                currentFormat?.codecLabel(),
                currentFormat?.formattedBitrate(),
            )
            if (parts.isNotEmpty()) parts.joinToString(" · ") else "This Phone"
        }

        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (hasCanvasBackground) Color.Black.copy(alpha = 0.62f) else Color.Transparent)
                .padding(horizontal = if (hasCanvasBackground) 10.dp else 0.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.SpeakerGroup,
                contentDescription = null,
                tint = SpotifyGreen,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = SpotifyGreen,
            )
        }

        IconButton(
            onClick = onQueueClick,
            modifier = Modifier.size(32.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun SpotifyThumbSlider(
    progress: Float,
    onProgressChange: (Float) -> Unit,
    onProgressChangeFinished: () -> Unit,
) {
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(progress) }
    val displayFraction = (if (isDragging) dragFraction else progress).coerceIn(0f, 1f)

    val thumbSize by animateDpAsState(
        targetValue = if (isDragging) 14.dp else 11.dp,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMedium),
        label = "spotifyThumbSize",
    )

    BoxWithConstraints(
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
        val trackWidth = maxWidth
        val thumbOffset = (trackWidth - thumbSize) * displayFraction

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.5.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.25f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(displayFraction)
                    .fillMaxHeight()
                    .background(if (isDragging) SpotifyGreen else Color.White),
            )
        }

        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(thumbSize)
                .clip(CircleShape)
                .background(if (isDragging) SpotifyGreen else Color.White),
        )
    }
}

private fun tuneSpotifyBackdropColor(color: Color): Color {
    val lum = color.luminance()
    return if (lum > 0.36f && lum > 0.001f) {
        val factor = (0.36f / lum).coerceIn(0.45f, 0.88f)
        Color(
            red = (color.red * factor).coerceIn(0f, 1f),
            green = (color.green * factor).coerceIn(0f, 1f),
            blue = (color.blue * factor).coerceIn(0f, 1f),
            alpha = 1f,
        )
    } else if (lum < 0.09f) {
        Color(
            red = (color.red + 0.14f).coerceIn(0f, 1f),
            green = (color.green + 0.14f).coerceIn(0f, 1f),
            blue = (color.blue + 0.15f).coerceIn(0f, 1f),
            alpha = 1f,
        )
    } else {
        color.copy(alpha = 1f)
    }
}

private fun tuneSpotifyLyricsCardColor(color: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color.toArgb(), hsv)
    val vividSaturation = hsv[1].coerceAtLeast(0.42f).coerceAtMost(0.92f)
    val richValue = hsv[2].coerceIn(0.42f, 0.68f)
    return Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], vividSaturation, richValue)))
}

@Composable
fun SpotifyLyricsScreen(
    mediaMetadata: MediaMetadata,
    onBackClick: () -> Unit,
    lyricsSyncOffset: Int,
    onLyricsSyncOffsetChange: (Int) -> Unit,
    onQueueClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    lyricsRenderViewModel: LyricsRenderViewModel = hiltViewModel(),
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val player = playerConnection.player
    val menuState = LocalMenuState.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val playbackState by playerConnection.playbackState.collectAsStateWithLifecycle()
    val isPlaying by playerConnection.isPlaying.collectAsStateWithLifecycle()
    val currentLyrics by playerConnection.currentLyrics.collectAsStateWithLifecycle(initialValue = null)
    val lyricsRenderState by lyricsRenderViewModel.state.collectAsStateWithLifecycle()
    val lyricsMode by rememberEnumPreference(LyricsModeKey, LyricsMode.ENHANCED)
    val lyricsHazeState = rememberHazeState()

    val controlsVisibilityState = rememberEnumPreference(
        LyricsControlsVisibilityKey,
        LyricsControlsVisibility.SHOW,
    )

    var sliderPosition by remember(mediaMetadata.id) { mutableStateOf<Long?>(null) }

    val animatedBgColor by animateColorAsState(
        targetValue = SpotifySharedColors.activeLyricsCardColor,
        animationSpec = tween(400),
        label = "spotifyLyricsScreenBg",
    )

    BackHandler(onBack = onBackClick)

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(lyricsHazeState)
                .background(animatedBgColor),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(horizontal = if (isLandscape) 28.dp else 20.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBackClick) {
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
                        text = mediaMetadata.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                        ),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.basicMarquee(),
                    )
                    Text(
                        text = mediaMetadata.artists.joinToString { it.name },
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.basicMarquee(),
                    )
                }
                IconButton(
                    onClick = {
                        menuState.show {
                            LyricsMenu(
                                lyricsProvider = { currentLyrics },
                                mediaMetadataProvider = { mediaMetadata },
                                lyricsSyncOffset = lyricsSyncOffset,
                                onLyricsSyncOffsetChange = onLyricsSyncOffsetChange,
                                controlsVisibilityState = controlsVisibilityState,
                                onControlsVisibilityChange = { controlsVisibilityState.value = it },
                                onDismiss = menuState::dismiss,
                                lyricsRenderViewModel = lyricsRenderViewModel,
                            )
                        }
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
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
                                0.12f to Color.Black,
                                0.88f to Color.Black,
                                1.0f to Color.Transparent,
                            ),
                            blendMode = BlendMode.DstIn,
                        )
                    }
                    .padding(top = if (isLandscape) 12.dp else 56.dp, bottom = 6.dp),
            ) {
                when (lyricsMode) {
                    LyricsMode.V2 -> {
                        LyricsV2(
                            lyricsState = lyricsRenderState,
                            sliderPositionProvider = { sliderPosition },
                            lyricsSyncOffset = lyricsSyncOffset,
                            modifier = Modifier.fillMaxSize(),
                            sourceLabel = null,
                            textColorOverride = Color.White,
                            backdropHazeState = lyricsHazeState,
                        )
                    }
                    LyricsMode.ENHANCED -> {
                        LyricsEnhanced(
                            lyricsState = lyricsRenderState,
                            sliderPositionProvider = { sliderPosition },
                            lyricsSyncOffset = lyricsSyncOffset,
                            modifier = Modifier.fillMaxSize(),
                            sourceLabel = null,
                            textColorOverride = Color.White,
                            backdropHazeState = lyricsHazeState,
                        )
                    }
                }
            }

            SpotifyLyricsBottomBar(
                mediaId = mediaMetadata.id,
                player = player,
                playbackState = playbackState,
                isPlaying = isPlaying,
                sliderPosition = sliderPosition,
                onSliderPositionChange = { sliderPosition = it },
                onQueueClick = onQueueClick,
            )
        }
    }
}

@Composable
private fun SpotifyLyricsBottomBar(
    mediaId: String,
    player: Player,
    playbackState: Int,
    isPlaying: Boolean,
    sliderPosition: Long?,
    onSliderPositionChange: (Long?) -> Unit,
    onQueueClick: (() -> Unit)?,
) {
    val positionState = remember(mediaId) { mutableLongStateOf(player.currentPosition.coerceAtLeast(0L)) }
    val durationState = remember(mediaId) { mutableLongStateOf(player.duration) }

    LaunchedEffect(player, playbackState, mediaId) {
        if (playbackState != STATE_READY && playbackState != STATE_BUFFERING) return@LaunchedEffect
        while (isActive) {
            positionState.longValue = player.currentPosition.coerceAtLeast(0L)
            durationState.longValue = player.duration
            delay(300)
        }
    }

    val activePosition = sliderPosition ?: positionState.longValue
    val hasDuration = durationState.longValue != C.TIME_UNSET && durationState.longValue > 0L
    val safeDuration = if (hasDuration) durationState.longValue else 1L
    val progress = (activePosition.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            SpotifyThumbSlider(
                progress = progress,
                onProgressChange = { frac ->
                    onSliderPositionChange((frac * safeDuration).toLong())
                },
                onProgressChangeFinished = {
                    sliderPosition?.let {
                        player.seekTo(it)
                        positionState.longValue = it
                    }
                    onSliderPositionChange(null)
                },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = makeTimeString(activePosition),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = Color.White.copy(alpha = 0.72f),
                )
                Text(
                    text = if (hasDuration) makeTimeString(safeDuration) else "--:--",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
        }

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { player.togglePlayPause() },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(34.dp),
                )
            }

            if (onQueueClick != null) {
                IconButton(
                    onClick = onQueueClick,
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}
