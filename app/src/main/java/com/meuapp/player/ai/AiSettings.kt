package com.meuapp.player.ai

import android.content.Context
import com.meuapp.player.BuildConfig

/** Estado da IA na tela de Ajustes. */
sealed class AiUiState {
    object Idle : AiUiState()
    object Working : AiUiState()
    data class Error(val message: String) : AiUiState()
    /** Sugestão pronta. [lines] e [ids] andam juntos (mesma ordem). Nada vira playlist até o usuário aprovar. */
    data class Ready(val request: String, val name: String, val reason: String, val lines: List<String>, val ids: List<Long>) : AiUiState()
}

/**
 * Chave da IA: só a que o usuário colou nos Ajustes (fica neste aparelho, privada do app).
 * Não existe chave dentro do APK: ele é público e qualquer pessoa a extrairia. Nunca escreva uma chave no código.
 */
class AiSettings(ctx: Context) {
    private val prefs = ctx.applicationContext.getSharedPreferences("toxic_ai", Context.MODE_PRIVATE)

    var ownKey: String
        get() = prefs.getString("key", "") ?: ""
        set(v) { prefs.edit().putString("key", v.trim()).apply() }

    fun key(): String = ownKey
    val hasKey: Boolean get() = ownKey.isNotBlank()

    /** 0 = sem chave, 2 = chave colada neste aparelho (o 1, "veio no app", não existe mais). */
    fun source(): Int = if (hasKey) 2 else 0

    /** Modelo do build primeiro; se sumir (404), tenta os outros. Nomes mudam com o tempo. */
    fun models(): List<String> = listOf(BuildConfig.GEMINI_MODEL, "gemini-3.5-flash-lite", "gemini-3.1-flash-lite")
}
