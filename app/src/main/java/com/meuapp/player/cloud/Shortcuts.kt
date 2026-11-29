package com.meuapp.player.cloud

/** Liga os atalhos do Drive às músicas (lógica pura, testável). */
object Shortcuts {
    /**
     * Devolve só as músicas que mudaram. Cada música recebe as pastas dos atalhos que apontam para ela
     * (ou nenhuma, se os atalhos sumiram). Atalho para algo que não é música da biblioteca é ignorado.
     * A música continua UMA só na biblioteca: o atalho só diz em que outras pastas ela aparece.
     */
    fun changed(tracks: Collection<CloudTrack>, shortcuts: List<DriveShortcut>): List<CloudTrack> {
        val byTarget = shortcuts.groupBy({ it.targetId }, { it.parentId })
        return tracks.mapNotNull { t ->
            val parents = byTarget[t.id].orEmpty().filter { it != t.parentId }.distinct().sorted()
            if (parents == t.shortcutParents) null else t.copy(shortcutParents = parents)
        }
    }
}
