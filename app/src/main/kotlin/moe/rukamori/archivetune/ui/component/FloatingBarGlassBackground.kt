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
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

val isGlassBackgroundSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

private val BitChordDarkTint = Color(0xFF121216)
private val BitChordLightTint = Color(0xFFF6F6FA)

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
    val isDarkSurface = pureBlack || colorScheme.surface.luminance() < colorScheme.onSurface.luminance()
    val themeTint = if (isDarkSurface) BitChordDarkTint else BitChordLightTint

    // Pantulan cahaya pinggir atas & bawah (specular highlight) ala iOS 26 / BitChord
    val directionalHighlight = remember(isDarkSurface) {
        Brush.verticalGradient(
            colors = if (isDarkSurface) {
                listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.06f),
                    Color.White.copy(alpha = 0.18f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.90f),
                    Color.White.copy(alpha = 0.24f),
                    Color.Black.copy(alpha = 0.10f),
                )
            },
        )
    }

    // Kilau permukaan halus agar tidak datar
    val glassSheen = remember(isDarkSurface) {
        Brush.verticalGradient(
            colors = if (isDarkSurface) {
                listOf(
                    Color.White.copy(alpha = 0.08f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.14f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.42f),
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.04f),
                )
            },
        )
    }

    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }
    val frostBlurStyle = remember(themeTint, isDarkSurface) {
        HazeBlurStyle {
            backgroundColor(themeTint)
            blurRadius(28.dp)
            noiseFactor(0f)
            colorEffects(
                listOf(
                    HazeColorEffect.tint(themeTint.copy(alpha = if (isDarkSurface) 0.56f else 0.48f)),
                ),
            )
            fallbackColorEffect(HazeColorEffect.tint(themeTint))
        }
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.36f),
                spotColor = Color.Black.copy(alpha = 0.46f),
            )
            .clip(shape)
            .hazeBlur(
                input = hazeInput,
                style = frostBlurStyle,
                expandLayerBounds = true,
            )
            .background(brush = glassSheen)
            .border(width = 0.85.dp, brush = directionalHighlight, shape = shape),
    )
}
