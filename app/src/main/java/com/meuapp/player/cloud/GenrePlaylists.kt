package com.meuapp.player.cloud

import com.meuapp.player.ai.ArtistGenreLogic

/**
 * Cada gênero com músicas suficientes vira uma playlist FIXA (Funk, Sertanejo, Rock...). Lógica PURA (testável na JVM),
 * no mesmo estilo de [FolderPlaylists] e [ArtistPlaylists]. Não usa IA aqui: o gênero já vem na música (tags, pasta
 * ou o gênero que a IA descobriu para o artista, ver [ArtistGenreLogic.effectiveGenre]).
 *
 * Regras:
 * - Só vira playlist o gênero com [MIN_TRACKS] músicas ou mais (decisão do usuário: no mínimo 20).
 * - O nome do gênero das tags é levado para a lista fechada de [ArtistGenreLogic.GENRES] ("Hip Hop" vira "Rap",
 *   "Sertanejo Universitário" vira "Sertanejo"). Gênero fora da lista fica de fora (não vira playlist).
 * - Se o nome já é de uma playlist de pasta, de artista ou do usuário ([reservedKeys]), a de gênero vira "Funk (todas)";
 *   se esse também estiver ocupado, não é criada. Nunca mexe no que o usuário criou.
 * O resultado usa o formato [SmartFile] com origem "Gênero" (vira KIND_GENRE em [CloudHomeLogic.playlistKind]).
 */
object GenrePlaylists {
    const val ORIGIN = "Gênero"
    /** Gênero com menos músicas que isto NÃO vira playlist (decisão do usuário: no mínimo 20). */
    const val MIN_TRACKS = 20

    fun build(library: List<CloudTrack>, reservedKeys: Set<String> = emptySet()): SmartFile? {
        val canonical = HashMap<String, String>()          // texto do gênero -> gênero da lista (conta feita uma vez por texto)
        val groups = LinkedHashMap<String, MutableList<CloudTrack>>()
        for (t in library) {
            if (t.genre.isBlank()) continue
            val g = canonical.getOrPut(t.genre) { ArtistGenreLogic.normalizeGenre(t.genre) }
            if (g == ArtistGenreLogic.OTHER) continue
            groups.getOrPut(g) { ArrayList() } += t
        }

        val out = ArrayList<SmartPlaylist>()
        for (g in groups.keys.sortedBy { SmartMatcher.key(it) }) {
            val tracks = groups.getValue(g).distinctBy { it.id }
            if (tracks.size < MIN_TRACKS) continue
            val name = when {
                SmartMatcher.key(g) !in reservedKeys -> g
                SmartMatcher.key("$g (todas)") !in reservedKeys -> "$g (todas)"
                else -> continue
            }
            val refs = tracks
                .sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }, { it.fileName.lowercase() }))
                .map { SmartTrackRef(it.id, it.fileName, name, it.title, it.artist) }
            out += SmartPlaylist(name, ORIGIN, null, refs)
        }
        if (out.isEmpty()) return null
        // Entra o número de músicas para o app refazer a conta quando o gênero de mais músicas for descoberto.
        return SmartFile(2, "generos:" + out.joinToString("|") { it.name + ":" + it.tracks.size }.hashCode(), out)
    }
}
