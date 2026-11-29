package com.meuapp.player.cloud

/**
 * Cada artista/banda com músicas suficientes no Drive vira uma playlist FIXA. Lógica PURA (testável na JVM), sem Android,
 * no mesmo estilo de [FolderPlaylists]. Não usa IA: só agrupa as músicas pelo nome do artista.
 *
 * Regras:
 * - Só vira playlist o artista com [MIN_TRACKS] músicas ou mais (decisão do usuário: no mínimo 10).
 * - Música com participação ("feat.") entra na playlist de CADA artista dela (decisão do usuário, 2026-11-29):
 *   "Anitta feat. Snoop" entra na playlist da Anitta e na do Snoop. Participação também conta para o mínimo de 10.
 *   A mesma música pode estar em várias playlists; isso é de propósito.
 * - Os artistas vêm do campo artista e também de "(feat. X)" escrito no título.
 * - Separadores: "feat.", "ft.", "featuring", vírgula, ponto e vírgula, " x " e " vs ".
 * - NÃO separa por "&" nem "e": são nomes de duplas ("Jorge & Mateus", "Rick e Renner").
 * - Artista vazio ou [CloudTrack.UNKNOWN_ARTIST] é ignorado.
 * - O nome é comparado sem acento, sem maiúscula e sem pontuação ("Charlie Brown Jr." = "charlie brown jr").
 * - Não cria playlist se o nome já é de uma playlist de pasta ou de uma playlist do usuário ([reservedKeys], pela chave
 *   de [SmartMatcher.key]). Assim nunca mexe no que o usuário criou.
 * O resultado usa o formato [SmartFile] com origem "Cantor" (vira KIND_ARTIST em [CloudHomeLogic.playlistKind]).
 */
object ArtistPlaylists {
    const val ORIGIN = "Cantor"
    private const val MAX_NAME = 120
    /** Artista com menos músicas que isto NÃO vira playlist (decisão do usuário: no mínimo 10). */
    const val MIN_TRACKS = 10

    private val BRACKETS = Regex("[()\\[\\]]")
    /** Separa os artistas. "feat/ft" só vale com espaço antes, para não cortar um nome que COMEÇA com "Ft". */
    private val SPLIT = Regex(
        "\\s+(?:featuring|feat|ft)\\b\\.?\\s*|\\s*[,;]\\s*|\\s+x\\s+|\\s+vs\\.?\\s+",
        RegexOption.IGNORE_CASE
    )
    /** "(feat. Fulano)" ou "[ft. Fulano]" escrito no título. */
    private val TITLE_FEAT = Regex("[(\\[]\\s*(?:featuring|feat|ft)\\b\\.?\\s*([^)\\]]+)[)\\]]", RegexOption.IGNORE_CASE)

    private fun split(text: String): List<String> =
        text.replace(BRACKETS, " ").split(SPLIT).map { it.trim() }.filter { it.isNotEmpty() }

    /**
     * Todos os artistas de uma música: os do campo [artist] e os que vêm em "(feat. X)" no [title].
     * Sem repetir (mesmo nome sem acento/maiúscula conta uma vez). Ordem: a do campo artista primeiro.
     */
    fun artistsOf(artist: String, title: String): List<String> {
        val out = LinkedHashMap<String, String>()
        fun add(name: String) {
            val key = SmartMatcher.key(name)
            if (key.isNotEmpty()) out.putIfAbsent(key, name)
        }
        if (artist.isNotBlank() && artist != CloudTrack.UNKNOWN_ARTIST) split(artist).forEach(::add)
        for (m in TITLE_FEAT.findAll(title)) split(m.groupValues[1]).forEach(::add)
        return out.values.toList()
    }

    /**
     * [reservedKeys]: nomes (pela chave de [SmartMatcher.key]) que NÃO podem ser usados: pastas e playlists do usuário.
     * Devolve null se nenhum artista passou do mínimo.
     */
    fun build(library: List<CloudTrack>, reservedKeys: Set<String> = emptySet()): SmartFile? {
        // chave do artista -> (música, nome como veio escrito). Cada música entra uma vez por artista.
        val groups = LinkedHashMap<String, MutableList<Pair<CloudTrack, String>>>()
        for (t in library) {
            for (name in artistsOf(t.artist, t.title)) {
                groups.getOrPut(SmartMatcher.key(name)) { ArrayList() } += t to name
            }
        }

        val out = ArrayList<SmartPlaylist>()
        for (key in groups.keys.sorted()) {
            if (key in reservedKeys) continue
            // Mesma música (mesmo id) só conta uma vez.
            val entries = groups.getValue(key)
            val tracks = entries.map { it.first }.distinctBy { it.id }
            if (tracks.size < MIN_TRACKS) continue
            // Nome para mostrar: a grafia mais usada entre as músicas (empate: a primeira em ordem alfabética).
            val display = entries.map { it.second }
                .groupingBy { it }.eachCount()
                .entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .first().key.take(MAX_NAME)
            val refs = tracks
                .sortedWith(compareBy({ it.title.lowercase() }, { it.fileName.lowercase() }))
                .map { SmartTrackRef(it.id, it.fileName, display, it.title, it.artist) }
            out += SmartPlaylist(display, ORIGIN, null, refs)
        }
        if (out.isEmpty()) return null
        // Entra o número de músicas para o app refazer a conta quando só a regra de participação muda.
        return SmartFile(2, "artistas:" + out.joinToString("|") { it.name + ":" + it.tracks.size }.hashCode(), out)
    }
}
