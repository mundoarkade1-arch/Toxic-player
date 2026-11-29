package com.meuapp.player.cloud

import org.junit.Assert.*
import org.junit.Test

class GenrePlaylistsTest {
    private fun ct(id: String, genre: String, artist: String = "Art $id") =
        CloudTrack(id, "$id.mp3", id, artist, CloudTrack.UNKNOWN_ALBUM, 0, 100,
            CloudFormat.MP3, "t", null, false, MetaState.PENDING, genre = genre)

    private fun many(genre: String, n: Int = GenrePlaylists.MIN_TRACKS, prefix: String = genre) =
        (1..n).map { ct("$prefix-$it", genre) }

    @Test fun genreWithTwentyOrMoreBecomesPlaylist() {
        val f = GenrePlaylists.build(many("Funk", 20) + many("Rock", 19))!!
        assertEquals(listOf("Funk"), f.playlists.map { it.name })
        assertTrue(f.playlists.single().let { it.origin == "Gênero" && it.rule == null && it.tracks.size == 20 })
        assertNull(GenrePlaylists.build(many("Rock", 19)))
        assertNull(GenrePlaylists.build(emptyList()))
    }

    @Test fun tagSpellingsAreMergedIntoTheListGenre() {
        val lib = many("Hip Hop", 10, "a") + many("rap", 10, "b") + many("Sertanejo Universitário", 12, "c") + many("sertanejo", 8, "d")
        val f = GenrePlaylists.build(lib)!!
        assertEquals(listOf("Rap", "Sertanejo"), f.playlists.map { it.name }.sorted())
        assertEquals(20, f.playlists.first { it.name == "Rap" }.tracks.size)
        assertEquals(20, f.playlists.first { it.name == "Sertanejo" }.tracks.size)
    }

    @Test fun unknownAndBlankGenresAreIgnored() {
        val lib = many("Podcast", 30, "p") + many("", 30, "b") + many("Outros", 30, "o")
        assertNull(GenrePlaylists.build(lib))
    }

    @Test fun reservedNameBecomesTodasAndNeverTakesTheUsersPlaylist() {
        val lib = many("Funk", 25)
        val reserved = setOf(SmartMatcher.key("Funk"))
        assertEquals(listOf("Funk (todas)"), GenrePlaylists.build(lib, reserved)!!.playlists.map { it.name })
        val both = reserved + SmartMatcher.key("Funk (todas)")
        assertNull(GenrePlaylists.build(lib, both))
    }

    @Test fun sameTrackCountsOnce() {
        val one = ct("x", "Funk")
        assertNull(GenrePlaylists.build(List(30) { one }))
    }

    @Test fun generatedChangesWhenMoreTracksGetAGenre() {
        val g1 = GenrePlaylists.build(many("Funk", 20))!!.generated
        val g2 = GenrePlaylists.build(many("Funk", 21))!!.generated
        assertNotEquals(g1, g2)
    }

    @Test fun appliesAsNewPlaylistAndNeverRemovesUserTracks() {
        val lib = many("Funk", 21)
        val file = GenrePlaylists.build(lib)!!
        val first = SmartPlaylists.apply(file, lib, emptyMap(), emptyMap())
        assertTrue(first.results.single().created)
        assertEquals(lib.map { it.numericId }.toSet(), first.results.single().finalIds.toSet())
        val mine = listOf(lib[0].numericId, 777L)
        val second = SmartPlaylists.apply(file, lib, emptyMap(), mapOf("Funk" to mine), mapOf("Funk" to first.results.single().syncedIds))
        assertTrue(second.results.single().addedIds.isEmpty())
        assertEquals(mine, second.results.single().finalIds)
    }
}
