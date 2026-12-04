@file:OptIn(ExperimentalLayoutApi::class)

package com.shenlong.movil.launcher.ui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.shenlong.movil.launcher.R
import com.shenlong.movil.launcher.data.AppEntry
import com.shenlong.movil.launcher.data.AppRepository
import com.shenlong.movil.launcher.data.Backup
import com.shenlong.movil.launcher.data.LauncherSettings
import com.shenlong.movil.launcher.data.normalizeText
import com.shenlong.movil.launcher.util.Utils

private enum class Section(val title: String, val subtitle: String, val icon: ImageVector) {
    Appearance("Apariencia", "Temas, colores neón y multicolor", Icons.Default.Palette),
    Wallpaper("Fondos", "10 imágenes, 10 videos o los tuyos", Icons.Default.Image),
    Screen("Pantalla principal", "Rotación, reloj, dock y búsqueda", Icons.Default.PhoneAndroid),
    Drawer("Cajón de apps", "Cuadrícula, lista y orden", Icons.Default.ViewModule),
    Apps("Mostrar / ocultar apps", "Individual o todas a la vez", Icons.Default.VisibilityOff),
    Gestures("Gestos", "Doble toque y deslizar", Icons.Default.Gesture),
    Backup("Respaldo", "Guardar y restaurar ajustes", Icons.Default.Backup),
    Donation("Donación", "Apoya el proyecto", Icons.Default.Favorite),
    About("Acerca de", "Shenlong Movil Launcher", Icons.Default.Info)
}

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    repo: AppRepository,
    palette: NeonPalette,
    onClose: () -> Unit,
    onSetDefault: () -> Unit,
    onRecreate: () -> Unit
) {
    var section by remember { mutableStateOf<Section?>(null) }
    BackHandler { if (section != null) section = null else onClose() }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { } }
            .background(palette.theme.background)
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            // ---- Barra superior ----
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier.size(44.dp).clip(CircleShape).clickable { if (section != null) section = null else onClose() },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Atrás", tint = palette.accent) }
                Text(
                    section?.title ?: "Ajustes",
                    color = palette.theme.text, fontSize = 22.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }

            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Column(
                    Modifier
                        .widthIn(max = 760.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 32.dp)
                ) {
                    when (section) {
                        null -> MainMenu(palette) { section = it }
                        Section.Appearance -> AppearanceSection(settings, repo, palette)
                        Section.Wallpaper -> WallpaperSection(settings, palette)
                        Section.Screen -> ScreenSection(settings, palette, onSetDefault)
                        Section.Drawer -> DrawerSection(settings, palette)
                        Section.Apps -> AppsSection(settings, repo, palette)
                        Section.Gestures -> GesturesSection(settings, palette)
                        Section.Backup -> BackupSection(palette, onRecreate)
                        Section.Donation -> DonationSection(palette)
                        Section.About -> AboutSection(palette, onSetDefault)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------ Piezas reutilizables

@Composable
private fun MainMenu(palette: NeonPalette, onPick: (Section) -> Unit) {
    Spacer(Modifier.height(6.dp))
    Section.values().forEach { s ->
        NeonCard(
            palette,
            modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable { onPick(s) },
            corner = 18.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(s.icon, null, tint = palette.accent, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(s.title, color = palette.theme.text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Text(s.subtitle, color = palette.theme.textDim, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun SettingSwitch(
    title: String,
    subtitle: String?,
    checked: Boolean,
    palette: NeonPalette,
    onChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onChange(!checked) }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = palette.theme.text, fontSize = 18.sp)
            if (subtitle != null) Text(subtitle, color = palette.theme.textDim, fontSize = 14.sp)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.theme.textDim,
                uncheckedTrackColor = palette.theme.surface,
                uncheckedBorderColor = palette.theme.textDim
            )
        )
    }
}

@Composable
private fun SettingSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    palette: NeonPalette,
    valueText: String,
    onChange: (Float) -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp, horizontal = 4.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(title, color = palette.theme.text, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text(valueText, color = palette.accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value, onValueChange = onChange, valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.accent,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.theme.surface
            )
        )
    }
}

@Composable
private fun Chips(
    options: List<Pair<String, String>>,
    selected: String,
    palette: NeonPalette,
    onSelect: (String) -> Unit
) {
    FlowRow(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (id, label) ->
            val on = id == selected
            val shape = RoundedCornerShape(50)
            Text(
                label,
                color = if (on) Color.Black else palette.theme.text,
                fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
                fontSize = 14.sp,
                modifier = Modifier
                    .clip(shape)
                    .then(if (on) Modifier.background(palette.brush) else Modifier.border(1.2.dp, palette.theme.textDim.copy(alpha = 0.6f), shape))
                    .clickable { onSelect(id) }
                    .padding(horizontal = 16.dp, vertical = 9.dp)
            )
        }
    }
}

@Composable
private fun Hint(text: String, palette: NeonPalette) {
    Text(text, color = palette.theme.textDim, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp))
}

// ------------------------------------------------------------------ Apariencia

@Composable
private fun AppearanceSection(settings: LauncherSettings, repo: AppRepository, palette: NeonPalette) {
    SectionTitle("TEMA / ESTILO", palette)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Themes.forEach { t ->
            val on = t.id == settings.themeId
            val shape = RoundedCornerShape(16.dp)
            Column(
                Modifier
                    .width(104.dp)
                    .clip(shape)
                    .background(t.background)
                    .border(if (on) 2.5.dp else 1.dp, if (on) palette.accent else t.textDim.copy(alpha = 0.4f), shape)
                    .clickable { settings.themeId = t.id }
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.fillMaxWidth().height(34.dp).clip(RoundedCornerShape(10.dp)).background(Brush.horizontalGradient(t.neon)))
                Spacer(Modifier.height(8.dp))
                Text(t.name, color = t.text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            }
        }
    }

    SectionTitle("ESTILO DE PANELES Y BORDES", palette)
    Chips(
        listOf(
            "neon" to "Neón", "glass" to "Cristal", "flat" to "Plano", "outline" to "Contorno",
            "thick" to "Borde grueso", "double" to "Doble borde", "dashed" to "Punteado",
            "soft" to "Suave", "cut" to "Recortado", "square" to "Cuadrado"
        ),
        settings.uiStyle, palette
    ) { settings.uiStyle = it }

    SectionTitle("COLOR NEÓN", palette)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        AccentOptions.forEach { a ->
            val on = a.id == settings.accentId
            val fill: Brush = when (a.id) {
                "multi" -> Brush.sweepGradient(
                    listOf(Color(0xFFFF2A6D), Color(0xFFFFEA00), Color(0xFF39FF14), Color(0xFF00E5FF), Color(0xFFB026FF), Color(0xFFFF2A6D))
                )
                "theme" -> Brush.linearGradient(themeById(settings.themeId).neon)
                else -> Brush.linearGradient(listOf(a.color!!, a.color))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(66.dp).clickable { settings.accentId = a.id }) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(fill)
                        .border(if (on) 3.dp else 1.dp, if (on) palette.theme.text else palette.theme.textDim.copy(alpha = 0.5f), CircleShape)
                )
                Text(a.name, color = if (on) palette.accent else palette.theme.textDim, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
    if (settings.accentId == "multi") {
        SettingSlider("Velocidad del multicolor", settings.multiSpeed, 0.3f..3f, palette, "%.1fx".format(settings.multiSpeed)) { settings.multiSpeed = it }
    }
    SettingSlider("Intensidad del brillo neón", settings.glow, 0f..1f, palette, "${(settings.glow * 100).toInt()}%") { settings.glow = it }

    SectionTitle("ÍCONOS", palette)
    SettingSlider("Tamaño de íconos", settings.iconScale, 0.7f..1.4f, palette, "${(settings.iconScale * 100).toInt()}%") { settings.iconScale = it }
    Text("Forma", color = palette.theme.text, fontSize = 16.sp, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
    Chips(
        listOf("circle" to "Círculo", "squircle" to "Cuadrado redondeado", "rounded" to "Redondeado", "square" to "Cuadrado", "leaf" to "Hoja", "cut" to "Esquinas cortadas"),
        settings.iconShape, palette
    ) { settings.iconShape = it }
    SettingSwitch("Mostrar nombres", "Etiqueta bajo cada ícono", settings.showLabels, palette) { settings.showLabels = it }

    SectionTitle("PACK DE ÍCONOS", palette)
    val packs = remember { repo.listIconPacks() }
    if (packs.isEmpty()) {
        Hint("No hay packs de íconos instalados. Instala uno compatible (ADW / Nova) desde la tienda y aparecerá aquí.", palette)
    } else {
        Chips(listOf("" to "Predeterminado") + packs.map { it.packageName to it.label }, settings.iconPack, palette) {
            settings.iconPack = it
            repo.onIconPackChanged()
        }
    }
}

// ------------------------------------------------------------------ Fondos

@Composable
private fun AssetThumb(path: String, selected: Boolean, palette: NeonPalette, video: Boolean, label: String, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val bmp by produceState<Bitmap?>(null, path) { value = loadAssetBitmap(ctx, path) }
    val shape = RoundedCornerShape(14.dp)
    Box(
        Modifier
            .size(width = 84.dp, height = 150.dp)
            .clip(shape)
            .background(Color.Black)
            .border(if (selected) 3.dp else 1.dp, if (selected) palette.accent else palette.theme.textDim.copy(alpha = 0.4f), shape)
            .clickable(onClick = onClick)
    ) {
        bmp?.let { Image(it.asImageBitmap(), label, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        if (video) {
            Text(
                "▶", color = Color.White, fontSize = 12.sp,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Text(
            label, color = Color.White, fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 2,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black.copy(alpha = 0.55f)).padding(3.dp)
        )
    }
}

@Composable
private fun WallpaperSection(settings: LauncherSettings, palette: NeonPalette) {
    val ctx = LocalContext.current

    fun persist(uri: Uri) {
        try {
            ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (e: Exception) {
            // algunos proveedores no permiten permiso persistente
        }
    }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            persist(uri); settings.wallpaperUri = uri.toString(); settings.wallpaperType = "localImage"
        }
    }
    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            persist(uri); settings.wallpaperUri = uri.toString(); settings.wallpaperType = "localVideo"
        }
    }

    SectionTitle("IMÁGENES PREDETERMINADAS", palette)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (i in 0 until 10) {
            AssetThumb(Wallpapers.imageThumb(i), settings.wallpaperType == "image" && settings.wallpaperIndex == i, palette, false, Wallpapers.imageNames[i]) {
                settings.wallpaperType = "image"; settings.wallpaperIndex = i
            }
        }
    }

    SectionTitle("VIDEOS PREDETERMINADOS", palette)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (i in 0 until 10) {
            AssetThumb(Wallpapers.videoThumb(i), settings.wallpaperType == "video" && settings.wallpaperIndex == i, palette, true, Wallpapers.videoNames[i]) {
                settings.wallpaperType = "video"; settings.wallpaperIndex = i
            }
        }
    }

    SectionTitle("DE TU GALERÍA", palette)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        NeonButton("Elegir imagen", palette) { pickImage.launch(arrayOf("image/*")) }
        NeonButton("Elegir video", palette) { pickVideo.launch(arrayOf("video/*")) }
        NeonButton("Quitar fondo", palette, filled = false) { settings.wallpaperType = "none" }
    }
    val current = when (settings.wallpaperType) {
        "localImage" -> "Usando una imagen de tu galería"
        "localVideo" -> "Usando un video de tu galería (en bucle y sin sonido)"
        "video" -> "Usando el video predeterminado: ${Wallpapers.videoNames[settings.wallpaperIndex.coerceIn(0, 9)]}"
        "image" -> "Usando la imagen predeterminada: ${Wallpapers.imageNames[settings.wallpaperIndex.coerceIn(0, 9)]}"
        else -> "Sin fondo"
    }
    Hint(current, palette)

    SectionTitle("AJUSTES DEL FONDO", palette)
    SettingSlider("Oscurecer fondo", settings.dimLevel, 0f..0.8f, palette, "${(settings.dimLevel * 100).toInt()}%") { settings.dimLevel = it }
    SettingSwitch("Ahorro de batería con video", "Pausa el video cuando abres otra app o se apaga la pantalla", settings.videoBatterySaver, palette) { settings.videoBatterySaver = it }
}

// ------------------------------------------------------------------ Pantalla principal

@Composable
private fun ScreenSection(settings: LauncherSettings, palette: NeonPalette, onSetDefault: () -> Unit) {
    SettingSwitch("Permitir la rotación de la pantalla principal", "Al girar el teléfono", settings.allowRotation, palette) { settings.allowRotation = it }
    SettingSwitch("Mostrar reloj", null, settings.showClock, palette) { settings.showClock = it }
    SettingSwitch("Reloj de 24 horas", null, settings.clock24h, palette) { settings.clock24h = it }
    SettingSwitch("Mostrar barra de búsqueda", null, settings.showSearchBar, palette) { settings.showSearchBar = it }
    SettingSwitch("Mostrar dock", "Barra inferior con tus apps favoritas", settings.showDock, palette) { settings.showDock = it }
    SectionTitle("DOCK", palette)
    Chips(listOf("fixed" to "Fijo (logo al centro)", "scroll" to "Deslizable"), settings.dockMode, palette) { settings.dockMode = it }
    if (settings.dockMode == "fixed") {
        Text("Apps visibles en el dock", color = palette.theme.text, fontSize = 16.sp, modifier = Modifier.padding(start = 4.dp, top = 6.dp))
        Chips((2..6).map { it.toString() to "$it" }, settings.dockCount.toString(), palette) { settings.dockCount = it.toInt() }
        Hint("Con el modo fijo el dock muestra hasta ${settings.dockCount} apps o carpetas y el logo del cajón en el centro.", palette)
    } else {
        Hint("Con el modo deslizable puedes agregar muchas apps y moverte a izquierda y derecha; el logo queda fijo al final.", palette)
    }
    Spacer(Modifier.height(14.dp))
    NeonButton("Establecer como launcher predeterminado", palette, onClick = onSetDefault)
    Hint("Las columnas y el tamaño de los íconos se ajustan solos al tamaño de tu pantalla (celular o tablet, vertical u horizontal).", palette)
}

// ------------------------------------------------------------------ Cajón

@Composable
private fun DrawerSection(settings: LauncherSettings, palette: NeonPalette) {
    SectionTitle("ESTILO", palette)
    Chips(listOf("grid" to "Cuadrícula", "list" to "Lista"), settings.drawerStyle, palette) { settings.drawerStyle = it }
    SectionTitle("ORDEN", palette)
    Chips(listOf("az" to "A - Z (con letras laterales)", "za" to "Z - A"), settings.sortOrder, palette) { settings.sortOrder = it }
    SectionTitle("COLUMNAS (CUADRÍCULA)", palette)
    Chips(
        listOf(0 to "Automático").map { it.first.toString() to it.second } + (3..6).map { it.toString() to "$it" },
        settings.gridColumns.toString(), palette
    ) { settings.gridColumns = it.toInt() }
    Hint("En Automático se calcula según el ancho de tu pantalla para que nada se corte.", palette)
}

// ------------------------------------------------------------------ Mostrar / ocultar apps

@Composable
private fun AppsSection(settings: LauncherSettings, repo: AppRepository, palette: NeonPalette) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var showPinSet by remember { mutableStateOf(false) }
    val hidden = settings.hiddenApps

    if (showPinSet) {
        PinDialog(palette, "Crea tu PIN", confirmNew = true, expectedHash = "", onDismiss = { showPinSet = false }) { h ->
            settings.pinHash = h; settings.hiddenProtection = "pin"; showPinSet = false
        }
    }

    SectionTitle("TODAS A LA VEZ", palette)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        NeonButton("Ocultar todas", palette) { settings.hiddenApps = repo.apps.map { it.key }.toSet() }
        NeonButton("Mostrar todas", palette, filled = false) { settings.hiddenApps = emptySet() }
    }
    Hint("${hidden.count { k -> repo.apps.any { it.key == k } }} apps ocultas de ${repo.apps.size}. También puedes mantener presionada una app y elegir Ocultar.", palette)

    SectionTitle("PROTEGER APPS OCULTAS", palette)
    val options = buildList {
        add("none" to "Sin protección")
        add("pin" to "PIN")
        if (Utils.biometricAvailable(ctx)) add("biometric" to "Huella / rostro")
    }
    Chips(options, settings.hiddenProtection, palette) {
        when {
            it == "pin" && settings.pinHash.isEmpty() -> showPinSet = true
            else -> settings.hiddenProtection = it
        }
    }
    if (settings.hiddenProtection == "pin") {
        NeonButton("Cambiar PIN", palette, filled = false) { showPinSet = true }
    }
    Hint("Las apps ocultas se ven en el cajón, tocando el ícono del ojo (se pedirá tu PIN o huella si lo activas).", palette)

    SectionTitle("INDIVIDUALMENTE", palette)
    NeonTextField(query, { query = it }, palette, "Buscar app", Modifier.fillMaxWidth())
    Spacer(Modifier.height(8.dp))
    val q = normalizeText(query.trim())
    val list = repo.apps.filter { q.isEmpty() || it.sortKey.contains(q) }.sortedBy { it.sortKey }
    list.forEach { app -> AppToggleRow(app, repo, settings, palette) }
}

@Composable
private fun AppToggleRow(app: AppEntry, repo: AppRepository, settings: LauncherSettings, palette: NeonPalette) {
    val isHidden = app.key in settings.hiddenApps
    val icon by produceState<Pair<ImageBitmap, Boolean>?>(repo.cachedIcon(app), app.key) {
        value = repo.cachedIcon(app) ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { repo.loadIcon(app) }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { settings.hiddenApps = if (isHidden) settings.hiddenApps - app.key else settings.hiddenApps + app.key }
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon?.first?.let { Image(it, null, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp))) }
        Spacer(Modifier.width(14.dp))
        Text(app.label, color = palette.theme.text, fontSize = 16.sp, maxLines = 1, modifier = Modifier.weight(1f))
        Switch(
            checked = !isHidden,
            onCheckedChange = { vis -> settings.hiddenApps = if (vis) settings.hiddenApps - app.key else settings.hiddenApps + app.key },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.Black, checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.theme.textDim, uncheckedTrackColor = palette.theme.surface,
                uncheckedBorderColor = palette.theme.textDim
            )
        )
    }
}

// ------------------------------------------------------------------ Gestos

@Composable
private fun GesturesSection(settings: LauncherSettings, palette: NeonPalette) {
    val ctx = LocalContext.current
    var adminActive by remember { mutableStateOf(Utils.isLockAdminActive(ctx)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) adminActive = Utils.isLockAdminActive(ctx)
        }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    SettingSwitch("Doble toque para bloquear", "Toca dos veces un espacio vacío del inicio", settings.gestureDoubleTapLock, palette) { settings.gestureDoubleTapLock = it }
    SettingSwitch("Deslizar hacia abajo", "Abre el panel de notificaciones (en el inicio)", settings.gestureSwipeDown, palette) { settings.gestureSwipeDown = it }
    Spacer(Modifier.height(10.dp))
    Text(
        if (adminActive) "Bloqueo de pantalla: ACTIVO" else "Bloqueo de pantalla: sin activar",
        color = if (adminActive) palette.accent else palette.theme.textDim, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
    Spacer(Modifier.height(8.dp))
    if (adminActive) {
        NeonButton("Desactivar bloqueo con doble toque", palette, filled = false) {
            Utils.removeLockAdmin(ctx); adminActive = Utils.isLockAdminActive(ctx)
        }
    } else {
        NeonButton("Activar bloqueo con doble toque", palette) { Utils.requestLockAdmin(ctx) }
    }
    Hint("Usa el \"administrador de dispositivo\" de Android con UNA sola función: bloquear la pantalla. No puede borrar datos ni leer tu teléfono, y no usa accesibilidad. Si algún día quieres desinstalar el launcher, primero toca Desactivar.", palette)
    Hint("Desliza hacia arriba en el inicio para abrir el cajón y hacia abajo (dentro del cajón) para cerrarlo. Mantén presionado un espacio vacío para abrir estos Ajustes.", palette)
    Hint("El gesto de notificaciones usa un permiso normal de Android; en algunos teléfonos el sistema puede bloquearlo. Si no abre el panel, desliza desde la barra de estado.", palette)
}

// ------------------------------------------------------------------ Respaldo

@Composable
private fun BackupSection(palette: NeonPalette, onRecreate: () -> Unit) {
    val ctx = LocalContext.current
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(Backup.export(ctx).toByteArray()) }
                Utils.toast(ctx, "Respaldo guardado")
            } catch (e: Exception) {
                Utils.toast(ctx, "No se pudo guardar el respaldo")
            }
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val txt = ctx.contentResolver.openInputStream(uri)?.use { String(it.readBytes()) } ?: ""
                if (Backup.import(ctx, txt)) {
                    Utils.toast(ctx, "Ajustes restaurados")
                    onRecreate()
                } else Utils.toast(ctx, "Ese archivo no es un respaldo válido")
            } catch (e: Exception) {
                Utils.toast(ctx, "No se pudo leer el respaldo")
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    NeonButton("Guardar respaldo", palette) { export.launch("shenlong-launcher-respaldo.json") }
    Spacer(Modifier.height(10.dp))
    NeonButton("Restaurar respaldo", palette, filled = false) { import.launch(arrayOf("application/json", "text/plain", "*/*")) }
    Hint("Incluye tema, colores, fondos predeterminados, dock, carpetas y apps ocultas. El PIN y los fondos de tu galería no se guardan.", palette)
}

// ------------------------------------------------------------------ Donación

@Composable
private fun DonationSection(palette: NeonPalette) {
    val ctx = LocalContext.current
    val cfg = LocalConfiguration.current
    val landscape = cfg.screenWidthDp > cfg.screenHeightDp
    val shape = RoundedCornerShape(22.dp)

    @Composable
    fun Cards(mod: Modifier) {
        Column(mod) {
            CopyCard("Número de cuenta (Nu de Débito)", Utils.DONATION_ACCOUNT_SHOWN, palette) {
                Utils.copyToClipboard(ctx, "Número de cuenta", Utils.DONATION_ACCOUNT)
            }
            Spacer(Modifier.height(10.dp))
            CopyCard("SPEI (CLABE)", Utils.DONATION_SPEI, palette) {
                Utils.copyToClipboard(ctx, "CLABE SPEI", Utils.DONATION_SPEI)
            }
            Hint("¡Gracias por tu apoyo! Cualquier aporte, por pequeño que sea, ayuda muchísimo.", palette)
        }
    }

    Spacer(Modifier.height(8.dp))
    if (landscape) {
        // Horizontal: imagen a la izquierda y botones de copiar a la derecha, todo visible sin buscar el scroll
        val imgH = (cfg.screenHeightDp - 100).coerceAtLeast(180).dp
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Image(
                painter = painterResource(R.drawable.donacion),
                contentDescription = "Donación",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .height(imgH)
                    .aspectRatio(1024f / 1536f)
                    .clip(shape)
                    .border(2.dp, palette.brush, shape)
            )
            Spacer(Modifier.width(16.dp))
            Cards(Modifier.weight(1f))
        }
    } else {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Image(
                painter = painterResource(R.drawable.donacion),
                contentDescription = "Donación",
                contentScale = ContentScale.FillWidth,
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .clip(shape)
                    .border(2.dp, palette.brush, shape)
            )
        }
        Spacer(Modifier.height(16.dp))
        Cards(Modifier.fillMaxWidth())
    }
}

@Composable
private fun CopyCard(label: String, value: String, palette: NeonPalette, onCopy: () -> Unit) {
    NeonCard(palette, modifier = Modifier.fillMaxWidth(), corner = 18.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, color = palette.theme.textDim, fontSize = 13.sp)
                Text(value, color = palette.theme.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.brush)
                    .clickable(onClick = onCopy),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Default.ContentCopy, "Copiar", tint = Color.Black) }
        }
    }
}

// ------------------------------------------------------------------ Acerca de

@Composable
private fun AboutSection(palette: NeonPalette, onSetDefault: () -> Unit) {
    Spacer(Modifier.height(10.dp))
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = "Shenlong Movil Launcher",
            modifier = Modifier.size(180.dp).clip(RoundedCornerShape(36.dp)).border(2.dp, palette.brush, RoundedCornerShape(36.dp))
        )
    }
    Spacer(Modifier.height(14.dp))
    Text("Shenlong Movil Launcher", color = palette.theme.text, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    Text("Versión 1.2.3", color = palette.accent, fontSize = 14.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
    Spacer(Modifier.height(14.dp))
    Hint("Un launcher moderno con estilo neón para celulares y tablets: cajón de apps, temas, multicolor, fondos con imagen y video, apps ocultas, carpetas y gestos.", palette)
    Spacer(Modifier.height(10.dp))
    NeonButton("Establecer como launcher predeterminado", palette, onClick = onSetDefault)
}

@Suppress("unused")
private fun keepContext(c: Context) = c
