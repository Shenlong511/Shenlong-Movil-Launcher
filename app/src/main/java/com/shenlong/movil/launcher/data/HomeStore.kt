package com.shenlong.movil.launcher.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject

sealed class HomeItem {
    data class App(val key: String) : HomeItem()
    data class Folder(val id: String) : HomeItem()
}

data class FolderData(val id: String, val name: String, val apps: List<String>)

/**
 * Guarda lo que el usuario acomoda en el inicio: dock, apps sueltas y carpetas.
 */
class HomeStore(context: Context) {

    private val prefs = context.getSharedPreferences("shenlong_home", Context.MODE_PRIVATE)

    val dock = mutableStateListOf<String>()
    val items = mutableStateListOf<HomeItem>()
    val folders = mutableStateListOf<FolderData>()

    init {
        load()
    }

    private fun load() {
        try {
            val d = JSONArray(prefs.getString("dock", "[]"))
            for (i in 0 until d.length()) dock.add(d.getString(i))

            val ja = JSONArray(prefs.getString("items", "[]"))
            for (i in 0 until ja.length()) {
                val s = ja.getString(i)
                if (s.startsWith("a:")) items.add(HomeItem.App(s.substring(2)))
                else if (s.startsWith("f:")) items.add(HomeItem.Folder(s.substring(2)))
            }

            val f = JSONArray(prefs.getString("folders", "[]"))
            for (i in 0 until f.length()) {
                val o = f.getJSONObject(i)
                val arr = o.getJSONArray("apps")
                val list = ArrayList<String>()
                for (j in 0 until arr.length()) list.add(arr.getString(j))
                folders.add(FolderData(o.getString("id"), o.getString("name"), list))
            }
        } catch (e: Exception) {
            // datos corruptos: empezamos limpio
        }
    }

    private fun save() {
        val d = JSONArray()
        dock.forEach { d.put(it) }

        val ja = JSONArray()
        items.forEach { item ->
            when (item) {
                is HomeItem.App -> ja.put("a:" + item.key)
                is HomeItem.Folder -> ja.put("f:" + item.id)
            }
        }

        val f = JSONArray()
        folders.forEach { fd ->
            val o = JSONObject()
            o.put("id", fd.id)
            o.put("name", fd.name)
            val arr = JSONArray()
            fd.apps.forEach { arr.put(it) }
            o.put("apps", arr)
            f.put(o)
        }

        prefs.edit()
            .putString("dock", d.toString())
            .putString("items", ja.toString())
            .putString("folders", f.toString())
            .apply()
    }

    // ---------------------------------------------------------------- Inicio

    fun isOnHome(key: String): Boolean = items.any { it is HomeItem.App && it.key == key }

    fun addToHome(key: String) {
        if (!isOnHome(key)) {
            items.add(HomeItem.App(key))
            save()
        }
    }

    fun removeFromHome(item: HomeItem) {
        items.remove(item)
        save()
    }

    // ---------------------------------------------------------------- Dock

    fun addToDock(key: String) {
        if (key !in dock && dock.size < MAX_DOCK) {
            dock.add(key)
            save()
        }
    }

    fun removeFromDock(key: String) {
        dock.remove(key)
        save()
    }

    // ---------------------------------------------------------------- Carpetas

    fun folderById(id: String): FolderData? = folders.firstOrNull { it.id == id }

    fun createFolder(name: String, firstKey: String): String {
        val id = System.currentTimeMillis().toString(36)
        folders.add(FolderData(id, name.ifBlank { "Carpeta" }, listOf(firstKey)))
        items.removeAll { it is HomeItem.App && it.key == firstKey }
        items.add(HomeItem.Folder(id))
        save()
        return id
    }

    fun addToFolder(id: String, key: String) {
        val idx = folders.indexOfFirst { it.id == id }
        if (idx >= 0 && key !in folders[idx].apps) {
            folders[idx] = folders[idx].copy(apps = folders[idx].apps + key)
            items.removeAll { it is HomeItem.App && it.key == key }
            save()
        }
    }

    fun removeFromFolder(id: String, key: String) {
        val idx = folders.indexOfFirst { it.id == id }
        if (idx < 0) return
        val remaining = folders[idx].apps - key
        if (remaining.isEmpty()) {
            deleteFolder(id)
        } else {
            folders[idx] = folders[idx].copy(apps = remaining)
        }
        if (!isOnHome(key)) items.add(HomeItem.App(key))
        save()
    }

    fun renameFolder(id: String, name: String) {
        val idx = folders.indexOfFirst { it.id == id }
        if (idx >= 0) {
            folders[idx] = folders[idx].copy(name = name)
            save()
        }
    }

    fun deleteFolder(id: String) {
        folders.removeAll { it.id == id }
        items.removeAll { it is HomeItem.Folder && it.id == id }
        save()
    }

    // ---------------------------------------------------------------- Primer inicio

    private var seeded: Boolean
        get() = prefs.getBoolean("seeded", false)
        set(v) {
            prefs.edit().putBoolean("seeded", v).apply()
        }

    /** La primera vez acomoda apps comunes en el dock y el inicio (solo si están instaladas). */
    fun seedIfNeeded(apps: List<AppEntry>) {
        if (seeded || apps.isEmpty()) return
        seeded = true
        val byPkg = apps.groupBy { it.packageName }

        fun pick(vararg pkgs: String): AppEntry? {
            for (p in pkgs) {
                val e = byPkg[p]?.firstOrNull()
                if (e != null) return e
            }
            return null
        }

        listOfNotNull(
            pick("com.google.android.dialer", "com.android.dialer", "com.samsung.android.dialer", "com.miui.contacts", "com.android.contacts"),
            pick("com.google.android.apps.messaging", "com.samsung.android.messaging", "com.android.mms"),
            pick("com.android.chrome", "com.sec.android.app.sbrowser", "org.mozilla.firefox", "com.microsoft.emmx"),
            pick("com.google.android.GoogleCamera", "com.android.camera", "com.android.camera2", "com.sec.android.app.camera")
        ).forEach { dock.add(it.key) }

        listOfNotNull(
            pick("com.android.vending"),
            pick("com.google.android.apps.photos", "com.sec.android.gallery3d", "com.miui.gallery"),
            pick("com.google.android.youtube"),
            pick("com.google.android.apps.maps"),
            pick("com.android.settings")
        ).forEach { items.add(HomeItem.App(it.key)) }

        save()
    }

    companion object {
        const val MAX_DOCK = 8
    }
}
