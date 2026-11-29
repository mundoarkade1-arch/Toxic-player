package com.meuapp.player.cloud

import android.content.Context

/** Guarda o relatório de buscas sem resultado só neste aparelho ([SearchMissLog]). */
class SearchMissStore(ctx: Context) {
    private val prefs = ctx.applicationContext.getSharedPreferences("toxic_search_misses", Context.MODE_PRIVATE)

    fun all(): List<SearchMissLog.Entry> = SearchMissLog.fromJson(prefs.getString("list", null))

    fun save(list: List<SearchMissLog.Entry>) {
        prefs.edit().putString("list", SearchMissLog.toJson(list)).apply()
    }

    fun clear() {
        prefs.edit().remove("list").apply()
    }
}
