package br.com.unitv.home

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class RowConfig(val title: String, val packages: MutableList<String>)

data class HomeConfig(
    var featured: String?,
    val rows: MutableList<RowConfig>,
    val hidden: MutableSet<String>
)

object HomePrefs {
    private const val PREFS = "unitv_home_config"
    private const val KEY_CONFIG = "config"

    fun load(context: Context): HomeConfig {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_CONFIG, null) ?: return HomeConfig(null, mutableListOf(), mutableSetOf())
        return try {
            val json = JSONObject(raw)
            val rows = mutableListOf<RowConfig>()
            val rowsArray = json.optJSONArray("rows") ?: JSONArray()
            for (i in 0 until rowsArray.length()) {
                val row = rowsArray.getJSONObject(i)
                val packages = mutableListOf<String>()
                val packagesArray = row.optJSONArray("packages") ?: JSONArray()
                for (j in 0 until packagesArray.length()) packages.add(packagesArray.getString(j))
                rows.add(RowConfig(row.getString("title"), packages))
            }
            val hidden = mutableSetOf<String>()
            val hiddenArray = json.optJSONArray("hidden") ?: JSONArray()
            for (i in 0 until hiddenArray.length()) hidden.add(hiddenArray.getString(i))
            HomeConfig(json.optString("featured", null), rows, hidden)
        } catch (e: Exception) {
            HomeConfig(null, mutableListOf(), mutableSetOf())
        }
    }

    fun save(context: Context, config: HomeConfig) {
        val json = JSONObject()
        json.put("featured", config.featured ?: "")
        val rowsArray = JSONArray()
        config.rows.forEach { row ->
            val rowJson = JSONObject()
            rowJson.put("title", row.title)
            val packagesArray = JSONArray()
            row.packages.forEach { packagesArray.put(it) }
            rowJson.put("packages", packagesArray)
            rowsArray.put(rowJson)
        }
        json.put("rows", rowsArray)
        val hiddenArray = JSONArray()
        config.hidden.forEach { hiddenArray.put(it) }
        json.put("hidden", hiddenArray)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_CONFIG, json.toString()).apply()
    }
}
