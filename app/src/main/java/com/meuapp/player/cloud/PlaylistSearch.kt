package com.meuapp.player.cloud

/**
 * Busca de playlists (lógica PURA, testável na JVM).
 * Uma playlist aparece na busca quando:
 *  - o NOME dela (a pasta do Drive) combina com o texto: sem diferenciar acento, maiúscula nem pontuação.
 *    A busca é "inteligente": basta o começo ("ch" acha "Charlie Brown Jr"), a ordem das palavras não importa
 *    ("brown charlie"), vale a sigla ("cbj") e um errinho de digitação de uma letra é perdoado ("charlei"); ou
 *  - boa parte das músicas dela é do artista/álbum buscado (pasta chamada "CBJ" cheia de Charlie Brown Jr).
 */
object PlaylistSearch {
    const val NO_MATCH = 0
    const val BY_CONTENT = 1
    const val BY_NAME = 2

    /** Parte mínima das músicas da playlist que precisa ser do artista/álbum buscado (40%). */
    private const val CONTENT_PERCENT = 40

    private val NON_ALNUM = Regex("[^\\p{L}\\p{N}]+")

    /** Texto comparável: sem acento, minúsculo, pontuação vira espaço único. */
    fun key(s: String): String = CloudLibrary.normalize(s).replace(NON_ALNUM, " ").trim()

    /**
     * O texto buscado, já preparado (a limpeza é feita uma vez só). [rank] diz o quanto um nome combina:
     * 0 = não combina; quanto maior, melhor.
     *  6 nome igual · 5 começa com o texto · 4 alguma palavra começa com o texto · 3 cada palavra do texto começa
     *  uma palavra do nome (qualquer ordem) ou é a sigla do nome · 2 o texto está no meio de uma palavra ·
     *  1 só com um errinho de digitação.
     * Com [exactOnly] só valem 6 a 4 e 2 (sem sigla nem errinho): usado para olhar o artista/álbum das músicas.
     */
    class Needle(query: String) {
        val key: String = key(query)
        val tokens: List<String> = key.split(' ').filter { it.isNotEmpty() }
        val isEmpty: Boolean get() = key.isEmpty()

        fun rank(name: String, exactOnly: Boolean = false): Int {
            if (isEmpty) return 0
            val k = key(name)
            if (k.isEmpty()) return 0
            if (k == key) return 6
            if (k.startsWith(key)) return 5
            if (k.contains(" $key")) return 4
            val words = k.split(' ').filter { it.isNotEmpty() }
            if (!exactOnly) {
                if (tokensArePrefixes(words)) return 3
                if (tokens.size == 1 && key.length >= 2 && isInitials(words)) return 3
            }
            if (k.contains(key)) return 2
            if (!exactOnly && tokensAreClose(words)) return 1
            return 0
        }

        /** Cada palavra buscada começa uma palavra DIFERENTE do nome ("ch br" -> "charlie brown jr"). */
        private fun tokensArePrefixes(words: List<String>): Boolean {
            if (tokens.size < 2) return false      // uma palavra só: já foi vista nos casos 5 e 4
            val used = BooleanArray(words.size)
            for (t in tokens) {
                var found = -1
                for (i in words.indices) if (!used[i] && words[i].startsWith(t)) { found = i; break }
                if (found < 0) return false
                used[found] = true
            }
            return true
        }

        /** Sigla: "cbj" ou "cb" = iniciais de "Charlie Brown Jr". */
        private fun isInitials(words: List<String>): Boolean {
            if (words.size < 2) return false
            val initials = words.map { it[0] }.joinToString("")
            return initials.startsWith(key)
        }

        /** Cada palavra buscada (4+ letras) está a UMA letra de distância do começo de alguma palavra do nome. */
        private fun tokensAreClose(words: List<String>): Boolean {
            if (tokens.isEmpty() || tokens.any { it.length < 4 }) return false
            return tokens.all { t ->
                words.any { w ->
                    val head = if (w.length > t.length) w.substring(0, t.length) else w
                    withinOne(t, head) || withinOne(t, w)
                }
            }
        }
    }

    /** Ranking do nome de uma playlist para um texto buscado (ver [Needle.rank]). */
    fun nameRank(query: String, name: String): Int = Needle(query).rank(name)

    /** Duas palavras a no máximo UMA letra de diferença (trocada, faltando, sobrando ou duas vizinhas trocadas de lugar). */
    fun withinOne(a: String, b: String): Boolean {
        if (a == b) return true
        val la = a.length
        val lb = b.length
        if (kotlin.math.abs(la - lb) > 1) return false
        if (la == lb) {
            var i = 0
            while (i < la && a[i] == b[i]) i++
            if (i == la) return true
            if (a.substring(i + 1) == b.substring(i + 1)) return true                       // uma letra trocada
            return i + 1 < la && a[i] == b[i + 1] && a[i + 1] == b[i] && a.substring(i + 2) == b.substring(i + 2)   // duas trocadas
        }
        val s = if (la < lb) a else b      // curta
        val l = if (la < lb) b else a      // longa (uma letra a mais)
        var i = 0
        while (i < s.length && s[i] == l[i]) i++
        return s.substring(i) == l.substring(i + 1)
    }

    /**
     * Relevância da playlist para o texto: 0 = não aparece; 100 + [Needle.rank] = o NOME combina;
     * 50 = boa parte das músicas é do artista/álbum buscado.
     * [names]: nomes (artista ou álbum) de cada música da playlist, um por música; só é chamado se o nome não bateu.
     */
    fun relevance(query: String, playlistName: String, names: () -> Collection<String>, total: Int): Int {
        val needle = Needle(query)
        if (needle.isEmpty) return 0
        val r = needle.rank(playlistName)
        if (r > 0) return 100 + r
        if (total <= 0) return 0
        val matched = names().count { needle.rank(it, exactOnly = true) > 0 }
        return if (matched > 0 && matched * 100 >= total * CONTENT_PERCENT) 50 else 0
    }

    /** Devolve [BY_NAME], [BY_CONTENT] ou [NO_MATCH]. */
    fun score(query: String, playlistName: String, names: () -> Collection<String>, total: Int): Int {
        val r = relevance(query, playlistName, names, total)
        return if (r >= 100) BY_NAME else if (r > 0) BY_CONTENT else NO_MATCH
    }
}
