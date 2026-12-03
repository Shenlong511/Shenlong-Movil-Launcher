package com.shenlong.movil.launcher.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Respaldo y restauración de ajustes (archivo .json). */
object Backup {

    private val files = listOf(LauncherSettings.PREFS_NAME, "shenlong_home")

    // Datos sensibles o ligados al equipo que no se exportan.
    private val skipKeys = setOf("pin_hash", "hidden_protection", "onboarding_done", "wp_uri")

    fun export(ctx: Context): String {
        val root = JSONObject()
        root.put("app", "shenlong-launcher")
        root.put("version", 1)
        for (f in files) {
            val sp = ctx.getSharedPreferences(f, Context.MODE_PRIVATE)
            val o = JSONObject()
            for ((k, v) in sp.all) {
                if (k in skipKeys) continue
                val e = JSONObject()
                when (v) {
                    is Boolean -> {
                        e.put("t", "b"); e.put("v", v)
                    }
                    is Int -> {
                        e.put("t", "i"); e.put("v", v)
                    }
                    is Float -> {
                        e.put("t", "f"); e.put("v", v.toDouble())
                    }
                    is String -> {
                        e.put("t", "s"); e.put("v", v)
                    }
                    is Set<*> -> {
                        val arr = JSONArray()
                        v.forEach { arr.put(it.toString()) }
                        e.put("t", "a"); e.put("v", arr)
                    }
                    else -> continue
                }
                o.put(k, e)
            }
            root.put(f, o)
        }
        return root.toString(2)
    }

    fun import(ctx: Context, json: String): Boolean {
        var ok = false
        try {
            val root = JSONObject(json)
            if (root.optString("app") == "shenlong-launcher") {
                for (f in files) {
                    val o = root.optJSONObject(f) ?: continue
                    val ed = ctx.getSharedPreferences(f, Context.MODE_PRIVATE).edit()
                    val keys = o.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        if (k in skipKeys) continue
                        val e = o.getJSONObject(k)
                        when (e.getString("t")) {
                            "b" -> ed.putBoolean(k, e.getBoolean("v"))
                            "i" -> ed.putInt(k, e.getInt("v"))
                            "f" -> ed.putFloat(k, e.getDouble("v").toFloat())
                            "s" -> ed.putString(k, e.getString("v"))
                            "a" -> {
                                val arr = e.getJSONArray("v")
                                val set = HashSet<String>()
                                for (i in 0 until arr.length()) set.add(arr.getString(i))
                                ed.putStringSet(k, set)
                            }
                        }
                    }
                    ed.apply()
                }
                ok = true
            }
        } catch (e: Exception) {
            ok = false
        }
        return ok
    }
}
