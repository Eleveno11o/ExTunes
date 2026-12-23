/*
 * ArchiveTune (2026)
 * © Rukamori — github.com
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rukamori.archivetune.ui.component

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass

val isGlassBackgroundSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

private val isShaderGlassSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

@OptIn(ExperimentalHazeApi::class)
@Composable
fun FloatingBarGlassBackground(
    hazeState: HazeState,
    shape: RoundedCornerShape,
    pureBlack: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!isGlassBackgroundSupported) {
        FloatingBarBlurBackground(
            hazeState = hazeState,
            isAcrylic = false,
            pureBlack = pureBlack,
            modifier = modifier,
        )
        return
    }
    val colorScheme = MaterialTheme.colorScheme
    val surfaceColor = if (pureBlack) Color(0xFF0A0A0E) else colorScheme.surfaceContainerHigh
    val isDarkSurface = pureBlack || colorScheme.surface.luminance() < colorScheme.onSurface.luminance()

    val rimBrush = remember(isDarkSurface, colorScheme.primary) {
        Brush.verticalGradient(
            colors = if (isDarkSurface) {
                listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.08f),
                    colorScheme.primary.copy(alpha = 0.22f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.78f),
                    Color.White.copy(alpha = 0.24f),
                    colorScheme.primary.copy(alpha = 0.18f),
                )
            },
        )
    }

    val sheenBrush = remember(isDarkSurface) {
        Brush.verticalGradient(
            colors = if (isDarkSurface) {
                listOf(
                    Color.White.copy(alpha = 0.08f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.14f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.32f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.05f),
                )
            },
        )
    }

    if (!isShaderGlassSupported) {
        FrostedGlassBackground(
            hazeState = hazeState,
            shape = shape,
            surfaceColor = surfaceColor,
            isDarkSurface = isDarkSurface,
            rimBrush = rimBrush,
            sheenBrush = sheenBrush,
            modifier = modifier,
        )
        return
    }

    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }
    val baseBlurStyle = remember(surfaceColor, isDarkSurface) {
        HazeBlurStyle {
            backgroundColor(surfaceColor)
            blurRadius(30.dp)
            noiseFactor(0.03f)
            colorEffects(
                listOf(
                    HazeColorEffect.tint(surfaceColor.copy(alpha = if (isDarkSurface) 0.42f else 0.36f)),
                ),
            )
            fallbackColorEffect(HazeColorEffect.tint(surfaceColor))
        }
    }
    val glassStyle = remember(shape, surfaceColor, isDarkSurface) {
        GlassStyle.regular.then {
            shape(shape)
            backgroundColor(surfaceColor)
            tint(surfaceColor.copy(alpha = if (isDarkSurface) 0.34f else 0.28f))
            whitePoint(if (isDarkSurface) -0.02f else 0.14f)
            contrast(0.10f)
            chromaMultiplier(1.45f)
            specularIntensity(0.75f)
            edgeShadow(Color.Black.copy(alpha = if (isDarkSurface) 0.28f else 0.14f))
            ambientResponse(0.26f)
        }
    }
    Box(
        modifier = modifier
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.28f),
                spotColor = Color.Black.copy(alpha = 0.38f),
            )
            .clip(shape)
            .hazeBlur(
                input = hazeInput,
                style = baseBlurStyle,
                expandLayerBounds = true,
            )
            .hazeGlass(
                input = hazeInput,
                style = glassStyle,
                performanceMode = HazePerformanceMode.Default,
                expandLayerBounds = true,
            )
            .background(brush = sheenBrush)
            .border(width = 1.dp, brush = rimBrush, shape = shape),
    )
}

@Composable
private fun FrostedGlassBackground(
    hazeState: HazeState,
    shape: RoundedCornerShape,
    surfaceColor: Color,
    isDarkSurface: Boolean,
    rimBrush: Brush,
    sheenBrush: Brush,
    modifier: Modifier,
) {
    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }
    val blurStyle = remember(surfaceColor, isDarkSurface) {
        HazeBlurStyle {
            backgroundColor(surfaceColor)
            blurRadius(32.dp)
            noiseFactor(0.035f)
            colorEffects(
                listOf(
                    HazeColorEffect.tint(surfaceColor.copy(alpha = if (isDarkSurface) 0.62f else 0.54f)),
                ),
            )
            fallbackColorEffect(HazeColorEffect.tint(surfaceColor))
        }
    }
    Box(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.24f),
                spotColor = Color.Black.copy(alpha = 0.32f),
            )
            .clip(shape)
            .hazeBlur(
                input = hazeInput,
                style = blurStyle,
                expandLayerBounds = true,
            )
            .background(brush = sheenBrush)
            .border(width = 1.dp, brush = rimBrush, shape = shape),
    )
}
