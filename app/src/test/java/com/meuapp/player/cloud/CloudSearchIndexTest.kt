package com.meuapp.player.cloud

import org.junit.Assert.assertEquals
import org.junit.Test

/** O índice de busca tem que dar o MESMO resultado de [CloudLibrary.filter] (só que mais rápido). */
class CloudSearchIndexTest {
    private fun ct(id: String, title: String, artist: String, album: String = "Álbum", parent: String = "") =
        CloudTrack(id, "$title.mp3", title, artist, album, 1000L, 100L, CloudFormat.MP3, "t1", "aa", false, MetaState.DONE, "", 0L, parent)

    private val list = listOf(
        ct("1", "Zoio de Lula", "Charlie Brown Jr.", parent = "p1"),
        ct("2", "Outra", "Brown Sugar", parent = "p2"),
        ct("3", "Açaí", "Banda", parent = "p1")
    )
    private val paths = mapOf("p1" to "Rock/Charlie Brown Jr", "p2" to "Pop")

    @Test fun sameResultAsFilter() {
        val idx = CloudLibrary.searchIndex(list, paths)
        for (q in listOf("ch", "brown charlie", "charlie zoio", "brown", "acai", "rock", "brown xyz", "  ")) {
            assertEquals(q, CloudLibrary.filter(list, q, paths = paths).map { it.id }, CloudLibrary.searchIn(list, q, idx).map { it.id })
        }
    }

    @Test fun searchesTheFolderName() {
        val idx = CloudLibrary.searchIndex(list, paths)
        assertEquals(listOf("1", "3"), CloudLibrary.searchIn(list, "rock", idx).map { it.id })
    }

    @Test fun emptyQueryReturnsEverything() {
        assertEquals(3, CloudLibrary.searchIn(list, "", CloudLibrary.searchIndex(list, paths)).size)
    }

    @Test fun trackMissingFromIndexIsNotFound() {
        assertEquals(emptyList<String>(), CloudLibrary.searchIn(list, "brown", emptyMap()).map { it.id })
    }
}
