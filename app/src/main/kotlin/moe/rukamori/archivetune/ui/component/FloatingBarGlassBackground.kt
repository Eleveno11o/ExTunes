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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
    val glassBaseColor = if (isDarkSurface) Color(0xFF0E0E12) else Color(0xFFF6F6FA)

    // Cincin pantulan luar tipis seperti kaca melengkung iOS 26 / BitChord
    val outerRimBrush = remember(isDarkSurface) {
        Brush.verticalGradient(
            colors = if (isDarkSurface) {
                listOf(
                    Color.White.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.24f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.90f),
                    Color.White.copy(alpha = 0.30f),
                    Color.Black.copy(alpha = 0.12f),
                )
            },
        )
    }

    // Pantulan cahaya lembut di bagian atas & bawah dalam kapsul
    val innerGlowBrush = remember(isDarkSurface) {
        Brush.verticalGradient(
            colors = if (isDarkSurface) {
                listOf(
                    Color.White.copy(alpha = 0.14f),
                    Color.Transparent,
                    Color.Transparent,
                    Color.White.copy(alpha = 0.08f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.55f),
                    Color.Transparent,
                    Color.Transparent,
                    Color.Black.copy(alpha = 0.04f),
                )
            },
        )
    }

    // Lapisan smoked glass gelap di bagian tengah agar ikon & teks tajam (tidak tembus teks belakang)
    val smokedCenterBrush = remember(isDarkSurface) {
        Brush.radialGradient(
            colors = if (isDarkSurface) {
                listOf(
                    Color(0xFF0A0A0D).copy(alpha = 0.76f),
                    Color(0xFF101015).copy(alpha = 0.54f),
                )
            } else {
                listOf(
                    Color.White.copy(alpha = 0.72f),
                    Color(0xFFF0F0F5).copy(alpha = 0.48f),
                )
            },
        )
    }

    val hazeInput = remember(hazeState) { HazeInput.Sources(hazeState) }
    val blurStyle = remember(glassBaseColor, isDarkSurface) {
        HazeBlurStyle {
            backgroundColor(glassBaseColor)
            blurRadius(38.dp)
            noiseFactor(0.03f)
            colorEffects(
                listOf(
                    HazeColorEffect.tint(glassBaseColor.copy(alpha = if (isDarkSurface) 0.45f else 0.38f)),
                ),
            )
            fallbackColorEffect(HazeColorEffect.tint(glassBaseColor))
        }
    }

    Box(
        modifier = modifier
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.55f),
            )
            .clip(shape)
            .hazeBlur(
                input = hazeInput,
                style = blurStyle,
                expandLayerBounds = true,
            )
            .background(brush = smokedCenterBrush)
            .background(brush = innerGlowBrush)
            .border(width = 1.dp, brush = outerRimBrush, shape = shape),
    ) {
        // Lapisan kedalaman pinggiran dalam tipis (inner bevel) khas Liquid Glass BitChord
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(1.5.dp)
                .border(
                    width = 0.75.dp,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDarkSurface) 0.16f else 0.40f),
                            Color.Transparent,
                            Color.White.copy(alpha = if (isDarkSurface) 0.16f else 0.40f),
                        ),
                    ),
                    shape = shape,
                ),
        )
    }
}
