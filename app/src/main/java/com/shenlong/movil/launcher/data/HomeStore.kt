package com.shenlong.movil.launcher.data

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject

/** Elemento del inicio con su posición en la cuadrícula (col/row = -1: sin posición, se acomoda solo). */
sealed class HomeItem {
    abstract val col: Int
    abstract val row: Int

    data class App(val key: String, override val col: Int = -1, override val row: Int = -1) : HomeItem()
    data class Folder(val id: String, override val col: Int = -1, override val row: Int = -1) : HomeItem()
}

val HomeItem.itemKey: String
    get() = when (this) {
        is HomeItem.App -> "a:$key"
        is HomeItem.Folder -> "f:$id"
    }

fun HomeItem.withPos(c: Int, r: Int): HomeItem = when (this) {
    is HomeItem.App -> copy(col = c, row = r)
    is HomeItem.Folder -> copy(col = c, row = r)
}

data class FolderData(val id: String, val name: String, val apps: List<String>)

/** Reparte los elementos en la cuadrícula respetando las posiciones guardadas. */
fun autoPlace(items: List<HomeItem>, cols: Int, rows: Int): Map<String, Pair<Int, Int>> {
    val result = LinkedHashMap<String, Pair<Int, Int>>()
    val taken = HashSet<Int>()
    val total = cols * rows
    items.forEach {
        if (it.col in 0 until cols && it.row in 0 until rows && taken.add(it.row * cols + it.col)) {
            result[it.itemKey] = it.col to it.row
        }
    }
    var cursor = 0
    items.forEach {
        if (it.itemKey !in result) {
            while (cursor < total && cursor in taken) cursor++
            if (cursor < total) {
                taken.add(cursor)
                result[it.itemKey] = (cursor % cols) to (cursor / cols)
            }
        }
    }
    return result
}

/**
 * Guarda lo que el usuario acomoda: dock, apps sueltas (con posición) y carpetas.
 * En el dock, una app es su clave y una carpeta es "f:<id>".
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
                val parts = ja.getString(i).split("|")
                val head = parts[0]
                val c = parts.getOrNull(1)?.toIntOrNull() ?: -1
                val r = parts.getOrNull(2)?.toIntOrNull() ?: -1
                if (head.startsWith("a:")) items.add(HomeItem.App(head.substring(2), c, r))
                else if (head.startsWith("f:")) items.add(HomeItem.Folder(head.substring(2), c, r))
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
        items.forEach { ja.put("${it.itemKey}|${it.col}|${it.row}") }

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

    fun removeAppFromHome(key: String) {
        items.removeAll { it is HomeItem.App && it.key == key }
        save()
    }

    /**
     * Mueve un elemento a otra celda. Si la celda está ocupada, ambos se intercambian.
     * [effective] son las posiciones realmente mostradas (así nada salta de lugar).
     */
    fun commitMove(effective: Map<String, Pair<Int, Int>>, movingKey: String, newCol: Int, newRow: Int) {
        val old = effective[movingKey]
        val other = effective.entries.firstOrNull { it.key != movingKey && it.value == (newCol to newRow) }?.key
        for (i in items.indices) {
            val it = items[i]
            val k = it.itemKey
            val pos = effective[k] ?: continue
            items[i] = when {
                k == movingKey -> it.withPos(newCol, newRow)
                k == other && old != null -> it.withPos(old.first, old.second)
                else -> it.withPos(pos.first, pos.second)
            }
        }
        save()
    }

    /** Fija las posiciones mostradas para que, al quitar o agrupar, nada salte de lugar. */
    fun freeze(effective: Map<String, Pair<Int, Int>>) {
        for (i in items.indices) {
            val pos = effective[items[i].itemKey] ?: continue
            items[i] = items[i].withPos(pos.first, pos.second)
        }
    }

    /** Arrastrar una app sobre otra: crea una carpeta con las dos en la celda de la app de destino. */
    fun createFolderFromTwo(movingKey: String, targetKey: String, col: Int, row: Int) {
        val id = System.currentTimeMillis().toString(36)
        folders.add(FolderData(id, "Carpeta", listOf(targetKey, movingKey)))
        items.removeAll { it is HomeItem.App && (it.key == movingKey || it.key == targetKey) }
        dock.remove(movingKey)
        dock.remove(targetKey)
        items.add(HomeItem.Folder(id, col, row))
        save()
    }

    // ---------------------------------------------------------------- Dock

    /** @return false si el dock está lleno. */
    fun addToDock(entry: String, capacity: Int): Boolean {
        if (entry in dock) return true
        if (dock.size >= capacity) return false
        dock.add(entry)
        save()
        return true
    }

    fun removeFromDock(entry: String) {
        dock.remove(entry)
        save()
    }

    // ---------------------------------------------------------------- Carpetas

    fun folderById(id: String): FolderData? = folders.firstOrNull { it.id == id }

    fun folderOnHome(id: String): Boolean = items.any { it is HomeItem.Folder && it.id == id }

    fun folderInDock(id: String): Boolean = ("f:$id") in dock

    /** Crea una carpeta con una app, en el inicio o en el dock. @return false si el dock no tenía lugar (se crea en el inicio). */
    fun createFolder(name: String, firstKey: String, inDock: Boolean, dockCapacity: Int): Boolean {
        val id = System.currentTimeMillis().toString(36)
        folders.add(FolderData(id, name.ifBlank { "Carpeta" }, listOf(firstKey)))
        items.removeAll { it is HomeItem.App && it.key == firstKey }
        dock.remove(firstKey)
        var placedInDock = false
        if (inDock && dock.size < dockCapacity) {
            dock.add("f:$id")
            placedInDock = true
        } else {
            items.add(HomeItem.Folder(id))
        }
        save()
        return !inDock || placedInDock
    }

    /** Mueve la carpeta al dock (si hay lugar). */
    fun moveFolderToDock(id: String, capacity: Int): Boolean {
        if (folderInDock(id)) return true
        if (dock.size >= capacity) return false
        items.removeAll { it is HomeItem.Folder && it.id == id }
        dock.add("f:$id")
        save()
        return true
    }

    fun moveFolderToHome(id: String) {
        dock.remove("f:$id")
        if (!folderOnHome(id)) items.add(HomeItem.Folder(id))
        save()
    }

    fun addToFolder(id: String, key: String) {
        val idx = folders.indexOfFirst { it.id == id }
        if (idx >= 0 && key !in folders[idx].apps) {
            folders[idx] = folders[idx].copy(apps = folders[idx].apps + key)
            items.removeAll { it is HomeItem.App && it.key == key }
            dock.remove(key)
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

    /** Mueve [key] a la posición que ocupa [targetKey] dentro de la carpeta. */
    fun reorderInFolder(id: String, key: String, targetKey: String) {
        val idx = folders.indexOfFirst { it.id == id }
        if (idx < 0) return
        val list = folders[idx].apps.toMutableList()
        val from = list.indexOf(key)
        val to = list.indexOf(targetKey)
        if (from < 0 || to < 0 || from == to) return
        list.removeAt(from)
        list.add(to, key)
        folders[idx] = folders[idx].copy(apps = list)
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
        // Las apps de la carpeta vuelven al inicio (no se pierden de la vista)
        val inside = folders.firstOrNull { it.id == id }?.apps.orEmpty()
        inside.forEach { if (!isOnHome(it)) items.add(HomeItem.App(it)) }
        folders.removeAll { it.id == id }
        items.removeAll { it is HomeItem.Folder && it.id == id }
        dock.remove("f:$id")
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
}
