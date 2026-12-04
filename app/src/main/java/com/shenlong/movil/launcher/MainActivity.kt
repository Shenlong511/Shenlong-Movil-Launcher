package com.shenlong.movil.launcher

import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.platform.LocalLifecycleOwner
import com.shenlong.movil.launcher.data.AppEntry
import com.shenlong.movil.launcher.data.AppRepository
import com.shenlong.movil.launcher.data.HomeStore
import com.shenlong.movil.launcher.data.LauncherSettings
import com.shenlong.movil.launcher.ui.AppMenuDialog
import com.shenlong.movil.launcher.ui.DrawerScreen
import com.shenlong.movil.launcher.ui.FolderDialog
import com.shenlong.movil.launcher.ui.HomeScreen
import com.shenlong.movil.launcher.ui.NewFolderDialog
import com.shenlong.movil.launcher.ui.NeonButton
import com.shenlong.movil.launcher.ui.DialogCard
import com.shenlong.movil.launcher.ui.PinDialog
import com.shenlong.movil.launcher.ui.SettingsScreen
import com.shenlong.movil.launcher.ui.WallpaperLayer
import com.shenlong.movil.launcher.ui.rememberPalette
import com.shenlong.movil.launcher.util.Utils

class MainActivity : FragmentActivity() {

    private lateinit var settings: LauncherSettings
    private lateinit var repo: AppRepository
    private lateinit var store: HomeStore
    private val homeSignal = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        settings = LauncherSettings(this)
        repo = AppRepository(this, settings)
        store = HomeStore(this)
        repo.start()

        setContent {
            LauncherRoot(
                activity = this,
                settings = settings,
                repo = repo,
                store = store,
                homeSignal = homeSignal.intValue,
                onRecreate = { recreate() }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Al presionar el botón Inicio se cierran cajón, ajustes y menús.
        homeSignal.intValue = homeSignal.intValue + 1
    }

    override fun onDestroy() {
        repo.stop()
        super.onDestroy()
    }
}

@Composable
private fun LauncherRoot(
    activity: MainActivity,
    settings: LauncherSettings,
    repo: AppRepository,
    store: HomeStore,
    homeSignal: Int,
    onRecreate: () -> Unit
) {
    val ctx = LocalContext.current
    val palette = rememberPalette(settings)
    val apps = repo.apps
    val appMap = remember(apps) { apps.associateBy { it.key } }

    var drawerOpen by remember { mutableStateOf(false) }
    var focusSearch by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var menuApp by remember { mutableStateOf<AppEntry?>(null) }
    var newFolderFor by remember { mutableStateOf<AppEntry?>(null) }
    var openFolderId by remember { mutableStateOf<String?>(null) }
    var hiddenUnlocked by remember { mutableStateOf(false) }
    var pinPrompt by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showWelcome by remember { mutableStateOf(!settings.onboardingDone) }

    // Rotación de la pantalla principal (opción de Ajustes)
    LaunchedEffect(settings.allowRotation) {
        activity.requestedOrientation =
            if (settings.allowRotation) ActivityInfo.SCREEN_ORIENTATION_USER else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    // Primer inicio: acomoda apps comunes
    LaunchedEffect(apps) { store.seedIfNeeded(apps) }

    // Botón Inicio: cierra todo
    LaunchedEffect(homeSignal) {
        if (homeSignal > 0) {
            drawerOpen = false; settingsOpen = false; menuApp = null; openFolderId = null
        }
    }

    // Al salir del launcher, las apps ocultas vuelven a bloquearse
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_STOP) hiddenUnlocked = false }
        lifecycle.addObserver(obs)
        onDispose { lifecycle.removeObserver(obs) }
    }

    BackHandler(enabled = true) {
        when {
            menuApp != null -> menuApp = null
            openFolderId != null -> openFolderId = null
            settingsOpen -> Unit          // SettingsScreen maneja su propio "atrás"
            drawerOpen -> drawerOpen = false
            else -> Unit                  // un launcher no se cierra con "atrás"
        }
    }

    val scheme = if (palette.theme.dark) {
        darkColorScheme(primary = palette.accent, background = palette.theme.background, surface = palette.theme.surface)
    } else {
        lightColorScheme(primary = palette.accent, background = palette.theme.background, surface = palette.theme.surface)
    }

    fun requestUnlock(onOk: () -> Unit) {
        when (settings.hiddenProtection) {
            "pin" -> if (settings.pinHash.isEmpty()) {
                hiddenUnlocked = true; onOk()
            } else {
                pinPrompt = { hiddenUnlocked = true; onOk() }
            }
            "biometric" -> if (Utils.biometricAvailable(ctx)) {
                Utils.authenticate(activity, "Apps ocultas") { hiddenUnlocked = true; onOk() }
            } else {
                hiddenUnlocked = true; onOk()
            }
            else -> {
                hiddenUnlocked = true; onOk()
            }
        }
    }

    MaterialTheme(colorScheme = scheme) {
        Box(Modifier.fillMaxSize()) {
            WallpaperLayer(settings, videoActive = true)

            HomeScreen(
                settings = settings,
                repo = repo,
                store = store,
                palette = palette,
                appMap = appMap,
                onOpenDrawer = { focus -> focusSearch = focus; drawerOpen = true },
                onOpenSettings = { settingsOpen = true },
                onAppMenu = { menuApp = it },
                onOpenFolder = { openFolderId = it }
            )

            AnimatedVisibility(
                visible = drawerOpen,
                enter = slideInVertically { it / 3 } + fadeIn(),
                exit = slideOutVertically { it / 3 } + fadeOut()
            ) {
                DrawerScreen(
                    settings = settings,
                    repo = repo,
                    palette = palette,
                    focusSearch = focusSearch,
                    hiddenUnlocked = hiddenUnlocked,
                    onRequestUnlock = { ok -> requestUnlock(ok) },
                    onLockHidden = { hiddenUnlocked = false },
                    onClose = { drawerOpen = false; hiddenUnlocked = false },
                    onAppMenu = { menuApp = it }
                )
            }

            AnimatedVisibility(
                visible = settingsOpen,
                enter = fadeIn() + slideInVertically { it / 6 },
                exit = fadeOut() + slideOutVertically { it / 6 }
            ) {
                SettingsScreen(
                    settings = settings,
                    repo = repo,
                    palette = palette,
                    onClose = { settingsOpen = false },
                    onSetDefault = { Utils.requestDefaultLauncher(activity) },
                    onRecreate = onRecreate
                )
            }

            // ---- Diálogos ----
            menuApp?.let { app ->
                AppMenuDialog(
                    app = app, ctx = ctx, settings = settings, store = store, palette = palette,
                    onDismiss = { menuApp = null },
                    onNewFolder = { newFolderFor = it }
                )
            }
            newFolderFor?.let { app ->
                NewFolderDialog(palette, { newFolderFor = null }) { name, inDock ->
                    val ok = store.createFolder(name, app.key, inDock, settings.dockCapacity)
                    if (!ok) Utils.toast(ctx, "El dock está lleno; la carpeta se creó en el inicio")
                    newFolderFor = null
                }
            }
            openFolderId?.let { id ->
                val folder = store.folderById(id)
                if (folder == null) openFolderId = null
                else FolderDialog(
                    folder = folder, apps = appMap, repo = repo, settings = settings, store = store,
                    palette = palette, ctx = ctx,
                    onDismiss = { openFolderId = null },
                    onLongApp = { menuApp = it }
                )
            }
            pinPrompt?.let { done ->
                PinDialog(palette, "PIN de apps ocultas", confirmNew = false, expectedHash = settings.pinHash,
                    onDismiss = { pinPrompt = null }) { pinPrompt = null; done() }
            }
            if (showWelcome) {
                WelcomeDialog(
                    palette = palette,
                    isDefault = Utils.isDefaultLauncher(ctx),
                    onSetDefault = { Utils.requestDefaultLauncher(activity) },
                    onDismiss = { settings.onboardingDone = true; showWelcome = false }
                )
            }
        }
    }
}

@Composable
private fun WelcomeDialog(
    palette: com.shenlong.movil.launcher.ui.NeonPalette,
    isDefault: Boolean,
    onSetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        DialogCard(palette) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Image(
                    painter = painterResource(R.drawable.logo),
                    contentDescription = null,
                    modifier = Modifier
                        .size(120.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .border(2.dp, palette.brush, RoundedCornerShape(26.dp))
                )
                Spacer(Modifier.height(14.dp))
                Text("¡Bienvenido!", color = palette.accent, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Shenlong Movil Launcher está listo.\n\n" +
                        "• Desliza hacia arriba para abrir el cajón de apps.\n" +
                        "• Mantén presionado un espacio vacío para abrir Ajustes.\n" +
                        "• Mantén presionada una app para ocultarla, moverla al dock o crear carpetas.\n" +
                        "• En el inicio, mantén presionada una app y arrástrala: a otra celda para moverla, sobre otra app para crear una carpeta, o al dock para fijarla.",
                    color = palette.theme.text, fontSize = 14.sp, textAlign = TextAlign.Start
                )
                Spacer(Modifier.height(16.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!isDefault) NeonButton("Establecer como predeterminado", palette, onClick = onSetDefault)
                    NeonButton("Empezar", palette, filled = isDefault, onClick = onDismiss)
                }
            }
        }
    }
}
