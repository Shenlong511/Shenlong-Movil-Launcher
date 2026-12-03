package com.shenlong.movil.launcher.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.shenlong.movil.launcher.data.LauncherSettings

/** Un tema completo: fondos, superficies y colores neón por defecto. */
data class LauncherTheme(
    val id: String,
    val name: String,
    val background: Color,
    val surface: Color,
    val text: Color,
    val textDim: Color,
    val neon: List<Color>,       // colores del degradado del tema
    val dark: Boolean = true
)

val Themes = listOf(
    LauncherTheme(
        "shenlong", "Shenlong", Color(0xFF05010F), Color(0xFF12082B), Color(0xFFEFFBFF), Color(0xFF9FB4E8),
        listOf(Color(0xFF00E5FF), Color(0xFFB026FF), Color(0xFF39FF14))
    ),
    LauncherTheme(
        "cyberpunk", "Cyberpunk", Color(0xFF0A0314), Color(0xFF1A0830), Color(0xFFFFF4FF), Color(0xFFD59BE8),
        listOf(Color(0xFFFF2A9D), Color(0xFFFFE600), Color(0xFF00F0FF))
    ),
    LauncherTheme(
        "aurora", "Aurora", Color(0xFF020B14), Color(0xFF0A1F2E), Color(0xFFEAFFF8), Color(0xFF8FC9BB),
        listOf(Color(0xFF3DFFB0), Color(0xFF27C8FF), Color(0xFFA06BFF))
    ),
    LauncherTheme(
        "fuego", "Fuego", Color(0xFF0E0302), Color(0xFF260A06), Color(0xFFFFF3E8), Color(0xFFE8B48F),
        listOf(Color(0xFFFF3D00), Color(0xFFFF9100), Color(0xFFFFEA00))
    ),
    LauncherTheme(
        "amoled", "Oscuro AMOLED", Color(0xFF000000), Color(0xFF0B0B0F), Color(0xFFFFFFFF), Color(0xFF9A9AA8),
        listOf(Color(0xFF00E5FF), Color(0xFFFF00E5), Color(0xFFB6FF00))
    ),
    LauncherTheme(
        "claro", "Claro", Color(0xFFF2F0FF), Color(0xFFFFFFFF), Color(0xFF14102B), Color(0xFF5C557F),
        listOf(Color(0xFF6C2BFF), Color(0xFF00A3FF), Color(0xFFFF2D9B)), dark = false
    )
)

fun themeById(id: String): LauncherTheme = Themes.firstOrNull { it.id == id } ?: Themes[0]

/** Colores neón fijos que se pueden elegir como acento. */
data class AccentOption(val id: String, val name: String, val color: Color?)

val AccentOptions = listOf(
    AccentOption("multi", "Multicolor", null),
    AccentOption("theme", "Según tema", null),
    AccentOption("cyan", "Cian", Color(0xFF00E5FF)),
    AccentOption("magenta", "Magenta", Color(0xFFFF2BD6)),
    AccentOption("green", "Verde", Color(0xFF39FF14)),
    AccentOption("purple", "Morado", Color(0xFFB026FF)),
    AccentOption("orange", "Naranja", Color(0xFFFF8A00)),
    AccentOption("yellow", "Amarillo", Color(0xFFFFEA00)),
    AccentOption("red", "Rojo", Color(0xFFFF2A44)),
    AccentOption("blue", "Azul", Color(0xFF2D6BFF))
)

private val RainbowColors = listOf(
    Color(0xFFFF2A6D), Color(0xFFFF8A00), Color(0xFFFFEA00), Color(0xFF39FF14),
    Color(0xFF00E5FF), Color(0xFF2D6BFF), Color(0xFFB026FF), Color(0xFFFF2A6D)
)

/** Estado de color listo para usar en toda la interfaz. */
class NeonPalette(
    val theme: LauncherTheme,
    val accent: Color,                 // color principal (en multicolor cambia con el tiempo)
    val brush: Brush,                  // degradado para bordes y brillos
    val glow: Float                    // 0..1
)

private fun colorAt(colors: List<Color>, t: Float): Color {
    val tt = ((t % 1f) + 1f) % 1f
    val scaled = tt * (colors.size - 1)
    val i = scaled.toInt().coerceIn(0, colors.size - 2)
    return lerp(colors[i], colors[i + 1], scaled - i)
}

@Composable
fun rememberPalette(settings: LauncherSettings): NeonPalette {
    val theme = themeById(settings.themeId)
    val accentId = settings.accentId

    // Una sola animación infinita; si no es multicolor simplemente no se usa.
    val transition = rememberInfiniteTransition(label = "neon")
    val speed = settings.multiSpeed.coerceIn(0.2f, 3f)
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween((9000 / speed).toInt().coerceAtLeast(1500), easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    return when (accentId) {
        "multi" -> {
            val base = colorAt(RainbowColors, phase)
            val c2 = colorAt(RainbowColors, phase + 0.33f)
            val c3 = colorAt(RainbowColors, phase + 0.66f)
            NeonPalette(theme, base, Brush.linearGradient(listOf(base, c2, c3, base)), settings.glow)
        }
        "theme" -> {
            val cols = theme.neon
            val a = cols.first()
            NeonPalette(theme, a, Brush.linearGradient(cols + cols.first()), settings.glow)
        }
        else -> {
            val c = AccentOptions.firstOrNull { it.id == accentId }?.color ?: theme.neon.first()
            val c2 = lerp(c, Color.White, 0.35f)
            NeonPalette(theme, c, Brush.linearGradient(listOf(c, c2, c)), settings.glow)
        }
    }
}

fun iconShapeOf(id: String): Shape = when (id) {
    "circle" -> CircleShape
    "square" -> RoundedCornerShape(4.dp)
    "rounded" -> RoundedCornerShape(14.dp)
    else -> RoundedCornerShape(22.dp)    // squircle
}

/** Dibuja un resplandor suave alrededor de un rectángulo redondeado. */
fun DrawScope.neonGlowRect(color: Color, glow: Float, radius: Float, stroke: Float = 3f) {
    if (glow <= 0.01f) return
    drawIntoCanvas { canvas ->
        val fp = android.graphics.Paint()
        fp.isAntiAlias = true
        fp.style = android.graphics.Paint.Style.STROKE
        fp.strokeWidth = stroke
        fp.color = color.toArgb()
        fp.maskFilter = android.graphics.BlurMaskFilter(
            (10f + 14f * glow) * density.coerceAtLeast(1f) / 2.5f,
            android.graphics.BlurMaskFilter.Blur.NORMAL
        )
        fp.alpha = (255 * glow.coerceIn(0f, 1f)).toInt()
        canvas.nativeCanvas.drawRoundRect(
            stroke, stroke, size.width - stroke, size.height - stroke, radius, radius, fp
        )
    }
}

@Suppress("unused")
private val keepImports = listOf(SolidColor(Color.Black), Offset.Zero, Size.Zero, CornerRadius.Zero)
