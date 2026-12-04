package com.shenlong.movil.launcher.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.key
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.floor
import androidx.compose.foundation.layout.Box
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.shenlong.movil.launcher.data.AppEntry
import com.shenlong.movil.launcher.data.FolderData
import com.shenlong.movil.launcher.data.HomeStore
import com.shenlong.movil.launcher.data.LauncherSettings
import com.shenlong.movil.launcher.util.Utils

@Composable
fun NeonTextField(
    value: String,
    onValueChange: (String) -> Unit,
    palette: NeonPalette,
    hint: String,
    modifier: Modifier = Modifier,
    numeric: Boolean = false,
    secret: Boolean = false,
    singleLine: Boolean = true
) {
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        textStyle = TextStyle(color = palette.theme.text, fontSize = 16.sp),
        cursorBrush = SolidColor(palette.accent),
        keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.NumberPassword) else KeyboardOptions.Default,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        modifier = modifier
            .clip(shape)
            .background(palette.theme.background.copy(alpha = 0.6f))
            .border(1.2.dp, palette.accent.copy(alpha = 0.8f), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        decorationBox = { inner ->
            if (value.isEmpty()) Text(hint, color = palette.theme.textDim, fontSize = 16.sp)
            inner()
        }
    )
}

@Composable
fun NeonButton(text: String, palette: NeonPalette, modifier: Modifier = Modifier, filled: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Text(
        text = text,
        color = if (filled) Color.Black else palette.accent,
        fontWeight = FontWeight.Bold,
        fontSize = 15.sp,
        modifier = modifier
            .clip(shape)
            .then(if (filled) Modifier.background(palette.brush) else Modifier.border(1.5.dp, palette.accent, shape))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 11.dp)
    )
}

@Composable
private fun MenuRow(text: String, palette: NeonPalette, danger: Boolean = false, onClick: () -> Unit) {
    Text(
        text = text,
        color = if (danger) Color(0xFFFF5470) else palette.theme.text,
        fontSize = 16.sp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 13.dp)
    )
}

/** Menú al mantener presionada una app. */
@Composable
fun AppMenuDialog(
    app: AppEntry,
    ctx: Context,
    settings: LauncherSettings,
    store: HomeStore,
    palette: NeonPalette,
    onDismiss: () -> Unit,
    onNewFolder: (AppEntry) -> Unit
) {
    val hidden = app.key in settings.hiddenApps
    Dialog(onDismissRequest = onDismiss) {
        NeonCard(palette, contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    app.label, color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 18.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
                MenuRow("Abrir", palette) { onDismiss(); Utils.launchApp(ctx, app) }
                if (store.isOnHome(app.key)) {
                    MenuRow("Quitar del inicio", palette) { store.removeAppFromHome(app.key); onDismiss() }
                } else {
                    MenuRow("Agregar al inicio", palette) { store.addToHome(app.key); onDismiss() }
                }
                if (app.key in store.dock) {
                    MenuRow("Quitar del dock", palette) { store.removeFromDock(app.key); onDismiss() }
                } else {
                    MenuRow("Agregar al dock", palette) {
                        if (!store.addToDock(app.key, settings.dockCapacity)) {
                            Utils.toast(ctx, "El dock está lleno (máx. ${settings.dockCapacity}). Puedes cambiarlo en Ajustes > Pantalla principal.")
                        }
                        onDismiss()
                    }
                }
                MenuRow("Crear carpeta con esta app", palette) { onNewFolder(app); onDismiss() }
                store.folders.forEach { f ->
                    if (app.key !in f.apps) {
                        MenuRow("Agregar a carpeta: ${f.name}", palette) { store.addToFolder(f.id, app.key); onDismiss() }
                    }
                }
                store.folders.forEach { f ->
                    if (app.key in f.apps) {
                        MenuRow("Quitar de la carpeta: ${f.name}", palette) { store.removeFromFolder(f.id, app.key); onDismiss() }
                    }
                }
                MenuRow(if (hidden) "Mostrar app" else "Ocultar app", palette) {
                    settings.hiddenApps = if (hidden) settings.hiddenApps - app.key else settings.hiddenApps + app.key
                    onDismiss()
                }
                MenuRow("Información de la app", palette) { onDismiss(); Utils.openAppInfo(ctx, app.packageName) }
                MenuRow("Desinstalar", palette, danger = true) { onDismiss(); Utils.uninstall(ctx, app.packageName) }
            }
        }
    }
}

/** Pide un nombre (nueva carpeta o renombrar). */
@Composable
fun NameDialog(title: String, initial: String, palette: NeonPalette, onDismiss: () -> Unit, onOk: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    Dialog(onDismissRequest = onDismiss) {
        DialogCard(palette) {
            Column {
                Text(title, color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(12.dp))
                NeonTextField(text, { text = it.take(24) }, palette, "Nombre", Modifier.fillMaxWidth())
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    NeonButton("Cancelar", palette, filled = false, onClick = onDismiss)
                    Spacer(Modifier.width(10.dp))
                    NeonButton("Aceptar", palette) { onOk(text.trim()) }
                }
            }
        }
    }
}

/** Contenido de una carpeta. */
@Composable
fun FolderDialog(
    folder: FolderData,
    apps: Map<String, AppEntry>,
    repo: com.shenlong.movil.launcher.data.AppRepository,
    settings: LauncherSettings,
    store: HomeStore,
    palette: NeonPalette,
    ctx: Context,
    onDismiss: () -> Unit,
    onLongApp: (AppEntry) -> Unit
) {
    var renaming by remember { mutableStateOf(false) }
    if (renaming) {
        NameDialog("Renombrar carpeta", folder.name, palette, { renaming = false }) {
            store.renameFolder(folder.id, it.ifBlank { folder.name }); renaming = false
        }
    }
    Dialog(onDismissRequest = onDismiss) {
        DialogCard(palette) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    folder.name, color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 20.sp,
                    modifier = Modifier.clickable { renaming = true }.padding(6.dp)
                )
                Text("Toca el nombre para cambiarlo", color = palette.theme.textDim, fontSize = 11.sp)
                Spacer(Modifier.height(10.dp))
                Text("Mantén presionada una app y arrástrala para cambiarla de lugar", color = palette.theme.textDim, fontSize = 11.sp)
                Spacer(Modifier.height(6.dp))
                val visible = folder.apps.filter { it !in settings.hiddenApps }.mapNotNull { apps[it] }
                val cellW = 86.dp
                val cellH = 100.dp
                val density = LocalDensity.current
                val cwPx = with(density) { cellW.toPx() }
                val chPx = with(density) { cellH.toPx() }
                val rowsN = ((visible.size + 2) / 3).coerceAtLeast(1)
                var dragKey by remember { mutableStateOf<String?>(null) }
                var dragOff by remember { mutableStateOf(Offset.Zero) }
                Column(
                    Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(Modifier.size(cellW * 3, cellH * rowsN)) {
                        visible.forEachIndexed { i, a ->
                            key(a.key) {
                                val isDrag = dragKey == a.key
                                Box(
                                    Modifier
                                        .offset(cellW * (i % 3), cellH * (i / 3))
                                        .size(cellW, cellH)
                                        .zIndex(if (isDrag) 10f else 0f)
                                        .graphicsLayer {
                                            if (isDrag) {
                                                translationX = dragOff.x
                                                translationY = dragOff.y
                                                scaleX = 1.1f
                                                scaleY = 1.1f
                                                alpha = 0.92f
                                            }
                                        }
                                        .pointerInput(a.key, i, visible.size) {
                                            var moved = 0f
                                            detectDragGesturesAfterLongPress(
                                                onDragStart = { dragKey = a.key; dragOff = Offset.Zero; moved = 0f },
                                                onDrag = { change, amount ->
                                                    change.consume()
                                                    dragOff += amount
                                                    moved += amount.getDistance()
                                                },
                                                onDragEnd = {
                                                    if (moved < 20f) {
                                                        onLongApp(a)
                                                    } else {
                                                        val cx = (i % 3) * cwPx + cwPx / 2 + dragOff.x
                                                        val cy = (i / 3) * chPx + chPx / 2 + dragOff.y
                                                        val tc = floor(cx / cwPx).toInt().coerceIn(0, 2)
                                                        val tr = floor(cy / chPx).toInt().coerceIn(0, rowsN - 1)
                                                        val ti = (tr * 3 + tc).coerceIn(0, visible.size - 1)
                                                        if (ti != i) store.reorderInFolder(folder.id, a.key, visible[ti].key)
                                                    }
                                                    dragKey = null; dragOff = Offset.Zero
                                                },
                                                onDragCancel = {
                                                    if (dragKey == a.key && moved < 20f) onLongApp(a)
                                                    dragKey = null; dragOff = Offset.Zero
                                                }
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    AppIconView(
                                        a, repo, settings, palette, 54.dp,
                                        modifier = Modifier.width(cellW),
                                        onClick = { if (dragKey == null) { onDismiss(); Utils.launchApp(ctx, a) } },
                                        onLongClick = null
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                val inDock = store.folderInDock(folder.id)
                NeonButton(if (inDock) "Mover al inicio" else "Mover al dock", palette, filled = false) {
                    if (inDock) {
                        store.moveFolderToHome(folder.id)
                    } else if (!store.moveFolderToDock(folder.id, settings.dockCapacity)) {
                        Utils.toast(ctx, "El dock está lleno (máx. ${settings.dockCapacity})")
                    }
                    onDismiss()
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonButton("Eliminar carpeta", palette, filled = false) { store.deleteFolder(folder.id); onDismiss() }
                    NeonButton("Cerrar", palette, onClick = onDismiss)
                }
            }
        }
    }
}

/** Crea o verifica el PIN de las apps ocultas. */
@Composable
fun PinDialog(
    palette: NeonPalette,
    title: String,
    confirmNew: Boolean,
    expectedHash: String,
    onDismiss: () -> Unit,
    onSuccess: (hash: String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }
    Dialog(onDismissRequest = onDismiss) {
        DialogCard(palette) {
            Column {
                Text(title, color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(12.dp))
                NeonTextField(pin, { pin = it.filter(Char::isDigit).take(8); error = "" }, palette, "PIN (4 a 8 dígitos)",
                    Modifier.fillMaxWidth(), numeric = true, secret = true)
                if (confirmNew) {
                    Spacer(Modifier.height(10.dp))
                    NeonTextField(pin2, { pin2 = it.filter(Char::isDigit).take(8); error = "" }, palette, "Repite el PIN",
                        Modifier.fillMaxWidth(), numeric = true, secret = true)
                }
                if (error.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(error, color = Color(0xFFFF5470), fontSize = 13.sp)
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    NeonButton("Cancelar", palette, filled = false, onClick = onDismiss)
                    Spacer(Modifier.width(10.dp))
                    NeonButton("Aceptar", palette) {
                        when {
                            pin.length < 4 -> error = "Mínimo 4 dígitos"
                            confirmNew && pin != pin2 -> error = "Los PIN no coinciden"
                            !confirmNew && Utils.hashPin(pin) != expectedHash -> error = "PIN incorrecto"
                            else -> onSuccess(Utils.hashPin(pin))
                        }
                    }
                }
            }
        }
    }
}

/** Nueva carpeta: nombre y lugar donde se coloca (inicio o dock). */
@Composable
fun NewFolderDialog(palette: NeonPalette, onDismiss: () -> Unit, onCreate: (name: String, inDock: Boolean) -> Unit) {
    var text by remember { mutableStateOf("Carpeta") }
    Dialog(onDismissRequest = onDismiss) {
        DialogCard(palette) {
            Column {
                Text("Nueva carpeta", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(12.dp))
                NeonTextField(text, { text = it.take(24) }, palette, "Nombre", Modifier.fillMaxWidth())
                Spacer(Modifier.height(14.dp))
                Text("¿Dónde la quieres poner?", color = palette.theme.textDim, fontSize = 14.sp)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonButton("En el inicio", palette) { onCreate(text.trim(), false) }
                    NeonButton("En el dock", palette) { onCreate(text.trim(), true) }
                }
                Spacer(Modifier.height(10.dp))
                NeonButton("Cancelar", palette, filled = false, onClick = onDismiss)
            }
        }
    }
}
