@file:OptIn(ExperimentalFoundationApi::class)

package com.shenlong.movil.launcher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shenlong.movil.launcher.R
import com.shenlong.movil.launcher.data.AppEntry
import com.shenlong.movil.launcher.data.AppRepository
import com.shenlong.movil.launcher.data.FolderData
import com.shenlong.movil.launcher.data.HomeItem
import com.shenlong.movil.launcher.data.HomeStore
import com.shenlong.movil.launcher.data.LauncherSettings
import com.shenlong.movil.launcher.util.Utils
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val iconSize = baseIconSize(settings)

    val openDrawer = rememberUpdatedState(onOpenDrawer)
    val openSettings = rememberUpdatedState(onOpenSettings)
    val lockEnabled = rememberUpdatedState(settings.gestureDoubleTapLock)
    val downEnabled = rememberUpdatedState(settings.gestureSwipeDown)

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
                Spacer(Modifier.height(18.dp))
                ClockBlock(settings, palette)
            }
            if (settings.showSearchBar) {
                Spacer(Modifier.height(14.dp))
                SearchPill(palette) { onOpenDrawer(true) }
            }
            Spacer(Modifier.height(10.dp))

            // ---- Apps y carpetas del inicio ----
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val cell = iconSize + 26.dp
                val cols = (maxWidth / cell).toInt().coerceIn(3, 9)
                val visible = store.items.filter { it !is HomeItem.App || (appMap[it.key] != null && it.key !in hidden) }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(cols),
                    userScrollEnabled = false,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    items(visible, key = { if (it is HomeItem.App) "a" + it.key else "f" + (it as HomeItem.Folder).id }) { item ->
                        when (item) {
                            is HomeItem.App -> appMap[item.key]?.let { a ->
                                AppIconView(
                                    a, repo, settings, palette, iconSize,
                                    onClick = { Utils.launchApp(ctx, a) },
                                    onLongClick = { onAppMenu(a) }
                                )
                            }
                            is HomeItem.Folder -> store.folderById(item.id)?.let { f ->
                                FolderIconView(f, appMap, repo, settings, palette, iconSize) { onOpenFolder(f.id) }
                            }
                        }
                    }
                }
            }

            // ---- Dock ----
            if (settings.showDock) {
                DockBar(settings, repo, store, palette, appMap, iconSize, onAppMenu, onOpenDrawer = { onOpenDrawer(false) })
                Spacer(Modifier.height(10.dp))
            } else {
                DrawerHandle(palette) { onOpenDrawer(false) }
            }
        }
    }
}

@Composable
private fun ClockBlock(settings: LauncherSettings, palette: NeonPalette) {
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

@Composable
private fun SearchPill(palette: NeonPalette, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .widthIn(max = 560.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(palette.theme.surface.copy(alpha = 0.65f))
            .border(1.5.dp, palette.brush, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Default.Search, contentDescription = null, tint = palette.accent)
        Spacer(Modifier.size(10.dp))
        Text("Buscar apps", color = palette.theme.textDim, fontSize = 15.sp)
    }
}

@Composable
private fun DockBar(
    settings: LauncherSettings,
    repo: AppRepository,
    store: HomeStore,
    palette: NeonPalette,
    appMap: Map<String, AppEntry>,
    iconSize: Dp,
    onAppMenu: (AppEntry) -> Unit,
    onOpenDrawer: () -> Unit
) {
    val ctx = LocalContext.current
    val hidden = settings.hiddenApps
    val dockApps = store.dock.mapNotNull { appMap[it] }.filter { it.key !in hidden }
    val shape = RoundedCornerShape(30.dp)
    Row(
        modifier = Modifier
            .widthIn(max = 720.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(palette.theme.surface.copy(alpha = 0.55f))
            .border(1.5.dp, palette.brush, shape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        dockApps.forEach { a ->
            AppIconView(
                a, repo, settings, palette, iconSize * 0.92f,
                showLabel = false,
                onClick = { Utils.launchApp(ctx, a) },
                onLongClick = { onAppMenu(a) }
            )
        }
        // Botón del cajón con el logo del launcher
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = "Abrir cajón de apps",
            modifier = Modifier
                .size(iconSize * 0.92f)
                .clip(RoundedCornerShape(16.dp))
                .border(1.5.dp, palette.brush, RoundedCornerShape(16.dp))
                .clickable(onClick = onOpenDrawer)
        )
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
    onClick: () -> Unit
) {
    val shape = iconShapeOf(settings.iconShape)
    val preview = folder.apps.mapNotNull { appMap[it] }.take(4)
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(iconSize)
                .clip(shape)
                .background(palette.theme.surface.copy(alpha = 0.7f))
                .border(1.5.dp, palette.brush, shape)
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
        if (settings.showLabels) {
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
