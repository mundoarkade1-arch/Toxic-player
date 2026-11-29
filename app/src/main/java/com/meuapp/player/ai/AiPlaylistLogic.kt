package com.meuapp.player.ai

import com.meuapp.player.taste.Candidate
import com.meuapp.player.taste.UserTasteProfile
import org.json.JSONArray
import org.json.JSONObject

/** O que a IA sugeriu: [numbers] são posições (1, 2, 3...) na lista que o app mandou. */
data class AiSuggestion(val name: String, val reason: String, val numbers: List<Int>)

/**
 * Lógica pura da IA (sem Android, sem internet): escolher quais músicas mandar, montar o pedido e ler a resposta.
 * Regras de segurança: a IA só devolve NÚMEROS da lista; qualquer outra coisa é ignorada. Nada é criado aqui.
 */
object AiPlaylistLogic {
    const val SHORTLIST = 600
    const val WANTED = 30

    private val NON_WORD = Regex("[^a-z0-9]+")
    private val FILLER = setOf("para", "com", "uma", "que", "das", "dos", "musica", "musicas", "playlist", "tocar", "quero", "ouvir", "minha", "meu")

    /**
     * Biblioteca grande demais para mandar inteira: manda até [max] músicas. Primeiro as que citam palavras do pedido
     * (até metade da vaga), depois as que mais combinam com o seu gosto ([tasteOrder]), depois o resto.
     */
    fun shortlist(all: List<Candidate>, request: String, tasteOrder: List<String>, max: Int = SHORTLIST): List<Candidate> {
        if (all.size <= max) return all
        val words = UserTasteProfile.norm(request).split(NON_WORD).filter { it.length >= 3 && it !in FILLER }
        val byKey = all.associateBy { it.key }
        val out = LinkedHashMap<String, Candidate>()
        if (words.isNotEmpty()) {
            for (c in all) {
                if (out.size >= max / 2) break
                val t = UserTasteProfile.norm(c.title + " " + c.artist + " " + c.genre)
                if (words.any { t.contains(it) }) out[c.key] = c
            }
        }
        for (k in tasteOrder) {
            if (out.size >= max) break
            val c = byKey[k] ?: continue
            if (!out.containsKey(k)) out[k] = c
        }
        for (c in all) {
            if (out.size >= max) break
            if (!out.containsKey(c.key)) out[c.key] = c
        }
        return out.values.toList()
    }

    private fun clean(s: String, n: Int) = s.replace('\n', ' ').replace('\r', ' ').replace('"', '\'').trim().take(n)

    fun buildPrompt(request: String, songs: List<Candidate>, wanted: Int = WANTED): String {
        val sb = StringBuilder()
        sb.append("Você monta playlists para um app de música pessoal. Pedido do usuário: \"")
            .append(clean(request, 300)).append("\"\n")
        sb.append("Escolha até ").append(wanted).append(" músicas DA LISTA ABAIXO que combinam com o pedido, na melhor ordem para ouvir. ")
        sb.append("Use somente os números da lista; não invente músicas. Se poucas combinarem, devolva só as que combinam. ")
        sb.append("Responda APENAS com JSON neste formato: {\"nome\":\"nome curto da playlist em português\",\"motivo\":\"uma frase simples\",\"numeros\":[3,17]}\n\n")
        sb.append("Lista (número. artista - título [gênero]):\n")
        songs.forEachIndexed { i, c ->
            sb.append(i + 1).append(". ").append(clean(c.artist, 60)).append(" - ").append(clean(c.title, 80))
            if (c.genre.isNotBlank()) sb.append(" [").append(clean(c.genre, 24)).append(']')
            sb.append('\n')
        }
        return sb.toString()
    }

    /** Leitor tolerante da resposta da IA. Aceita texto em volta do JSON e cerca de código. Só guarda números de 1 a [max]. */
    fun parseReply(text: String?, max: Int): AiSuggestion? {
        if (text.isNullOrBlank()) return null
        val s = text.indexOf('{')
        val e = text.lastIndexOf('}')
        if (s < 0 || e <= s) return null
        return try {
            val o = JSONObject(text.substring(s, e + 1))
            val arr = o.optJSONArray("numeros") ?: return null
            val nums = LinkedHashSet<Int>()
            for (i in 0 until arr.length()) {
                val n = arr.optInt(i, -1)
                if (n in 1..max) nums.add(n)
            }
            AiSuggestion(o.optString("nome").trim().take(60), o.optString("motivo").trim().take(200), nums.toList())
        } catch (ex: Exception) {
            null
        }
    }

    /** Corpo do pedido para o Gemini (pede JSON direto). */
    fun requestBody(prompt: String, temperature: Double = 0.7): String =
        JSONObject()
            .put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))
            .put("generationConfig", JSONObject().put("responseMimeType", "application/json").put("temperature", temperature))
            .toString()

    /** Texto da resposta do Gemini (junta as partes; ignora as partes de "pensamento"). */
    fun extractText(body: String): String? = try {
        val parts = JSONObject(body).optJSONArray("candidates")?.optJSONObject(0)
            ?.optJSONObject("content")?.optJSONArray("parts")
        if (parts == null) null else {
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                val p = parts.optJSONObject(i) ?: continue
                if (p.optBoolean("thought")) continue
                sb.append(p.optString("text"))
            }
            sb.toString().ifBlank { null }
        }
    } catch (e: Exception) {
        null
    }

    /** Frase simples para cada erro de HTTP. Nunca inclui a chave. */
    fun messageFor(code: Int): String = when (code) {
        400, 401, 403 -> "A chave da IA não foi aceita. Confira em Ajustes > Assistente de IA."
        404 -> "A IA não achou o modelo configurado. O app precisa de uma atualização."
        429 -> "O limite grátis da IA acabou por agora. Tente de novo em alguns minutos (ou amanhã)."
        in 500..599 -> "A IA está fora do ar agora. Tente de novo daqui a pouco."
        else -> "A IA não respondeu direito (erro $code)."
    }
}
