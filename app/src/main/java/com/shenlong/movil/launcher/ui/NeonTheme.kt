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
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.draw.drawWithContent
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
    ),
    LauncherTheme(
        "oceano", "Océano", Color(0xFF00101F), Color(0xFF052338), Color(0xFFE6FBFF), Color(0xFF7FB6C9),
        listOf(Color(0xFF00B4FF), Color(0xFF00FFD5), Color(0xFF7A5CFF))
    ),
    LauncherTheme(
        "sakura", "Sakura", Color(0xFF14060F), Color(0xFF2A0C1F), Color(0xFFFFEFF7), Color(0xFFE3A1C4),
        listOf(Color(0xFFFF7EB6), Color(0xFFFF4DA6), Color(0xFFC77DFF))
    ),
    LauncherTheme(
        "matrix", "Matrix", Color(0xFF000A02), Color(0xFF04180A), Color(0xFFD6FFE0), Color(0xFF6FBF84),
        listOf(Color(0xFF00FF41), Color(0xFF39FF14), Color(0xFF00C853))
    ),
    LauncherTheme(
        "atardecer", "Atardecer", Color(0xFF12050A), Color(0xFF2B0D14), Color(0xFFFFF1E6), Color(0xFFE7A98F),
        listOf(Color(0xFFFF5E3A), Color(0xFFFF2E93), Color(0xFFFFC400))
    ),
    LauncherTheme(
        "hielo", "Hielo", Color(0xFF040B14), Color(0xFF0C1B2E), Color(0xFFF0FAFF), Color(0xFF8FB3CC),
        listOf(Color(0xFF7DF9FF), Color(0xFFA5C8FF), Color(0xFFFFFFFF))
    ),
    LauncherTheme(
        "galaxia", "Galaxia", Color(0xFF07031A), Color(0xFF170A3A), Color(0xFFF3EEFF), Color(0xFFA99BE0),
        listOf(Color(0xFF7C4DFF), Color(0xFFE040FB), Color(0xFF18FFFF))
    ),
    LauncherTheme(
        "dragon", "Dragón Dorado", Color(0xFF0B0700), Color(0xFF1F1500), Color(0xFFFFF8E1), Color(0xFFD9B96B),
        listOf(Color(0xFFFFD700), Color(0xFFFF8F00), Color(0xFFFF3D00))
    ),
    LauncherTheme(
        "vaporwave", "Vaporwave", Color(0xFF0D0221), Color(0xFF261447), Color(0xFFFFF0FB), Color(0xFFC9A6E8),
        listOf(Color(0xFFFF71CE), Color(0xFF01CDFE), Color(0xFF05FFA1))
    ),
    LauncherTheme(
        "esmeralda", "Esmeralda", Color(0xFF00120D), Color(0xFF04271D), Color(0xFFE8FFF6), Color(0xFF7FC9AE),
        listOf(Color(0xFF00E676), Color(0xFF1DE9B6), Color(0xFF00B0FF))
    ),
    LauncherTheme(
        "lava", "Lava", Color(0xFF0F0000), Color(0xFF2A0505), Color(0xFFFFECEC), Color(0xFFE59A9A),
        listOf(Color(0xFFFF1744), Color(0xFFFF6D00), Color(0xFFFFD600))
    ),
    LauncherTheme(
        "medianoche", "Medianoche", Color(0xFF02040F), Color(0xFF0A1030), Color(0xFFEAF0FF), Color(0xFF8D9BD0),
        listOf(Color(0xFF448AFF), Color(0xFF536DFE), Color(0xFFB388FF))
    ),
    LauncherTheme(
        "candy", "Candy (claro)", Color(0xFFFFF0F8), Color(0xFFFFFFFF), Color(0xFF2A0F24), Color(0xFF86607A),
        listOf(Color(0xFFFF4D9D), Color(0xFF7C4DFF), Color(0xFF00C2FF)), dark = false
    ),
    LauncherTheme(
        "menta", "Menta (claro)", Color(0xFFECFFF6), Color(0xFFFFFFFF), Color(0xFF072A1C), Color(0xFF4F7A68),
        listOf(Color(0xFF00B96B), Color(0xFF00A3FF), Color(0xFF9B5CFF)), dark = false
    ),
    LauncherTheme(
        "navidad", "Navidad", Color(0xFF07140D), Color(0xFF0F2A1B), Color(0xFFFFF6F0), Color(0xFFB5D6BF),
        listOf(Color(0xFFFF2D2D), Color(0xFF2EE66B), Color(0xFFFFD54A))
    ),
    LauncherTheme(
        "reyes", "Reyes Magos", Color(0xFF0B0720), Color(0xFF1B1245), Color(0xFFFFF8E1), Color(0xFFC9B98A),
        listOf(Color(0xFFFFC400), Color(0xFF7C4DFF), Color(0xFF26C6DA))
    ),
    LauncherTheme(
        "sanvalentin", "14 de febrero", Color(0xFF14030C), Color(0xFF2E0A1C), Color(0xFFFFF0F5), Color(0xFFE8A0BC),
        listOf(Color(0xFFFF1F6D), Color(0xFFFF6FA5), Color(0xFFFFC2D9))
    ),
    LauncherTheme(
        "madres", "Día de las Madres", Color(0xFF160511), Color(0xFF331030), Color(0xFFFFF2FA), Color(0xFFE2A6D2),
        listOf(Color(0xFFFF5CB8), Color(0xFFFFB347), Color(0xFFB36BFF))
    ),
    LauncherTheme(
        "padre", "Día del Padre", Color(0xFF020A14), Color(0xFF0A1E36), Color(0xFFEAF4FF), Color(0xFF8EB0D6),
        listOf(Color(0xFF2979FF), Color(0xFF00B8D4), Color(0xFFC0C8D6))
    ),
    LauncherTheme(
        "independencia", "Independencia de México", Color(0xFF02100A), Color(0xFF082A1A), Color(0xFFFFFFFF), Color(0xFFB7D9C4),
        listOf(Color(0xFF00C853), Color(0xFFFFFFFF), Color(0xFFFF1744))
    ),
    LauncherTheme(
        "muertos", "Día de Muertos", Color(0xFF0F0618), Color(0xFF281040), Color(0xFFFFF3E0), Color(0xFFD1A978),
        listOf(Color(0xFFFF9100), Color(0xFFD500F9), Color(0xFFFFEA00))
    ),
    LauncherTheme(
        "halloween", "Halloween", Color(0xFF0A0500), Color(0xFF241100), Color(0xFFFFF1E0), Color(0xFFD9A15F),
        listOf(Color(0xFFFF6D00), Color(0xFF8E24AA), Color(0xFF76FF03))
    ),
    LauncherTheme(
        "anonuevo", "Año Nuevo", Color(0xFF05050A), Color(0xFF14141F), Color(0xFFFFFBEA), Color(0xFFC9C3A0),
        listOf(Color(0xFFFFD700), Color(0xFFE0E0E0), Color(0xFFFF4081))
    ),
    LauncherTheme(
        "primavera", "Primavera", Color(0xFFF4FFF0), Color(0xFFFFFFFF), Color(0xFF1B2E14), Color(0xFF6A8A5C),
        listOf(Color(0xFFFF6FB5), Color(0xFF7ED957), Color(0xFFFFC93C)), dark = false
    ),
    LauncherTheme(
        "dianino", "Día del Niño", Color(0xFFF2F8FF), Color(0xFFFFFFFF), Color(0xFF14223A), Color(0xFF6A7FA0),
        listOf(Color(0xFFFF5252), Color(0xFFFFD600), Color(0xFF29B6F6)), dark = false
    ),
    LauncherTheme(
        "revolucion", "Revolución Mexicana", Color(0xFF100A04), Color(0xFF2A1C0C), Color(0xFFFFF4E0), Color(0xFFCFAE7A),
        listOf(Color(0xFFD84315), Color(0xFFFFB300), Color(0xFF2E7D32))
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
    val glow: Float,                   // 0..1
    val style: String = "neon"         // neon, glass, flat
) {
    /** Transparencia de los paneles según el estilo. */
    fun surfaceAlpha(base: Float): Float = when (style) {
        "glass" -> base * 0.55f
        "flat" -> (base + 0.3f).coerceAtMost(0.95f)
        "outline" -> base * 0.2f
        "soft" -> (base * 0.9f).coerceAtMost(0.9f)
        "square", "cut" -> (base + 0.1f).coerceAtMost(0.95f)
        else -> base
    }

    /** Forma de los paneles según el estilo. */
    fun panelShape(corner: Dp): Shape = when (style) {
        "cut" -> CutCornerShape(corner * 0.7f)
        "square" -> RoundedCornerShape(4.dp)
        else -> RoundedCornerShape(corner)
    }
}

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
            NeonPalette(theme, base, Brush.linearGradient(listOf(base, c2, c3, base)), settings.glow, settings.uiStyle)
        }
        "theme" -> {
            val cols = theme.neon
            val a = cols.first()
            NeonPalette(theme, a, Brush.linearGradient(cols + cols.first()), settings.glow, settings.uiStyle)
        }
        else -> {
            val c = AccentOptions.firstOrNull { it.id == accentId }?.color ?: theme.neon.first()
            val c2 = lerp(c, Color.White, 0.35f)
            NeonPalette(theme, c, Brush.linearGradient(listOf(c, c2, c)), settings.glow, settings.uiStyle)
        }
    }
}

fun iconShapeOf(id: String): Shape = when (id) {
    "circle" -> CircleShape
    "square" -> RoundedCornerShape(4.dp)
    "rounded" -> RoundedCornerShape(14.dp)
    "leaf" -> RoundedCornerShape(topStart = 28.dp, topEnd = 6.dp, bottomEnd = 28.dp, bottomStart = 6.dp)
    "cut" -> CutCornerShape(14.dp)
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

/** Borde de paneles según el estilo elegido. */
fun Modifier.neonBorder(palette: NeonPalette, shape: Shape, width: Dp = 1.5.dp): Modifier = when (palette.style) {
    "flat" -> this
    "glass" -> this.border(
        1.dp,
        Brush.linearGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.3f))),
        shape
    )
    "outline" -> this.border(1.5.dp, SolidColor(palette.accent), shape)
    "thick" -> this.border(3.5.dp, palette.brush, shape)
    "double" -> this
        .border(1.5.dp, palette.brush, shape)
        .padding(4.dp)
        .border(1.dp, SolidColor(palette.accent.copy(alpha = 0.55f)), shape)
    "dashed" -> this.drawWithContent {
        drawContent()
        val outline = shape.createOutline(size, layoutDirection, this)
        val w = 2.dp.toPx()
        val st = Stroke(width = w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
        when (outline) {
            is Outline.Rectangle -> drawRect(palette.brush, topLeft = outline.rect.topLeft, size = outline.rect.size, style = st)
            is Outline.Rounded -> {
                val p = androidx.compose.ui.graphics.Path().apply { addRoundRect(outline.roundRect) }
                drawPath(p, palette.brush, style = st)
            }
            is Outline.Generic -> drawPath(outline.path, palette.brush, style = st)
        }
    }
    "soft" -> this.border(1.dp, SolidColor(palette.accent.copy(alpha = 0.3f)), shape)
    "cut", "square" -> this.border(width, palette.brush, shape)
    else -> this.border(width, palette.brush, shape)
}
