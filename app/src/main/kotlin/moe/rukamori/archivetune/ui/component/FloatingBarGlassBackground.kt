/*
 * ArchiveTune (2026)
 * © Rukamori — github.com
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.component

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.colorControls
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.Shadow
import dev.chrisbanes.haze.HazeState

val LocalExTunesBackdrop = staticCompositionLocalOf<Backdrop?> { null }

val isGlassBackgroundSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

private const val BITCHORD_VIBRANCY = 1.2f
private const val BITCHORD_BLUR_RADIUS_DP = 20f
private const val BITCHORD_LENS_HEIGHT = 0.85f
private const val BITCHORD_LENS_AMOUNT = 0.85f
private const val BITCHORD_LENS_MAX_DP = 56f
private const val BITCHORD_SURFACE_OPACITY = 0.48f
private const val BITCHORD_RESOLUTION_SCALE = 0.33f
private val GlassEdgeWidth = 0.5.dp
private val GlassEdgeColor = Color.White.copy(alpha = 0.10f)

@Composable
fun FloatingBarGlassBackground(
    hazeState: HazeState,
    shape: RoundedCornerShape,
    pureBlack: Boolean,
    modifier: Modifier = Modifier,
    exportedBackdrop: LayerBackdrop? = null,
) {
    val backdrop = LocalExTunesBackdrop.current
    if (!isGlassBackgroundSupported || backdrop == null) {
        FloatingBarBlurBackground(
            hazeState = hazeState,
            isAcrylic = false,
            pureBlack = pureBlack,
            modifier = modifier,
        )
        return
    }

    val colorScheme = MaterialTheme.colorScheme
    val isDarkSurface = pureBlack || colorScheme.surface.luminance() < colorScheme.onSurface.luminance()
    val themeTint = if (isDarkSurface) Color(0xFF121212) else Color(0xFFFAFAFA)
    val surfaceTintColor = themeTint.copy(alpha = BITCHORD_SURFACE_OPACITY)

    val density = LocalDensity.current
    val blurPx = with(density) { BITCHORD_BLUR_RADIUS_DP.dp.toPx() } * BITCHORD_RESOLUTION_SCALE
    val lensHeightPx = with(density) { (BITCHORD_LENS_HEIGHT * BITCHORD_LENS_MAX_DP).dp.toPx() } * BITCHORD_RESOLUTION_SCALE
    val lensAmountPx = with(density) { (BITCHORD_LENS_AMOUNT * BITCHORD_LENS_MAX_DP).dp.toPx() } * BITCHORD_RESOLUTION_SCALE

    Box(
        modifier = modifier
            .drawBackdrop(
                backdrop = backdrop,
                shape = { shape },
                effects = {
                    colorControls(saturation = 1f + 0.5f * BITCHORD_VIBRANCY)
                    blur(blurPx)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        lens(
                            refractionHeight = lensHeightPx,
                            refractionAmount = lensAmountPx,
                            depthEffect = true,
                            chromaticAberration = true,
                        )
                    }
                },
                highlight = { Highlight.Default },
                shadow = { Shadow.Default },
                onDrawSurface = {
                    drawRect(color = surfaceTintColor, size = size)
                },
                exportedBackdrop = exportedBackdrop,
                backdropScale = BITCHORD_RESOLUTION_SCALE,
            )
            .clip(shape)
            .border(GlassEdgeWidth, GlassEdgeColor, shape),
    )
}
