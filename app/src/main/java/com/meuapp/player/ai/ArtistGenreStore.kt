package com.meuapp.player.ai

import android.content.Context

/**
 * Gênero de cada artista que a IA já descobriu (cache permanente, só neste aparelho).
 * Chave = nome do artista sem acento/maiúscula/pontuação ([ArtistGenreLogic.keyOf]); valor = gênero da lista.
 * Não guarda chave da IA nem texto de resposta.
 */
class ArtistGenreStore(ctx: Context) {
    private val prefs = ctx.applicationContext.getSharedPreferences("toxic_artist_genres", Context.MODE_PRIVATE)

    @Volatile private var cache: Map<String, String> = ArtistGenreLogic.cacheFromJson(prefs.getString("map", null))

    fun all(): Map<String, String> = cache

    /** Junta [add] ao que já existe e grava. Quem já está no cache só muda se vier de novo. */
    @Synchronized
    fun putAll(add: Map<String, String>) {
        if (add.isEmpty()) return
        val m = HashMap(cache)
        m.putAll(add)
        cache = m
        prefs.edit().putString("map", ArtistGenreLogic.cacheToJson(m)).apply()
    }
}
