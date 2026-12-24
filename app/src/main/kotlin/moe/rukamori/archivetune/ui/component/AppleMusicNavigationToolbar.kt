/*
 * ArchiveTune (2026)
 * © Rukamori — github.com
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package moe.rukamori.archivetune.ui.component

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import dev.chrisbanes.haze.HazeState
import moe.rukamori.archivetune.LocalAnimationsDisabled
import moe.rukamori.archivetune.constants.NavigationBarHeight
import moe.rukamori.archivetune.constants.NavigationBarMaxWidth
import moe.rukamori.archivetune.ui.screens.Screens
import kotlin.math.roundToInt

@Composable
internal fun AppleMusicNavigationToolbar(
    items: List<Screens>,
    pureBlack: Boolean,
    hazeState: HazeState,
    modifier: Modifier,
    isSelected: (Screens) -> Boolean,
    onItemClick: (Screens, Boolean) -> Unit,
    onSearchItemDoubleClick: (() -> Unit)?,
) {
    val groupedItems = remember(items) { items.filterNot { it == Screens.Search } }
    val hasSearch = Screens.Search in items
    val shape = remember { RoundedCornerShape(percent = 50) }
    val selectedIndex = groupedItems.indexOfFirst(isSelected)
    val animationsDisabled = LocalAnimationsDisabled.current
    val motionScheme = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val pillMotion = remember(scope) {
        GlassPillMotion(scope = scope, initialIndex = selectedIndex.coerceAtLeast(0))
    }
    pillMotion.reduceMotion = animationsDisabled

    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0) {
            pillMotion.animateTo(selectedIndex)
        }
    }

    val indicatorColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
    val tabRowBackdrop = rememberLayerBackdrop()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = NavigationBarMaxWidth)
                .fillMaxWidth()
                .height(NavigationBarHeight)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (groupedItems.isNotEmpty()) {
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    val innerHorizontalPadding = 5.dp
                    val itemCount = groupedItems.size.coerceAtLeast(1)
                    val totalWidthPx = with(density) { maxWidth.toPx() }
                    val totalHeightPx = with(density) { maxHeight.toPx() }
                    val padPx = with(density) { innerHorizontalPadding.toPx() }
                    val contentWidthPx = (totalWidthPx - padPx * 2f).coerceAtLeast(1f)
                    val itemWidthPx = contentWidthPx / itemCount
                    val restHeightPx = (totalHeightPx - padPx * 2f).coerceAtLeast(1f)
                    val growHeightPx = with(density) { PILL_GROW_HEIGHT.toPx() }
                    val growWidthPx = growHeightPx * 1.4f

                    pillMotion.stepDp = with(density) { itemWidthPx.toDp().value }

                    var dragPosition by remember { mutableFloatStateOf(selectedIndex.coerceAtLeast(0).toFloat()) }

                    // Latar belakang bar utama
                    FloatingBarGlassBackground(
                        hazeState = hazeState,
                        shape = shape,
                        pureBlack = pureBlack,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(shape),
                    )

                    // Gelembung kaca bawah saat diam (flat pill)
                    if (selectedIndex >= 0 && pillMotion.isFlat) {
                        FlatSelectionPill(
                            color = indicatorColor,
                            modifier = Modifier.pillPlacement(
                                center = {
                                    val pos = pillMotion.position.coerceIn(0f, (itemCount - 1).toFloat())
                                    Offset(
                                        x = padPx + (pos + 0.5f) * itemWidthPx,
                                        y = totalHeightPx / 2f,
                                    )
                                },
                                size = { Size(itemWidthPx, restHeightPx) },
                            ),
                        )
                    }

                    // Baris ikon tab yang direkam oleh tabRowBackdrop agar ikut dibiaskan oleh lensa kaca di atasnya
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(shape)
                            .layerBackdrop(tabRowBackdrop)
                            .pointerInput(groupedItems) {
                                detectHorizontalDragGestures(
                                    onDragStart = { offset ->
                                        val startIdx = ((offset.x - padPx) / itemWidthPx)
                                            .coerceIn(0f, (itemCount - 1).toFloat())
                                        dragPosition = startIdx
                                        pillMotion.startDrag()
                                        pillMotion.dragTo(startIdx)
                                    },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragPosition = (dragPosition + dragAmount / itemWidthPx)
                                            .coerceIn(0f, (itemCount - 1).toFloat())
                                        pillMotion.dragTo(dragPosition)
                                    },
                                    onDragEnd = {
                                        val targetIdx = dragPosition.roundToInt().coerceIn(0, itemCount - 1)
                                        pillMotion.release(targetIdx)
                                        val targetScreen = groupedItems[targetIdx]
                                        onItemClick(targetScreen, isSelected(targetScreen))
                                    },
                                    onDragCancel = {
                                        val targetIdx = selectedIndex.coerceAtLeast(0).coerceIn(0, itemCount - 1)
                                        pillMotion.release(targetIdx)
                                    },
                                )
                            }
                            .padding(innerHorizontalPadding),
                    ) {
                        groupedItems.forEach { screen ->
                            key(screen.route) {
                                AppleMusicNavigationItem(
                                    screen = screen,
                                    selected = isSelected(screen),
                                    modifier = Modifier.weight(1f).fillMaxHeight(),
                                    onItemClick = onItemClick,
                                    onSearchItemDoubleClick = onSearchItemDoubleClick,
                                )
                            }
                        }
                    }

                    // Gelembung lensa kaca melayang (GlassSelectionPill) di atas tab saat berpindah/digeser!
                    if (selectedIndex >= 0 && !pillMotion.isFlat) {
                        GlassSelectionPill(
                            motion = pillMotion,
                            fillColor = indicatorColor,
                            barGlass = null,
                            tabRow = tabRowBackdrop,
                            modifier = Modifier.pillPlacement(
                                center = {
                                    val pos = pillMotion.position.coerceIn(0f, (itemCount - 1).toFloat())
                                    Offset(
                                        x = padPx + (pos + 0.5f) * itemWidthPx,
                                        y = totalHeightPx / 2f,
                                    )
                                },
                                size = {
                                    pillMotion.liveSize(
                                        rest = Size(itemWidthPx, restHeightPx),
                                        lifted = Size(itemWidthPx + growWidthPx, restHeightPx + growHeightPx),
                                    )
                                },
                            ),
                        )
                    }
                }
            }
            if (hasSearch) {
                Box(modifier = Modifier.size(NavigationBarHeight).clip(shape)) {
                    FloatingBarGlassBackground(
                        hazeState = hazeState,
                        shape = shape,
                        pureBlack = pureBlack,
                        modifier = Modifier.fillMaxSize(),
                    )
                    AppleMusicNavigationItem(
                        screen = Screens.Search,
                        selected = isSelected(Screens.Search),
                        modifier = Modifier.fillMaxSize(),
                        onItemClick = onItemClick,
                        onSearchItemDoubleClick = onSearchItemDoubleClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppleMusicNavigationItem(
    screen: Screens,
    selected: Boolean,
    modifier: Modifier,
    onItemClick: (Screens, Boolean) -> Unit,
    onSearchItemDoubleClick: (() -> Unit)?,
) {
    val animationsDisabled = LocalAnimationsDisabled.current
    val motionScheme = MaterialTheme.motionScheme
    val tint = animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        animationSpec = if (animationsDisabled) snap() else motionScheme.fastEffectsSpec(),
        label = "appleMusicItemTint",
    )
    val scale = animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = if (animationsDisabled) snap() else motionScheme.fastSpatialSpec(),
        label = "appleMusicItemScale",
    )
    val shape = remember { RoundedCornerShape(percent = 50) }
    val onClick = rememberNavigationItemClick(screen, selected, onItemClick, onSearchItemDoubleClick)
    val title = stringResource(screen.titleId)
    Box(
        modifier = modifier
            .clip(shape)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = title },
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(
            targetState = selected,
            animationSpec = if (animationsDisabled) snap() else motionScheme.fastEffectsSpec(),
            label = "appleMusicItemIcon",
        ) { active ->
            Icon(
                painter = painterResource(if (active) screen.iconIdActive else screen.iconIdInactive),
                contentDescription = null,
                tint = tint.value,
                modifier = Modifier.size(32.dp).graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                },
            )
        }
    }
}
