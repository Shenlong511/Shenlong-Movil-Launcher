@file:OptIn(ExperimentalFoundationApi::class)

package com.shenlong.movil.launcher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.shenlong.movil.launcher.R
import com.shenlong.movil.launcher.data.AppEntry
import com.shenlong.movil.launcher.data.AppRepository
import com.shenlong.movil.launcher.data.FolderData
import com.shenlong.movil.launcher.data.HomeItem
import com.shenlong.movil.launcher.data.HomeStore
import com.shenlong.movil.launcher.data.LauncherSettings
import com.shenlong.movil.launcher.data.autoPlace
import com.shenlong.movil.launcher.data.itemKey
import com.shenlong.movil.launcher.util.Utils
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.floor

/** Tamaño base del ícono según el ancho real de la pantalla (celular o tablet). */
@Composable
fun baseIconSize(settings: LauncherSettings): Dp {
    val sw = LocalConfiguration.current.smallestScreenWidthDp
    val base = when {
        sw >= 840 -> 76.dp
        sw >= 600 -> 68.dp
        else -> 56.dp
    }
    return base * settings.iconScale.coerceIn(0.7f, 1.4f)
}

@Composable
fun HomeScreen(
    settings: LauncherSettings,
    repo: AppRepository,
    store: HomeStore,
    palette: NeonPalette,
    appMap: Map<String, AppEntry>,
    onOpenDrawer: (focusSearch: Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onAppMenu: (AppEntry) -> Unit,
    onOpenFolder: (String) -> Unit
) {
    val ctx = LocalContext.current
    val hidden = settings.hiddenApps
    // Pantalla baja (celular en horizontal): diseño compacto para que todo quepa
    val compact = LocalConfiguration.current.screenHeightDp < 520
    val iconSize = baseIconSize(settings) * (if (compact) 0.85f else 1f)

    val openDrawer = rememberUpdatedState(onOpenDrawer)
    val openSettings = rememberUpdatedState(onOpenSettings)
    val lockEnabled = rememberUpdatedState(settings.gestureDoubleTapLock)
    val downEnabled = rememberUpdatedState(settings.gestureSwipeDown)

    // Estado del arrastre (arriba para que el ícono se dibuje por encima del dock)
    var dragKey by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var dragCenterY by remember { mutableStateOf(-1f) }
    var dockBounds by remember { mutableStateOf<Rect?>(null) }
    var gridOrigin by remember { mutableStateOf(Offset.Zero) }
    val overDock = dragKey != null && (dockBounds?.let { dragCenterY >= it.top - 16f } == true)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { if (lockEnabled.value) Utils.lockScreen(ctx) },
                    onLongPress = { openSettings.value() }
                )
            }
            .pointerInput(Unit) {
                var total = 0f
                detectVerticalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (total < -110f) openDrawer.value(false)
                        else if (total > 130f && downEnabled.value) Utils.openNotifications(ctx)
                    },
                    onDragCancel = { total = 0f },
                    onVerticalDrag = { _, dy -> total += dy }
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (settings.showClock) {
                Spacer(Modifier.height(if (compact) 4.dp else 18.dp))
                ClockBlock(settings, palette, compact)
            }
            if (settings.showSearchBar && !compact) {
                Spacer(Modifier.height(14.dp))
                SearchPill(palette) { onOpenDrawer(true) }
            }
            Spacer(Modifier.height(if (compact) 4.dp else 10.dp))

            // ---- Apps y carpetas del inicio (mantén presionado y arrastra para moverlas) ----
            BoxWithConstraints(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .zIndex(if (dragKey != null) 5f else 0f)
                    .onGloballyPositioned { gridOrigin = it.positionInRoot() }
            ) {
                val cols = (maxWidth / (iconSize + 20.dp)).toInt().coerceIn(3, 9)
                val cellW = maxWidth / cols
                val cellH = if (maxHeight < iconSize + 42.dp) maxHeight else iconSize + 42.dp
                val rows = (maxHeight / cellH).toInt().coerceAtLeast(1)
                val density = LocalDensity.current
                val cellWpx = with(density) { cellW.toPx() }
                val cellHpx = with(density) { cellH.toPx() }

                val visible = store.items.filter {
                    when (it) {
                        is HomeItem.App -> appMap[it.key] != null && it.key !in hidden
                        is HomeItem.Folder -> store.folderById(it.id) != null
                    }
                }
                val effective = autoPlace(visible, cols, rows)
                val effState = rememberUpdatedState(effective)

                // Celda destino resaltada mientras arrastras
                val dk = dragKey
                val dpos = if (dk != null) effective[dk] else null
                if (dk != null && dpos != null) {
                    val tc = floor((dpos.first * cellWpx + cellWpx / 2 + dragOffset.x) / cellWpx).toInt().coerceIn(0, cols - 1)
                    val tr = floor((dpos.second * cellHpx + cellHpx / 2 + dragOffset.y) / cellHpx).toInt().coerceIn(0, rows - 1)
                    val occupied = effective.entries.any { it.key != dk && it.value == (tc to tr) }
                    if (!overDock) {
                        Box(
                            Modifier
                                .offset(cellW * tc, cellH * tr)
                                .size(cellW, cellH)
                                .padding(3.dp)
                                .background(
                                    if (occupied) palette.accent.copy(alpha = 0.18f) else Color.Transparent,
                                    RoundedCornerShape(18.dp)
                                )
                                .border(if (occupied) 3.dp else 2.dp, palette.accent.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
                        )
                    }
                }

                visible.forEach { item ->
                    val k = item.itemKey
                    val pos = effective[k] ?: return@forEach
                    key(k) {
                        val isDrag = dragKey == k
                        Box(
                            modifier = Modifier
                                .offset(cellW * pos.first, cellH * pos.second)
                                .size(cellW, cellH)
                                .zIndex(if (isDrag) 10f else 0f)
                                .graphicsLayer {
                                    if (isDrag) {
                                        translationX = dragOffset.x
                                        translationY = dragOffset.y
                                        scaleX = 1.12f
                                        scaleY = 1.12f
                                        alpha = 0.92f
                                    }
                                }
                                .pointerInput(k, pos, cols, rows, cellWpx, cellHpx) {
                                    var moved = 0f
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            dragKey = k; dragOffset = Offset.Zero; moved = 0f
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragOffset += amount
                                            moved += amount.getDistance()
                                            dragCenterY = gridOrigin.y + pos.second * cellHpx + cellHpx / 2 + dragOffset.y
                                        },
                                        onDragEnd = {
                                            val off = dragOffset
                                            if (moved < 20f) {
                                                // Mantener presionado sin mover: abre el menú
                                                when (item) {
                                                    is HomeItem.App -> appMap[item.key]?.let(onAppMenu)
                                                    is HomeItem.Folder -> onOpenFolder(item.id)
                                                }
                                            } else {
                                                val centerY = gridOrigin.y + pos.second * cellHpx + cellHpx / 2 + off.y
                                                val db = dockBounds
                                                if (settings.showDock && db != null && centerY >= db.top - 16f) {
                                                    // Soltar sobre el dock: se mueve al dock
                                                    store.freeze(effState.value)
                                                    when (item) {
                                                        is HomeItem.App ->
                                                            if (store.addToDock(item.key, settings.dockCapacity)) store.removeAppFromHome(item.key)
                                                            else Utils.toast(ctx, "El dock está lleno (máx. ${settings.dockCapacity})")
                                                        is HomeItem.Folder ->
                                                            if (!store.moveFolderToDock(item.id, settings.dockCapacity))
                                                                Utils.toast(ctx, "El dock está lleno (máx. ${settings.dockCapacity})")
                                                    }
                                                } else {
                                                    val nc = floor((pos.first * cellWpx + cellWpx / 2 + off.x) / cellWpx).toInt()
                                                    val nr = floor((pos.second * cellHpx + cellHpx / 2 + off.y) / cellHpx).toInt()
                                                    if (nc in 0 until cols && nr in 0 until rows) {
                                                        val eff = effState.value
                                                        val otherKey = eff.entries.firstOrNull { it.key != k && it.value == (nc to nr) }?.key
                                                        when {
                                                            otherKey == null -> store.commitMove(eff, k, nc, nr)
                                                            // App sobre app: crea carpeta con las dos
                                                            item is HomeItem.App && otherKey.startsWith("a:") -> {
                                                                store.freeze(eff)
                                                                store.createFolderFromTwo(item.key, otherKey.removePrefix("a:"), nc, nr)
                                                            }
                                                            // App sobre carpeta: se agrega a la carpeta
                                                            item is HomeItem.App && otherKey.startsWith("f:") -> {
                                                                store.freeze(eff)
                                                                store.addToFolder(otherKey.removePrefix("f:"), item.key)
                                                            }
                                                            // Carpeta sobre otro elemento: intercambian lugar
                                                            else -> store.commitMove(eff, k, nc, nr)
                                                        }
                                                    }
                                                }
                                            }
                                            dragKey = null; dragOffset = Offset.Zero; dragCenterY = -1f
                                        },
                                        onDragCancel = {
                                            // Mantener presionado y soltar sin mover: abre el menú
                                            if (dragKey == k && moved < 20f) {
                                                when (item) {
                                                    is HomeItem.App -> appMap[item.key]?.let(onAppMenu)
                                                    is HomeItem.Folder -> onOpenFolder(item.id)
                                                }
                                            }
                                            dragKey = null; dragOffset = Offset.Zero; dragCenterY = -1f
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            when (item) {
                                is HomeItem.App -> appMap[item.key]?.let { a ->
                                    AppIconView(
                                        a, repo, settings, palette, iconSize,
                                        onClick = { if (dragKey == null) Utils.launchApp(ctx, a) },
                                        onLongClick = null
                                    )
                                }
                                is HomeItem.Folder -> store.folderById(item.id)?.let { f ->
                                    FolderIconView(f, appMap, repo, settings, palette, iconSize, onClick = { if (dragKey == null) onOpenFolder(f.id) }, onLongClick = null)
                                }
                            }
                        }
                    }
                }
            }

            // ---- Dock ----
            if (settings.showDock) {
                DockBar(settings, repo, store, palette, appMap, iconSize, onAppMenu, onOpenFolder, overDock, { dockBounds = it }, onOpenDrawer = { onOpenDrawer(false) })
                Spacer(Modifier.height(10.dp))
            } else {
                DrawerHandle(palette) { onOpenDrawer(false) }
            }
        }
    }
}

@Composable
private fun ClockBlock(settings: LauncherSettings, palette: NeonPalette, compact: Boolean) {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            value = System.currentTimeMillis()
            val secs = (value / 1000L) % 60L
            delay(1000L * (61L - secs).coerceIn(1L, 60L))
        }
    }
    val pattern = if (settings.clock24h) "HH:mm" else "h:mm"
    val time = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(now))
    val date = SimpleDateFormat("EEEE, d 'de' MMMM", Locale.getDefault()).format(Date(now))
        .replaceFirstChar { it.uppercase() }
    if (compact) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(text = time, color = palette.theme.text, fontSize = 34.sp, fontWeight = FontWeight.Light, letterSpacing = 1.sp)
            Spacer(Modifier.size(10.dp))
            Text(text = date, color = palette.accent, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(bottom = 5.dp))
        }
    } else {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = time,
                color = palette.theme.text,
                fontSize = 64.sp,
                fontWeight = FontWeight.Light,
                letterSpacing = 2.sp
            )
            Text(text = date, color = palette.accent, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun SearchPill(palette: NeonPalette, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(palette.theme.surface.copy(alpha = palette.surfaceAlpha(0.65f)))
            .neonBorder(palette, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = palette.accent)
        Spacer(Modifier.size(10.dp))
        Text("Buscar apps", color = palette.theme.textDim, fontSize = 15.sp)
    }
}

/**
 * Dock con dos modos (Ajustes > Pantalla principal):
 *  - Fijo: hasta N elementos y el botón del logo al centro.
 *  - Deslizable: todos los elementos, se desplazan a izquierda y derecha; el logo queda fijo al final.
 */
@Composable
private fun DockBar(
    settings: LauncherSettings,
    repo: AppRepository,
    store: HomeStore,
    palette: NeonPalette,
    appMap: Map<String, AppEntry>,
    iconSize: Dp,
    onAppMenu: (AppEntry) -> Unit,
    onOpenFolder: (String) -> Unit,
    highlight: Boolean,
    onBounds: (Rect) -> Unit,
    onOpenDrawer: () -> Unit
) {
    val hidden = settings.hiddenApps
    val entries = store.dock.filter { e ->
        if (e.startsWith("f:")) store.folderById(e.removePrefix("f:")) != null
        else appMap[e] != null && e !in hidden
    }
    val dockIcon = iconSize * 0.92f
    val shape = RoundedCornerShape(30.dp)

    @Composable
    fun Entry(e: String) {
        val ctx = LocalContext.current
        if (e.startsWith("f:")) {
            store.folderById(e.removePrefix("f:"))?.let { f ->
                FolderIconView(f, appMap, repo, settings, palette, dockIcon, showLabel = false, onClick = { onOpenFolder(f.id) })
            }
        } else {
            appMap[e]?.let { a ->
                AppIconView(
                    a, repo, settings, palette, dockIcon,
                    showLabel = false,
                    onClick = { Utils.launchApp(ctx, a) },
                    onLongClick = { onAppMenu(a) }
                )
            }
        }
    }

    @Composable
    fun Logo() {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = "Abrir cajón de apps",
            modifier = Modifier
                .size(dockIcon)
                .clip(RoundedCornerShape(16.dp))
                .neonBorder(palette, RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenDrawer)
        )
    }

    val rowModifier = Modifier
        .widthIn(max = 720.dp)
        .fillMaxWidth()
        .onGloballyPositioned { onBounds(it.boundsInRoot()) }
        .clip(shape)
        .background(palette.theme.surface.copy(alpha = palette.surfaceAlpha(0.55f)))
        .neonBorder(palette, shape)
        .then(if (highlight) Modifier.border(3.dp, palette.accent, shape) else Modifier)
        .padding(horizontal = 10.dp, vertical = 8.dp)

    if (settings.dockMode == "scroll") {
        Row(rowModifier, verticalAlignment = Alignment.CenterVertically) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(entries, key = { it }) { e -> Entry(e) }
            }
            Spacer(Modifier.size(8.dp))
            Logo()
        }
    } else {
        val shown = entries.take(settings.dockCapacity)
        val leftCount = (shown.size + 1) / 2
        Row(
            rowModifier,
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            shown.take(leftCount).forEach { Entry(it) }
            Logo()
            shown.drop(leftCount).forEach { Entry(it) }
        }
    }
}

@Composable
private fun DrawerHandle(palette: NeonPalette, onClick: () -> Unit) {
    Box(
        Modifier
            .padding(vertical = 14.dp)
            .size(width = 64.dp, height = 8.dp)
            .clip(CircleShape)
            .background(palette.brush)
            .clickable(onClick = onClick)
    )
}

@Composable
fun FolderIconView(
    folder: FolderData,
    appMap: Map<String, AppEntry>,
    repo: AppRepository,
    settings: LauncherSettings,
    palette: NeonPalette,
    iconSize: Dp,
    showLabel: Boolean = settings.showLabels,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = onClick
) {
    val shape = iconShapeOf(settings.iconShape)
    val preview = folder.apps.filter { it !in settings.hiddenApps }.mapNotNull { appMap[it] }.take(4)
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(iconSize)
                .clip(shape)
                .background(palette.theme.surface.copy(alpha = palette.surfaceAlpha(0.7f)))
                .neonBorder(palette, shape)
                .padding(iconSize * 0.1f)
        ) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly) {
                preview.chunked(2).forEach { r ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        r.forEach { a -> MiniIcon(a, repo, iconSize * 0.32f) }
                    }
                }
            }
        }
        if (showLabel) {
            Text(
                folder.name, color = palette.theme.text, fontSize = 11.5.sp, maxLines = 1,
                modifier = Modifier.padding(top = 5.dp).widthIn(max = iconSize + 18.dp)
            )
        }
    }
}

@Composable
private fun MiniIcon(app: AppEntry, repo: AppRepository, size: Dp) {
    val icon by produceState(repo.cachedIcon(app), app.key, repo.iconVersion) {
        value = repo.cachedIcon(app) ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { repo.loadIcon(app) }
    }
    icon?.first?.let {
        Image(bitmap = it, contentDescription = null, modifier = Modifier.size(size).clip(RoundedCornerShape(8.dp)))
    }
}
