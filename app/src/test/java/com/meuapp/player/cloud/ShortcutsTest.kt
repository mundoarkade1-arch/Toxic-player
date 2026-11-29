package com.meuapp.player.cloud

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortcutsTest {
    private fun track(id: String, parent: String) = CloudTrack(
        id, "$id.mp3", id, "Artista", "Album", 0L, 10L, CloudFormat.MP3, "", null, false, MetaState.DONE, parentId = parent
    )

    private val paths = mapOf("A" to "Musicas/Academia", "B" to "Musicas/Viagem")

    @Test fun musicaComAtalhoEntraNasDuasPlaylists() {
        val a = (1..FolderPlaylists.MIN_TRACKS).map { track("a$it", "A") }
        val b = (1 until FolderPlaylists.MIN_TRACKS).map { track("b$it", "B") }
        val changed = Shortcuts.changed(a + b, listOf(DriveShortcut("s1", "a1", "B"))).associateBy { it.id }
        val lib = (a + b).map { changed[it.id] ?: it }
        val file = FolderPlaylists.build(lib, paths)!!
        assertEquals(2, file.playlists.size)
        val viagem = file.playlists.first { it.name == "Viagem" }
        assertEquals(FolderPlaylists.MIN_TRACKS, viagem.tracks.size)
        assertTrue(viagem.tracks.any { it.id == "a1" })
        assertEquals(a.size + b.size, lib.size)
        assertEquals(FolderPlaylists.MIN_TRACKS, CloudLibrary.filter(lib, group = "F:Musicas/Viagem", paths = paths).size)
        assertEquals(lib.size, CloudLibrary.folders(lib, paths).first { it.key == "F:Musicas" }.count)
    }

    @Test fun atalhoNaMesmaPastaOuRepetidoNaoDuplica() {
        val r = Shortcuts.changed(
            listOf(track("x", "A")),
            listOf(DriveShortcut("s1", "x", "A"), DriveShortcut("s2", "x", "B"), DriveShortcut("s3", "x", "B"))
        )
        assertEquals(listOf("A", "B"), r.single().folderIds)
    }

    @Test fun atalhoApagadoSaiDaPasta() {
        val r = Shortcuts.changed(listOf(track("x", "A").copy(shortcutParents = listOf("B"))), emptyList())
        assertEquals(listOf("A"), r.single().folderIds)
    }

    @Test fun indiceGuardaAsPastasDosAtalhos() {
        val t = track("x", "A").copy(shortcutParents = listOf("B"))
        assertEquals(listOf(t), CloudTrack.listFromJson(CloudTrack.listToJson(listOf(t))))
    }

    @Test fun leRespostaDoDriveEIgnoraAtalhoIncompleto() {
        val json = """{"files":[{"id":"s1","parents":["B"],"shortcutDetails":{"targetId":"x"}},{"id":"s2","parents":["B"]}]}"""
        assertEquals(listOf(DriveShortcut("s1", "x", "B")), DriveJson.parseShortcutsPage(json).first)
    }
}
