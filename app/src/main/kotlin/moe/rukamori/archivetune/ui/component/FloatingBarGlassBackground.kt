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
import androidx.compose.foundation.layout.fillMaxSize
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

private val BitChordDarkTint = Color(0xFF121212)
private val BitChordLightTint = Color(0xFFFAFAFA)

@OptIn(ExperimentalHazeApi::class)
@Composable
fun FloatingBarGlassBackground(
    hazeState: HazeState,
    shape: RoundedCornerShape,
    pureBlack: Boolean,
    modifier: Modifier = Modifier,
) {
    val pillShape = remember { RoundedCornerShape(percent = 50) }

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

    val directionalHighlight = remember(isDarkSurface) {
        Brush.verticalGradient(
            colors = if (isDarkSurface) {
                listOf(
                    Color.White.copy(alpha = 0.35f),
                    Color.White.copy(alpha = 0.05f),
                    Color.White.copy(alpha = 0.20f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.90f),
                    Color.White.copy(alpha = 0.22f),
                    Color.Black.copy(alpha = 0.10f),
                )
            },
        )
    }

    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }
    val frostBlurStyle = remember(themeTint, isDarkSurface) {
        HazeBlurStyle {
            backgroundColor(themeTint)
            blurRadius(18.dp)
            noiseFactor(0f)
            colorEffects(
                listOf(
                    HazeColorEffect.tint(themeTint.copy(alpha = if (isDarkSurface) 0.44f else 0.36f)),
                ),
            )
            fallbackColorEffect(HazeColorEffect.tint(themeTint))
        }
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = 16.dp,
                shape = pillShape,
                ambientColor = Color.Black.copy(alpha = 0.40f),
                spotColor = Color.Black.copy(alpha = 0.50f),
            )
            .clip(pillShape),
    ) {
        // Layer 1: Buramkan teks di belakang menjadi pendaran warna lembut
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeBlur(
                    input = hazeInput,
                    style = frostBlurStyle,
                    expandLayerBounds = true,
                ),
        )

        // Layer 2: Lensa pembiasan 3D + kilau tepi di atas layer blur
        if (isShaderGlassSupported) {
            val glassLensStyle = remember(pillShape, themeTint, isDarkSurface) {
                GlassStyle.clear.then {
                    shape(pillShape)
                    backgroundColor(Color.Transparent)
                    tint(themeTint.copy(alpha = if (isDarkSurface) 0.14f else 0.10f))
                    whitePoint(if (isDarkSurface) -0.04f else 0.06f)
                    contrast(0.04f)
                    chromaMultiplier(1.50f)
                    specularIntensity(0.80f)
                    edgeShadow(Color.Black.copy(alpha = 0.20f))
                    ambientResponse(0.24f)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeGlass(
                        input = hazeInput,
                        style = glassLensStyle,
                        performanceMode = HazePerformanceMode.Default,
                        expandLayerBounds = true,
                    ),
            )
        }

        // Layer 3: Garis pinggir kaca mengilap (specular rim)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(width = 0.7.dp, brush = directionalHighlight, shape = pillShape),
        )
    }
}
