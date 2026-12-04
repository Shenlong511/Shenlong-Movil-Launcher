@file:OptIn(ExperimentalFoundationApi::class)

package com.shenlong.movil.launcher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.shenlong.movil.launcher.data.AppEntry
import com.shenlong.movil.launcher.data.AppRepository
import com.shenlong.movil.launcher.data.LauncherSettings

/** Ícono de una app con forma, brillo neón y etiqueta. */
@Composable
fun AppIconView(
    app: AppEntry,
    repo: AppRepository,
    settings: LauncherSettings,
    palette: NeonPalette,
    iconSize: Dp,
    modifier: Modifier = Modifier,
    showLabel: Boolean = settings.showLabels,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val version = repo.iconVersion
    val icon by produceState<Pair<ImageBitmap, Boolean>?>(repo.cachedIcon(app), app.key, version) {
        value = repo.cachedIcon(app) ?: withContext(Dispatchers.Default) { repo.loadIcon(app) }
    }
    val shape = iconShapeOf(settings.iconShape)
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            )
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val glow = settings.glow
        val fromPack = icon?.second == true
        Box(
            modifier = Modifier
                .size(iconSize)
                .drawBehind {
                    if (glow > 0.05f && !fromPack) {
                        val r = size.minDimension * 0.28f
                        neonGlowRect(palette.accent, glow * 0.8f, r, 2.5f)
                    }
                }
                .then(
                    if (fromPack) Modifier
                    else Modifier
                        .clip(shape)
                        .border(1.5.dp, palette.accent.copy(alpha = 0.55f + 0.35f * glow), shape)
                ),
            contentAlignment = Alignment.Center
        ) {
            icon?.first?.let {
                Image(
                    bitmap = it,
                    contentDescription = app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(iconSize).then(if (fromPack) Modifier else Modifier.clip(shape))
                )
            }
        }
        if (showLabel) {
            Text(
                text = app.label,
                color = palette.theme.text,
                style = TextStyle(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    shadow = Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 1f), 4f)
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 5.dp).widthIn(max = iconSize + 18.dp)
            )
        }
    }
}

/** Tarjeta translúcida con borde neón degradado. */
@Composable
fun NeonCard(
    palette: NeonPalette,
    modifier: Modifier = Modifier,
    corner: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    val shape = palette.panelShape(corner)
    Box(
        modifier = modifier
            .clip(shape)
            .background(palette.theme.surface.copy(alpha = palette.surfaceAlpha(if (palette.theme.dark) 0.78f else 0.92f)))
            .neonBorder(palette, shape)
            .padding(contentPadding)
    ) {
        content()
    }
}

@Composable
fun SectionTitle(text: String, palette: NeonPalette, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = palette.accent,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.2.sp,
        modifier = modifier.fillMaxWidth().padding(top = 18.dp, bottom = 6.dp, start = 4.dp)
    )
}

/** Tarjeta para diálogos: nunca es más alta que la pantalla y se desplaza (importante en horizontal). */
@Composable
fun DialogCard(palette: NeonPalette, content: @Composable ColumnScope.() -> Unit) {
    val maxH = (LocalConfiguration.current.screenHeightDp - 56).coerceAtLeast(200).dp
    NeonCard(palette, modifier = Modifier.heightIn(max = maxH)) {
        Column(Modifier.verticalScroll(rememberScrollState())) { content() }
    }
}
