package br.com.unitv.home

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

object HomePrefs {
    private const val FILE = "unitv_home"

    data class Row(val id: String, val title: String, val apps: MutableList<String>)

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun rows(context: Context): MutableList<Row> {
        val raw = prefs(context).getString("rows", null) ?: return defaultRows()
        return try {
            val array = JSONArray(raw)
            val out = mutableListOf<Row>()
            for (i in 0 until array.length()) {
                val o = array.getJSONObject(i)
                val apps = mutableListOf<String>()
                val a = o.getJSONArray("apps")
                for (j in 0 until a.length()) apps.add(a.getString(j))
                out.add(Row(o.getString("id"), o.getString("title"), apps))
            }
            if (out.isEmpty()) defaultRows() else out
        } catch (e: Exception) {
            defaultRows()
        }
    }

    fun save(context: Context, rows: List<Row>) {
        val array = JSONArray()
        for (r in rows) {
            val o = JSONObject()
            o.put("id", r.id)
            o.put("title", r.title)
            val a = JSONArray()
            for (p in r.apps) a.put(p)
            o.put("apps", a)
            array.put(o)
        }
        prefs(context).edit().putString("rows", array.toString()).apply()
    }

    fun hidden(context: Context): MutableSet<String> =
        prefs(context).getStringSet("hidden", emptySet())?.toMutableSet() ?: mutableSetOf()

    fun setHidden(context: Context, hidden: Set<String>) {
        prefs(context).edit().putStringSet("hidden", hidden).apply()
    }

    fun favorites(context: Context): MutableSet<String> =
        prefs(context).getStringSet("favorites", emptySet())?.toMutableSet() ?: mutableSetOf()

    fun setFavorites(context: Context, favorites: Set<String>) {
        prefs(context).edit().putStringSet("favorites", favorites).apply()
    }

    fun isFavorite(context: Context, pkg: String): Boolean = favorites(context).contains(pkg)

    fun toggleFavorite(context: Context, pkg: String): Boolean {
        val favorites = favorites(context)
        val added = if (favorites.contains(pkg)) {
            favorites.remove(pkg)
            false
        } else {
            favorites.add(pkg)
            true
        }
        setFavorites(context, favorites)
        return added
    }

    fun featured(context: Context): String? = prefs(context).getString("featured", null)

    fun setFeatured(context: Context, pkg: String?) {
        prefs(context).edit().putString("featured", pkg).apply()
    }

    private fun defaultRows() = mutableListOf(
        Row("favorites", "Favoritos", mutableListOf()),
        Row("apps", "Todos os aplicativos", mutableListOf())
    )
}
