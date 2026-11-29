package com.meuapp.player.cloud

/**
 * Cada artista/banda com músicas suficientes no Drive vira uma playlist FIXA. Lógica PURA (testável na JVM), sem Android,
 * no mesmo estilo de [FolderPlaylists]. Não usa IA: só agrupa as músicas pelo nome do artista.
 *
 * Regras:
 * - Só vira playlist o artista com [MIN_TRACKS] músicas ou mais (decisão do usuário: no mínimo 10).
 * - Artista vazio ou [CloudTrack.UNKNOWN_ARTIST] é ignorado.
 * - O nome é comparado sem acento, sem maiúscula e sem pontuação ("Charlie Brown Jr." = "charlie brown jr").
 * - NÃO separa por "&", "e", "x" nem vírgula: são nomes de duplas ("Jorge & Mateus", "Rick e Renner").
 *   Só corta "feat.", "ft." ou "featuring" e fica com o primeiro artista ("Anitta feat. Snoop" conta como "Anitta").
 * - Não cria playlist se o nome já é de uma playlist de pasta ou de uma playlist do usuário ([reservedKeys], pela chave
 *   de [SmartMatcher.key]). Assim nunca mexe no que o usuário criou.
 * O resultado usa o formato [SmartFile] com origem "Cantor" (vira KIND_ARTIST em [CloudHomeLogic.playlistKind]).
 */
object ArtistPlaylists {
    const val ORIGIN = "Cantor"
    private const val MAX_NAME = 120
    /** Artista com menos músicas que isto NÃO vira playlist (decisão do usuário: no mínimo 10). */
    const val MIN_TRACKS = 10

    private val FEAT = Regex("\\s*[(\\[]?\\s*\\b(feat|ft|featuring)\\b.*$", RegexOption.IGNORE_CASE)

    /** Primeiro artista do campo (corta "feat."/"ft."/"featuring"). Devolve "" se sobrar nada. */
    fun primaryArtist(raw: String): String = raw.replace(FEAT, "").trim()

    /**
     * [reservedKeys]: nomes (pela chave de [SmartMatcher.key]) que NÃO podem ser usados: pastas e playlists do usuário.
     * Devolve null se nenhum artista passou do mínimo.
     */
    fun build(library: List<CloudTrack>, reservedKeys: Set<String> = emptySet()): SmartFile? {
        val groups = LinkedHashMap<String, MutableList<CloudTrack>>()
        for (t in library) {
            if (t.artist.isBlank() || t.artist == CloudTrack.UNKNOWN_ARTIST) continue
            val name = primaryArtist(t.artist)
            if (name.isEmpty()) continue
            val key = SmartMatcher.key(name)
            if (key.isEmpty()) continue
            groups.getOrPut(key) { ArrayList() } += t
        }

        val out = ArrayList<SmartPlaylist>()
        for (key in groups.keys.sorted()) {
            if (key in reservedKeys) continue
            // Mesma música (mesmo id) só conta uma vez.
            val tracks = groups.getValue(key).distinctBy { it.id }
            if (tracks.size < MIN_TRACKS) continue
            // Nome para mostrar: a grafia mais usada entre as músicas (empate: a primeira em ordem alfabética).
            val display = tracks.map { primaryArtist(it.artist) }
                .groupingBy { it }.eachCount()
                .entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
                .first().key.take(MAX_NAME)
            val refs = tracks
                .sortedWith(compareBy({ it.title.lowercase() }, { it.fileName.lowercase() }))
                .map { SmartTrackRef(it.id, it.fileName, display, it.title, it.artist) }
            out += SmartPlaylist(display, ORIGIN, null, refs)
        }
        if (out.isEmpty()) return null
        return SmartFile(2, "artistas:" + out.joinToString("|") { it.name }.hashCode(), out)
    }
}
