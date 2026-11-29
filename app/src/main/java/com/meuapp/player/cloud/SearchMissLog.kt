package com.meuapp.player.cloud

import org.json.JSONArray
import org.json.JSONObject

/**
 * Relatório das buscas em que NADA foi achado (Etapa D). Lógica PURA (sem Android), só neste aparelho.
 * Serve para o usuário ver o que procurou e não tem na biblioteca. Nada sai do aparelho (só se ele copiar a lista).
 * Regras: busca com menos de 2 letras é ignorada; o mesmo texto (sem acento, maiúscula e espaço a mais) soma na mesma
 * linha; guarda no máximo [MAX_ENTRIES] textos (os mais recentes) e [MAX_TEXT] letras de cada.
 */
object SearchMissLog {
    const val MAX_ENTRIES = 200
    const val MAX_TEXT = 60

    data class Entry(val text: String, val count: Int, val lastMs: Long)

    private val SPACES = Regex("\\s+")

    private fun tidy(s: String) = s.trim().replace(SPACES, " ")

    fun key(text: String): String = CloudLibrary.normalize(tidy(text)).trim()

    /** Anota uma busca sem resultado. Devolve a lista nova; a antiga não muda. */
    fun record(list: List<Entry>, text: String, now: Long): List<Entry> {
        val clean = tidy(text).take(MAX_TEXT).trim()
        val k = key(clean)
        if (k.length < 2) return list
        val out = ArrayList(list)
        val i = out.indexOfFirst { key(it.text) == k }
        if (i >= 0) out[i] = Entry(clean, out[i].count + 1, now) else out += Entry(clean, 1, now)
        if (out.size <= MAX_ENTRIES) return out
        return out.sortedByDescending { it.lastMs }.take(MAX_ENTRIES)
    }

    /** Mais buscadas primeiro; empate: a mais recente. */
    fun sorted(list: List<Entry>): List<Entry> =
        list.sortedWith(compareByDescending<Entry> { it.count }.thenByDescending { it.lastMs })

    /** Texto simples para copiar (uma busca por linha). */
    fun toText(list: List<Entry>): String =
        sorted(list).joinToString("\n") { e -> if (e.count == 1) e.text else "${e.text} (${e.count} vezes)" }

    fun toJson(list: List<Entry>): String {
        val arr = JSONArray()
        for (e in list) arr.put(JSONObject().put("t", e.text).put("n", e.count).put("m", e.lastMs))
        return arr.toString()
    }

    fun fromJson(text: String?): List<Entry> {
        if (text.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(text)
            val out = ArrayList<Entry>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val t = tidy(o.optString("t", "")).take(MAX_TEXT)
                if (key(t).length < 2) continue
                out += Entry(t, o.optInt("n", 1).coerceAtLeast(1), o.optLong("m", 0L))
            }
            out.take(MAX_ENTRIES)
        } catch (e: Exception) {
            emptyList()
        }
    }
}
