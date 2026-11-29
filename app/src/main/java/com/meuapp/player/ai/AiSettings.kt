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
 * Chave da IA. Vale, nesta ordem: a que o usuário colou nos Ajustes (fica só neste aparelho, privada do app)
 * ou a que o GitHub Actions colocou no app ([BuildConfig.GEMINI_API_KEY], vem do secret GEMINI_API_KEY).
 * Nunca escreva uma chave no código.
 */
class AiSettings(ctx: Context) {
    private val prefs = ctx.applicationContext.getSharedPreferences("toxic_ai", Context.MODE_PRIVATE)

    var ownKey: String
        get() = prefs.getString("key", "") ?: ""
        set(v) { prefs.edit().putString("key", v.trim()).apply() }

    fun key(): String = ownKey.ifBlank { BuildConfig.GEMINI_API_KEY }
    val hasKey: Boolean get() = key().isNotBlank()

    /** 0 = sem chave, 1 = chave que veio no app, 2 = chave colada neste aparelho. */
    fun source(): Int = when {
        ownKey.isNotBlank() -> 2
        BuildConfig.GEMINI_API_KEY.isNotBlank() -> 1
        else -> 0
    }

    /** Modelo do build primeiro; se sumir (404), tenta os outros. Nomes mudam com o tempo. */
    fun models(): List<String> = listOf(BuildConfig.GEMINI_MODEL, "gemini-3.5-flash-lite", "gemini-3.1-flash-lite")
}
