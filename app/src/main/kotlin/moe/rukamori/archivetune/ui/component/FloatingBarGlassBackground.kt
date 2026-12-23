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

// Konstanta asli diadaptasi dari BitChord LiquidGlass.kt
private const val BITCHORD_SURFACE_OPACITY = 0.40f
private const val BITCHORD_CHROMA_MULTIPLIER = 1.50f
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
    // Kapsul bulat penuh (pill shape) seperti floating bar & mini player BitChord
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

    // Highlight directional ala Highlight.Default di BitChord (pantulan cahaya atas-bawah)
    val directionalHighlight = remember(isDarkSurface) {
        Brush.verticalGradient(
            colors = if (isDarkSurface) {
                listOf(
                    Color.White.copy(alpha = 0.36f),
                    Color.White.copy(alpha = 0.06f),
                    Color.White.copy(alpha = 0.20f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.90f),
                    Color.White.copy(alpha = 0.25f),
                    Color.Black.copy(alpha = 0.10f),
                )
            },
        )
    }

    if (!isShaderGlassSupported) {
        // Fallback Android 12 (setara FROST_BLUR_RADIUS_DP = 16f di BitChord)
        val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }
        val frostStyle = remember(themeTint) {
            HazeBlurStyle {
                backgroundColor(themeTint)
                blurRadius(16.dp)
                noiseFactor(0f)
                colorEffects(
                    listOf(
                        HazeColorEffect.tint(themeTint.copy(alpha = BITCHORD_SURFACE_OPACITY)),
                    ),
                )
                fallbackColorEffect(HazeColorEffect.tint(themeTint))
            }
        }
        Box(
            modifier = modifier
                .clip(pillShape)
                .hazeBlur(
                    input = hazeInput,
                    style = frostStyle,
                    expandLayerBounds = true,
                )
                .border(width = 0.6.dp, brush = directionalHighlight, shape = pillShape),
        )
        return
    }

    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }
    val glassStyle = remember(pillShape, themeTint, isDarkSurface) {
        GlassStyle.regular.then {
            shape(pillShape)
            backgroundColor(themeTint)
            // Persis SURFACE_OPACITY = 0.4f dengan Color(0xFF121212) milik BitChord
            tint(themeTint.copy(alpha = BITCHORD_SURFACE_OPACITY))
            whitePoint(if (isDarkSurface) -0.06f else 0.08f)
            contrast(0.05f)
            // Persis saturation = 1.5f (1f + 0.5f * VIBRANCY) milik BitChord
            chromaMultiplier(BITCHORD_CHROMA_MULTIPLIER)
            // Efek lensa melengkung & kilau tepi (refraction + depthEffect)
            specularIntensity(0.78f)
            edgeShadow(Color.Black.copy(alpha = 0.22f))
            ambientResponse(0.25f)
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
            .clip(pillShape)
            .hazeGlass(
                input = hazeInput,
                style = glassStyle,
                performanceMode = HazePerformanceMode.Default,
                expandLayerBounds = true,
            )
            .border(width = 0.65.dp, brush = directionalHighlight, shape = pillShape),
    )
}
