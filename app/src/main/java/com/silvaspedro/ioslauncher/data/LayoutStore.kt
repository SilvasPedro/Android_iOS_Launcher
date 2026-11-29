package com.silvaspedro.ioslauncher.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Organização da Tela de Início: páginas, Dock e apps removidos da tela. */
data class HomeLayout(
    val pages: List<List<String>> = emptyList(),
    val dock: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
)

class LayoutStore(context: Context) {

    private val prefs = context.getSharedPreferences("home_layout", Context.MODE_PRIVATE)

    fun load(): HomeLayout? {
        val raw = prefs.getString(KEY, null) ?: return null
        return runCatching {
            val json = JSONObject(raw)
            val pages = json.getJSONArray("pages").let { arr ->
                (0 until arr.length()).map { arr.getJSONArray(it).toStrings() }
            }
            HomeLayout(
                pages = pages,
                dock = json.getJSONArray("dock").toStrings(),
                hidden = json.optJSONArray("hidden")?.toStrings()?.toSet() ?: emptySet(),
            )
        }.getOrNull()
    }

    fun save(layout: HomeLayout) {
        val json = JSONObject()
            .put("pages", JSONArray(layout.pages.map { JSONArray(it) }))
            .put("dock", JSONArray(layout.dock))
            .put("hidden", JSONArray(layout.hidden.toList()))
        prefs.edit().putString(KEY, json.toString()).apply()
    }

    private fun JSONArray.toStrings(): List<String> = (0 until length()).map { getString(it) }

    private companion object {
        const val KEY = "layout_v1"
    }
}
