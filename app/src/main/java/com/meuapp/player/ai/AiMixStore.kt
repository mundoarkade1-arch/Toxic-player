package com.meuapp.player.ai

import android.content.Context
import com.meuapp.player.taste.DailyMix

/**
 * Mixes do dia feitos pela IA, guardados só neste aparelho. Um pedido por dia: [attemptDay] guarda o dia da última
 * tentativa (deu certo ou não), para o app nunca repetir o pedido no mesmo dia. Não guarda chave nem texto da resposta.
 */
class AiMixStore(ctx: Context) {
    private val prefs = ctx.applicationContext.getSharedPreferences("toxic_ai_mixes", Context.MODE_PRIVATE)

    /** Mixes guardados para o dia [day]; lista vazia se são de outro dia. */
    fun loadFor(day: Long): List<DailyMix> {
        val (d, mixes) = AiDailyMixes.fromJson(prefs.getString("mixes", null)) ?: return emptyList()
        return if (d == day) mixes else emptyList()
    }

    fun save(day: Long, mixes: List<DailyMix>) {
        prefs.edit().putString("mixes", AiDailyMixes.toJson(day, mixes)).apply()
    }

    fun attemptDay(): Long = prefs.getLong("attempt_day", -1L)

    fun markAttempt(day: Long) {
        prefs.edit().putLong("attempt_day", day).apply()
    }
}
