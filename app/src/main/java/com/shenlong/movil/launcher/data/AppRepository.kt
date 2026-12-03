package com.shenlong.movil.launcher.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.UserHandle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** Una app lanzable del teléfono. */
data class AppEntry(
    val key: String,              // ComponentName.flattenToString()
    val label: String,
    val component: ComponentName,
    val sortKey: String           // etiqueta normalizada (sin acentos, minúsculas)
) {
    val packageName: String get() = component.packageName
}

private val diacritics = Regex("\\p{M}+")

fun normalizeText(s: String): String =
    diacritics.replace(Normalizer.normalize(s, Normalizer.Form.NFD), "").lowercase(Locale.ROOT)

/** Letra de la sección del índice lateral (A-Z o #). */
fun sectionOf(sortKey: String): Char {
    val c = sortKey.firstOrNull()?.uppercaseChar() ?: '#'
    return if (c in 'A'..'Z') c else '#'
}

class IconPackInfo(val packageName: String, val label: String)

class AppRepository(
    private val context: Context,
    private val settings: LauncherSettings
) {
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val pm = context.packageManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    var apps: List<AppEntry> by mutableStateOf(emptyList())
        private set

    /** Sube cada vez que cambia el pack de iconos para refrescar los íconos en pantalla. */
    var iconVersion: Int by mutableIntStateOf(0)
        private set

    private val iconCache = ConcurrentHashMap<String, Pair<ImageBitmap, Boolean>>()
    private var packMap: Map<String, String>? = null
    private var packRes: Resources? = null
    private var packName: String = ""

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) = refresh()
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = refresh()
        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            iconCache.keys.removeAll { it.startsWith("$packageName/") }
            refresh()
        }

        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = refresh()
        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = refresh()
    }

    fun start() {
        launcherApps.registerCallback(callback)
        refresh()
    }

    fun stop() {
        launcherApps.unregisterCallback(callback)
    }

    fun refresh() {
        scope.launch {
            val list = loadApps()
            withContext(Dispatchers.Main) { apps = list }
        }
    }

    private fun loadApps(): List<AppEntry> {
        val own = context.packageName
        return try {
            launcherApps.getActivityList(null, Process.myUserHandle())
                .filter { it.componentName.packageName != own }
                .map { info ->
                    val label = info.label?.toString() ?: info.componentName.packageName
                    AppEntry(
                        key = info.componentName.flattenToString(),
                        label = label,
                        component = info.componentName,
                        sortKey = normalizeText(label)
                    )
                }
                .distinctBy { it.key }
        } catch (e: Exception) {
            emptyList()
        }
    }

    // ------------------------------------------------------------------ Íconos

    fun cachedIcon(entry: AppEntry): Pair<ImageBitmap, Boolean>? = iconCache[entry.key]

    /** Devuelve el ícono y si viene de un pack de iconos (true) o del sistema (false). */
    fun loadIcon(entry: AppEntry): Pair<ImageBitmap, Boolean> {
        iconCache[entry.key]?.let { return it }
        val result = try {
            render(entry)
        } catch (e: Throwable) {
            val bmp = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
            Canvas(bmp).drawColor(0xFF2A2250.toInt())
            Pair(bmp.asImageBitmap(), false)
        }
        iconCache[entry.key] = result
        return result
    }

    private fun render(entry: AppEntry): Pair<ImageBitmap, Boolean> {
        ensurePack()
        val fromPack = packDrawableFor(entry)
        if (fromPack != null) {
            return Pair(drawableToBitmap(fromPack, ICON_SIZE).asImageBitmap(), true)
        }
        val info = launcherApps.getActivityList(entry.packageName, Process.myUserHandle())
            .firstOrNull { it.componentName == entry.component }
        val d: Drawable = info?.getIcon(0) ?: pm.getApplicationIcon(entry.packageName)

        val bmp = Bitmap.createBitmap(ICON_SIZE, ICON_SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        if (d is AdaptiveIconDrawable) {
            // Dibujamos las capas completas para poder aplicar nuestra propia forma de ícono.
            val q = ICON_SIZE / 4
            d.background?.let {
                it.setBounds(-q, -q, ICON_SIZE + q, ICON_SIZE + q)
                it.draw(canvas)
            }
            d.foreground?.let {
                it.setBounds(-q, -q, ICON_SIZE + q, ICON_SIZE + q)
                it.draw(canvas)
            }
        } else {
            canvas.drawColor(0xFF1B1730.toInt())
            val inset = (ICON_SIZE * 0.14f).toInt()
            d.setBounds(inset, inset, ICON_SIZE - inset, ICON_SIZE - inset)
            d.draw(canvas)
        }
        return Pair(bmp.asImageBitmap(), false)
    }

    private fun drawableToBitmap(d: Drawable, size: Int): Bitmap {
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        d.setBounds(0, 0, size, size)
        d.draw(c)
        return b
    }

    // ------------------------------------------------------------------ Packs de iconos

    /** Llamar al cambiar el pack de iconos. */
    fun onIconPackChanged() {
        iconCache.clear()
        iconVersion += 1
    }

    @Suppress("DEPRECATION")
    fun listIconPacks(): List<IconPackInfo> {
        val out = LinkedHashMap<String, String>()
        for (action in listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME")) {
            try {
                pm.queryIntentActivities(Intent(action), 0).forEach {
                    out[it.activityInfo.packageName] = it.loadLabel(pm).toString()
                }
            } catch (e: Exception) {
                // ignorar
            }
        }
        return out.map { IconPackInfo(it.key, it.value) }
    }

    @Synchronized
    private fun ensurePack() {
        val wanted = settings.iconPack
        if (wanted == packName) return
        packName = wanted
        packMap = null
        packRes = null
        if (wanted.isBlank()) return
        try {
            val res = pm.getResourcesForApplication(wanted)
            val map = HashMap<String, String>()
            var parser: XmlPullParser? = null
            val xmlId = res.getIdentifier("appfilter", "xml", wanted)
            if (xmlId != 0) {
                parser = res.getXml(xmlId)
            } else {
                try {
                    val p = XmlPullParserFactory.newInstance().newPullParser()
                    p.setInput(res.assets.open("appfilter.xml"), null)
                    parser = p
                } catch (e: Exception) {
                    parser = null
                }
            }
            if (parser != null) {
                var ev = parser.eventType
                while (ev != XmlPullParser.END_DOCUMENT) {
                    if (ev == XmlPullParser.START_TAG && parser.name == "item") {
                        val comp = parser.getAttributeValue(null, "component")
                        val dr = parser.getAttributeValue(null, "drawable")
                        if (comp != null && dr != null && comp.startsWith("ComponentInfo{")) {
                            val inner = comp.removePrefix("ComponentInfo{").removeSuffix("}")
                            val cn = ComponentName.unflattenFromString(inner)
                            if (cn != null) map[cn.flattenToString()] = dr
                        }
                    }
                    ev = parser.next()
                }
            }
            packRes = res
            packMap = map
        } catch (e: Exception) {
            packMap = null
            packRes = null
        }
    }

    private fun packDrawableFor(entry: AppEntry): Drawable? {
        val map = packMap ?: return null
        val res = packRes ?: return null
        val name = map[entry.key] ?: return null
        val id = res.getIdentifier(name, "drawable", packName)
        if (id == 0) return null
        return try {
            res.getDrawable(id, null)
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        private const val ICON_SIZE = 192
    }
}
