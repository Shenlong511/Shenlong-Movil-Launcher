@file:OptIn(ExperimentalFoundationApi::class)

package com.shenlong.movil.launcher.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shenlong.movil.launcher.data.AppEntry
import com.shenlong.movil.launcher.data.AppRepository
import com.shenlong.movil.launcher.data.LauncherSettings
import com.shenlong.movil.launcher.data.sectionOf
import com.shenlong.movil.launcher.data.normalizeText
import com.shenlong.movil.launcher.util.Utils
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

private val Letters: List<Char> = listOf('#') + ('A'..'Z').toList()

@Composable
fun DrawerScreen(
    settings: LauncherSettings,
    repo: AppRepository,
    palette: NeonPalette,
    focusSearch: Boolean,
    hiddenUnlocked: Boolean,
    onRequestUnlock: (onOk: () -> Unit) -> Unit,
    onLockHidden: () -> Unit,
    onClose: () -> Unit,
    onAppMenu: (AppEntry) -> Unit
) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var showHiddenMode by remember { mutableStateOf(false) }
    val hiddenKeys = settings.hiddenApps
    val anyHidden = repo.apps.any { it.key in hiddenKeys }

    val list: List<AppEntry> = remember(repo.apps, hiddenKeys, query, showHiddenMode, settings.sortOrder, hiddenUnlocked) {
        val q = normalizeText(query.trim())
        val base = repo.apps.filter { if (showHiddenMode && hiddenUnlocked) it.key in hiddenKeys else it.key !in hiddenKeys }
        val filtered = if (q.isEmpty()) base else base.filter { it.sortKey.contains(q) }
        val sorted = filtered.sortedBy { it.sortKey }
        if (settings.sortOrder == "za") sorted.reversed() else sorted
    }

    val isList = settings.drawerStyle == "list"
    val iconSize = baseIconSize(settings)
    val focus = remember { FocusRequester() }

    // Deslizar hacia abajo estando arriba de la lista cierra el cajón.
    val closeNow = rememberUpdatedState(onClose)
    val pullToClose = remember {
        object : NestedScrollConnection {
            var pulled = 0f
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f) pulled = 0f
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.Drag && available.y > 0f) pulled += available.y
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (pulled > 170f) closeNow.value()
                pulled = 0f
                return Velocity.Zero
            }
        }
    }
    LaunchedEffect(focusSearch) { if (focusSearch) runCatching { focus.requestFocus() } }

    Box(
        Modifier
            .fillMaxSize()
            .nestedScroll(pullToClose)
            .pointerInput(Unit) { detectTapGestures { } }
            .background(palette.theme.background.copy(alpha = if (palette.theme.dark) 0.88f else 0.94f))
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(start = 14.dp, end = 6.dp)
        ) {
            Spacer(Modifier.size(10.dp))
            // ---- Barra superior ----
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
                    .pointerInput(Unit) {
                        var total = 0f
                        detectVerticalDragGestures(
                            onDragStart = { total = 0f },
                            onDragEnd = { if (total > 110f) closeNow.value() },
                            onDragCancel = { total = 0f },
                            onVerticalDrag = { _, dy -> total += dy }
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val shape = RoundedCornerShape(50)
                Row(
                    Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(palette.theme.surface.copy(alpha = 0.7f))
                        .neonBorder(palette, shape)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, null, tint = palette.accent)
                    Spacer(Modifier.width(8.dp))
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.theme.text, fontSize = 16.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.weight(1f).focusRequester(focus),
                        decorationBox = { inner ->
                            if (query.isEmpty()) Text("Buscar apps", color = palette.theme.textDim, fontSize = 16.sp)
                            inner()
                        }
                    )
                    if (query.isNotEmpty()) {
                        Icon(Icons.Default.Close, "Borrar", tint = palette.theme.textDim,
                            modifier = Modifier.clickable { query = "" })
                    }
                }
                BarButton(if (isList) Icons.Default.GridView else Icons.Default.ViewList, palette) {
                    settings.drawerStyle = if (isList) "grid" else "list"
                }
                if (anyHidden || showHiddenMode) {
                    BarButton(if (showHiddenMode) Icons.Default.VisibilityOff else Icons.Default.Visibility, palette) {
                        if (showHiddenMode) {
                            showHiddenMode = false
                            onLockHidden()
                        } else {
                            onRequestUnlock { showHiddenMode = true }
                        }
                    }
                }
                BarButton(Icons.Default.Close, palette, onClick = onClose)
            }

            if (showHiddenMode && hiddenUnlocked) {
                Text(
                    "Apps ocultas (toca el ojo para volver a ocultarlas)",
                    color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 8.dp, start = 6.dp)
                )
            }

            // ---- Lista / cuadrícula + índice lateral ----
            Row(Modifier.weight(1f).fillMaxWidth().padding(top = 6.dp)) {
                val scope = rememberCoroutineScope()
                if (isList) {
                    val state = rememberLazyListState()
                    LazyColumn(state = state, modifier = Modifier.weight(1f).fillMaxHeight()) {
                        items(list, key = { it.key }) { app ->
                            DrawerRow(app, repo, settings, palette, iconSize * 0.8f, onAppMenu)
                        }
                    }
                    if (settings.sortOrder == "az" && query.isEmpty()) {
                        IndexRail(list, palette) { idx -> scope.launch { state.scrollToItem(idx) } }
                    }
                } else {
                    val state = rememberLazyGridState()
                    BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                        val cell = iconSize + 24.dp
                        val auto = (maxWidth / cell).toInt().coerceIn(3, 6)
                        val cols = if (settings.gridColumns in 3..6) settings.gridColumns else auto
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(cols),
                            state = state,
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(list, key = { it.key }) { app ->
                                AppIconView(
                                    app, repo, settings, palette, iconSize,
                                    onClick = { Utils.launchApp(ctx, app) },
                                    onLongClick = { onAppMenu(app) }
                                )
                            }
                        }
                    }
                    if (settings.sortOrder == "az" && query.isEmpty()) {
                        IndexRail(list, palette) { idx -> scope.launch { state.scrollToItem(idx) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun BarButton(icon: androidx.compose.ui.graphics.vector.ImageVector, palette: NeonPalette, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .size(44.dp)
            .clip(shape)
            .background(palette.theme.surface.copy(alpha = 0.7f))
            .border(1.5.dp, palette.accent.copy(alpha = 0.8f), shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, null, tint = palette.accent)
    }
}

@Composable
private fun DrawerRow(
    app: AppEntry,
    repo: AppRepository,
    settings: LauncherSettings,
    palette: NeonPalette,
    iconSize: androidx.compose.ui.unit.Dp,
    onAppMenu: (AppEntry) -> Unit
) {
    val ctx = LocalContext.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = { Utils.launchApp(ctx, app) }, onLongClick = { onAppMenu(app) })
            .padding(vertical = 4.dp, horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppIconView(app, repo, settings, palette, iconSize, showLabel = false, onClick = { Utils.launchApp(ctx, app) }, onLongClick = { onAppMenu(app) })
        Spacer(Modifier.width(14.dp))
        Text(app.label, color = palette.theme.text, fontSize = 17.sp, maxLines = 1)
    }
}

/** Letras laterales: toca o arrastra para saltar a una letra. En pantallas bajas muestra solo algunas. */
@Composable
private fun IndexRail(list: List<AppEntry>, palette: NeonPalette, onJump: (Int) -> Unit) {
    val firstIndex = remember(list) {
        val m = LinkedHashMap<Char, Int>()
        list.forEachIndexed { i, a -> m.putIfAbsent(sectionOf(a.sortKey), i) }
        m
    }
    if (firstIndex.isEmpty()) return
    var height by remember { mutableStateOf(1) }
    var active by remember { mutableStateOf<Char?>(null) }
    val heightDp = with(LocalDensity.current) { height.toDp() }
    val step = if (heightDp >= 400.dp) 1 else if (heightDp >= 200.dp) 2 else 3
    val shown = remember(step) { Letters.filterIndexed { i, _ -> i % step == 0 } }

    fun jumpAt(y: Float) {
        val i = ((y / height) * shown.size).toInt().coerceIn(0, shown.size - 1)
        val start = Letters.indexOf(shown[i])
        var k = start
        while (k < Letters.size && Letters[k] !in firstIndex) k++
        if (k >= Letters.size) {
            k = start
            while (k >= 0 && Letters[k] !in firstIndex) k--
        }
        if (k in Letters.indices) {
            val ch = Letters[k]
            active = ch
            firstIndex[ch]?.let(onJump)
        }
    }

    Column(
        Modifier
            .width(26.dp)
            .fillMaxHeight()
            .onSizeChanged { height = it.height.coerceAtLeast(1) }
            .pointerInput(firstIndex, step) {
                detectTapGestures(onTap = { jumpAt(it.y) })
            }
            .pointerInput(firstIndex, step) {
                detectDragGestures(
                    onDragStart = { jumpAt(it.y) },
                    onDragEnd = { active = null },
                    onDragCancel = { active = null },
                    onDrag = { change, _ -> change.consume(); jumpAt(change.position.y) }
                )
            },
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        shown.forEach { ch ->
            val from = Letters.indexOf(ch)
            val range = Letters.subList(from, minOf(from + step, Letters.size))
            val on = range.any { it in firstIndex }
            val isActive = active != null && active in range
            Text(
                ch.toString(),
                fontSize = 10.sp,
                fontWeight = if (isActive) FontWeight.ExtraBold else FontWeight.Medium,
                color = when {
                    isActive -> palette.accent
                    on -> palette.theme.text
                    else -> palette.theme.textDim.copy(alpha = 0.35f)
                }
            )
        }
    }
}

@Suppress("unused")
private fun keepGridState(s: LazyGridState) = s
