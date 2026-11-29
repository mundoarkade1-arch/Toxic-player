package com.meuapp.player.cloud

/**
 * Figurinha (emoji) de cada gênero e de cada mix, para os cartões do Início não serem só cor.
 * Lógica PURA (testável na JVM). O nome é comparado sem acento e sem diferenciar maiúscula, palavra por palavra:
 * "Axé/Forró" vira as palavras "axe" e "forro". Uma regra com "*" no fim vale para o começo da palavra
 * ("eletr*" acha eletrônica, eletrônico e eletro). A primeira regra que combina ganha; sem combinação, vale [DEFAULT].
 */
object GenreArt {
    const val DEFAULT = "🎵"

    private val NON_ALNUM = Regex("[^\\p{L}\\p{N}]+")

    private val RULES: List<Pair<List<String>, String>> = listOf(
        listOf("sertanejo*", "sertaneja", "country", "caipira", "modao") to "🤠",
        listOf("hip", "hiphop") to "🧢",
        listOf("rap", "trap", "drill") to "🎤",
        listOf("funk*") to "🔊",
        listOf("eletr*", "electr*", "edm", "techno", "trance", "house") to "🎛️",
        listOf("dance", "club") to "💃",
        listOf("pop", "kpop") to "🌟",
        listOf("axe", "forro", "pisadinha", "arrocha") to "🥁",
        listOf("samba*", "pagode*") to "🍻",
        listOf("mpb", "bossa*", "tropicalia") to "🌴",
        listOf("reggae*", "ska") to "🌿",
        listOf("metal*", "heavy") to "🤘",
        listOf("rock", "punk", "grunge", "hardcore") to "🎸",
        listOf("alternativ*", "indie") to "🌀",
        listOf("soul", "jazz", "blues") to "🎷",
        listOf("classic*", "erudito", "orquestra", "instrumental") to "🎻",
        listOf("gospel", "religios*", "worship", "louvor") to "🙏",
        listOf("infantil", "kids") to "🧸",
        listOf("latin*", "salsa", "bachata", "reggaeton") to "💃",
        listOf("trilha", "soundtrack") to "🎬"
    )

    private fun matches(words: List<String>, rule: String): Boolean =
        if (rule.endsWith("*")) { val stem = rule.dropLast(1); words.any { it.startsWith(stem) } } else words.any { it == rule }

    /** Figurinha do gênero (ex.: "Rock" -> 🎸). Nome vazio ou desconhecido -> [DEFAULT]. */
    fun emojiFor(genre: String): String {
        val words = CloudLibrary.normalize(genre).split(NON_ALNUM).filter { it.isNotEmpty() }
        if (words.isEmpty()) return DEFAULT
        for ((rules, emoji) in RULES) if (rules.any { matches(words, it) }) return emoji
        return DEFAULT
    }

    /** Figurinha de um mix pelo título: "Mix do dia", "Descubra", "Sua manhã"..., "Mix Rock" (pelo gênero) e "Só Fulano" (artista). */
    fun mixEmoji(title: String): String {
        val k = CloudLibrary.normalize(title).trim()
        return when {
            k == "mix do dia" -> "🎧"
            k == "descubra" || k == "descobertas do dia" -> "🔭"
            k == "sua manha" -> "🌅"
            k == "sua tarde" -> "🌇"
            k == "sua noite" -> "🌙"
            k == "sua madrugada" -> "🦉"
            k.startsWith("mix ") -> emojiFor(title.trim().drop(4))
            k.endsWith(" para hoje") -> emojiFor(title.trim().dropLast(" para hoje".length))
            k.startsWith("so ") -> "🎤"
            else -> DEFAULT
        }
    }
}
