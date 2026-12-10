package com.meuapp.player.ai

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

sealed class AiResult {
    data class Ok(val text: String) : AiResult()
    data class Fail(val message: String, val notFound: Boolean = false) : AiResult()
}

/**
 * Fala com o Gemini (plano grátis). A chave vai no cabeçalho, nunca na URL, e nunca entra em mensagem ou log.
 * Se um modelo não existir mais (404), tenta o próximo da lista.
 */
object GeminiClient {
    private const val BASE = "https://generativelanguage.googleapis.com/v1beta/models/"

    suspend fun generate(key: String, models: List<String>, prompt: String, temperature: Double = 0.7): AiResult = withContext(Dispatchers.IO) {
        var last: AiResult = AiResult.Fail("Nenhum modelo de IA configurado.")
        for (m in models.filter { it.isNotBlank() }.distinct()) {
            val r = call(key, m, prompt, temperature)
            if (r is AiResult.Fail && r.notFound) { last = r; continue }
            return@withContext r
        }
        last
    }

    private fun call(key: String, model: String, prompt: String, temperature: Double): AiResult {
        var conn: HttpURLConnection? = null
        return try {
            // Sem chave própria, o pedido vai ao porteiro (que põe a chave do dono). Ele devolve o mesmo JSON do Gemini.
            val viaProxy = key.isBlank()
            val c = URL(if (viaProxy) "${AiSettings.PROXY}?model=$model" else BASE + model + ":generateContent").openConnection() as HttpURLConnection
            conn = c
            c.requestMethod = "POST"
            c.connectTimeout = 15_000
            c.readTimeout = 45_000
            c.doOutput = true
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            if (!viaProxy) c.setRequestProperty("x-goog-api-key", key)
            c.outputStream.use { it.write(AiPlaylistLogic.requestBody(prompt, temperature).toByteArray(Charsets.UTF_8)) }
            val code = c.responseCode
            if (code !in 200..299) {
                AiResult.Fail(AiPlaylistLogic.messageFor(code), notFound = code == 404)
            } else {
                val body = c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val text = AiPlaylistLogic.extractText(body)
                if (text == null) AiResult.Fail("A IA não devolveu texto. Tente de novo.") else AiResult.Ok(text)
            }
        } catch (e: IOException) {
            AiResult.Fail("Sem conexão com a IA. Confira a internet.")
        } catch (e: Exception) {
            AiResult.Fail("Não consegui falar com a IA.")
        } finally {
            conn?.disconnect()
        }
    }
}
