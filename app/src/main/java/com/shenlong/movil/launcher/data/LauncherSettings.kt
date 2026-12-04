package com.shenlong.movil.launcher.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/**
 * Preferencia persistente y observable por Compose.
 * Cada cambio se guarda en SharedPreferences y refresca la interfaz.
 */
class Pref<T : Any>(
    private val prefs: SharedPreferences,
    private val key: String,
    private val default: T
) : ReadWriteProperty<Any?, T> {

    private val state: MutableState<T> = mutableStateOf(read())

    @Suppress("UNCHECKED_CAST")
    private fun read(): T = when (default) {
        is Boolean -> prefs.getBoolean(key, default) as T
        is Int -> prefs.getInt(key, default) as T
        is Float -> prefs.getFloat(key, default) as T
        is String -> (prefs.getString(key, default) ?: default) as T
        is Set<*> -> (prefs.getStringSet(key, default as Set<String>)?.toSet() ?: default) as T
        else -> default
    }

    override fun getValue(thisRef: Any?, property: KProperty<*>): T = state.value

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        state.value = value
        val e = prefs.edit()
        when (value) {
            is Boolean -> e.putBoolean(key, value)
            is Int -> e.putInt(key, value)
            is Float -> e.putFloat(key, value)
            is String -> e.putString(key, value)
            is Set<*> -> e.putStringSet(key, value.map { it.toString() }.toSet())
        }
        e.apply()
    }
}

class LauncherSettings(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val isTablet: Boolean = context.resources.configuration.smallestScreenWidthDp >= 600

    private fun <T : Any> p(key: String, default: T): Pref<T> = Pref(prefs, key, default)

    // ---- Apariencia ----
    var themeId: String by p("theme", "shenlong")
    var accentId: String by p("accent", "multi")          // theme, cyan, magenta, green, purple, orange, multi
    var multiSpeed: Float by p("multi_speed", 1f)
    var glow: Float by p("glow", 0.8f)
    var iconScale: Float by p("icon_scale", 1f)
    var iconShape: String by p("icon_shape", "squircle")   // circle, squircle, rounded, square
    var showLabels: Boolean by p("show_labels", true)
    var iconPack: String by p("icon_pack", "")
    var uiStyle: String by p("ui_style", "neon")           // neon, glass, flat

    // ---- Cajón de apps ----
    var drawerStyle: String by p("drawer_style", "grid")   // grid, list
    var sortOrder: String by p("sort_order", "az")         // az, za
    var gridColumns: Int by p("grid_columns", 0)           // 0 = automático

    // ---- Pantalla principal ----
    var allowRotation: Boolean by p("allow_rotation", isTablet)
    var showClock: Boolean by p("show_clock", true)
    var clock24h: Boolean by p("clock_24h", true)
    var showSearchBar: Boolean by p("show_search", true)
    var showDock: Boolean by p("show_dock", true)
    var dockMode: String by p("dock_mode", "fixed")        // fixed (logo al centro) / scroll (deslizable)
    var dockCount: Int by p("dock_count", 4)               // apps visibles en modo fijo

    // ---- Fondos ----
    var wallpaperType: String by p("wp_type", "image")     // none, image, video, localImage, localVideo
    var wallpaperIndex: Int by p("wp_index", 0)
    var wallpaperUri: String by p("wp_uri", "")
    var dimLevel: Float by p("wp_dim", 0.25f)
    var videoBatterySaver: Boolean by p("video_battery_saver", true)

    // ---- Apps ocultas ----
    var hiddenApps: Set<String> by p<Set<String>>("hidden_apps", emptySet())
    var hiddenProtection: String by p("hidden_protection", "none")   // none, pin, biometric
    var pinHash: String by p("pin_hash", "")

    // ---- Gestos ----
    var gestureDoubleTapLock: Boolean by p("gesture_lock", true)
    var gestureSwipeDown: Boolean by p("gesture_swipe_down", true)

    // ---- Otros ----
    var onboardingDone: Boolean by p("onboarding_done", false)

    /** Cuántos elementos caben en el dock según el modo. */
    val dockCapacity: Int
        get() = if (dockMode == "scroll") 30 else dockCount.coerceIn(2, 8)

    companion object {
        const val PREFS_NAME = "shenlong_settings"
    }
}
