package com.meuapp.player.cloud

import org.junit.Assert.*
import org.junit.Test

class ArtistPlaylistsTest {
    private fun ct(id: String, artist: String, title: String = id) =
        CloudTrack(id, "$id.mp3", title, artist, CloudTrack.UNKNOWN_ALBUM, 0, 100,
            CloudFormat.MP3, "t", null, false, MetaState.PENDING)

    private fun many(artist: String, n: Int = ArtistPlaylists.MIN_TRACKS, prefix: String = artist) =
        (1..n).map { ct("$prefix-$it", artist, "Musica %02d".format(it)) }

    @Test fun artistWithTenOrMoreBecomesPlaylist() {
        val lib = many("Linkin Park", 10) + many("Jorge & Mateus", 25)
        val f = ArtistPlaylists.build(lib)!!
        assertEquals(listOf("Jorge & Mateus", "Linkin Park"), f.playlists.map { it.name }.sorted())
        assertTrue(f.playlists.all { it.origin == "Cantor" && it.rule == null })
        assertEquals(25, f.playlists.first { it.name == "Jorge & Mateus" }.tracks.size)
    }

    @Test fun artistWithFewerThanTenIsIgnored() {
        val lib = many("Poucas", ArtistPlaylists.MIN_TRACKS - 1) + many("Muitas", 12)
        assertEquals(listOf("Muitas"), ArtistPlaylists.build(lib)!!.playlists.map { it.name })
        assertNull(ArtistPlaylists.build(many("Poucas", 3)))
        assertNull(ArtistPlaylists.build(emptyList()))
    }

    @Test fun unknownAndBlankArtistsAreIgnored() {
        val lib = many(CloudTrack.UNKNOWN_ARTIST, 30, "u") + many("", 30, "b") + many("   ", 30, "s")
        assertNull(ArtistPlaylists.build(lib))
    }

    @Test fun spellingVariantsAreGroupedWithoutAccentCaseOrPunctuation() {
        val lib = many("Charlie Brown Jr.", 4, "a") + many("charlie brown jr", 3, "b") + many("CHARLIE BROWN JR", 3, "c")
        val f = ArtistPlaylists.build(lib)!!
        assertEquals(1, f.playlists.size)
        assertEquals(10, f.playlists.single().tracks.size)
        // A grafia mais usada vira o nome.
        assertEquals("Charlie Brown Jr.", f.playlists.single().name)
    }

    @Test fun duosAreNotSplit() {
        val lib = many("Rick e Renner", 10) + many("Rick", 5, "r")
        val f = ArtistPlaylists.build(lib)!!
        assertEquals(listOf("Rick e Renner"), f.playlists.map { it.name })
    }

    @Test fun featSplitsIntoEveryArtist() {
        assertEquals(listOf("Anitta", "Snoop Dogg"), ArtistPlaylists.artistsOf("Anitta feat. Snoop Dogg", "x"))
        assertEquals(listOf("Anitta", "Snoop"), ArtistPlaylists.artistsOf("Anitta (ft. Snoop)", "x"))
        assertEquals(listOf("Anitta", "X"), ArtistPlaylists.artistsOf("Anitta featuring X", "x"))
        assertEquals(listOf("Anitta", "Snoop", "Ludmilla"), ArtistPlaylists.artistsOf("Anitta, Snoop; Ludmilla", "x"))
        assertEquals(listOf("Anitta", "Snoop"), ArtistPlaylists.artistsOf("Anitta x Snoop", "x"))
        assertEquals(listOf("Jorge & Mateus"), ArtistPlaylists.artistsOf("Jorge & Mateus", "x"))
        assertEquals(listOf("Rick e Renner"), ArtistPlaylists.artistsOf("Rick e Renner", "x"))
        assertEquals(listOf("Ferrari"), ArtistPlaylists.artistsOf("Ferrari", "x"))
        // Nome que começa com "Ft" não é cortado.
        assertEquals(listOf("Ft Island"), ArtistPlaylists.artistsOf("Ft Island", "x"))
    }

    @Test fun featInTheTitleCounts() {
        assertEquals(listOf("Anitta", "Snoop Dogg"), ArtistPlaylists.artistsOf("Anitta", "Hit (feat. Snoop Dogg)"))
        assertEquals(listOf("Anitta", "Jorge & Mateus"), ArtistPlaylists.artistsOf("Anitta", "Hit [ft. Jorge & Mateus]"))
        // Mesmo artista no campo e no título: uma vez só.
        assertEquals(listOf("Anitta"), ArtistPlaylists.artistsOf("Anitta", "Hit (feat. anitta)"))
        // Artista desconhecido, mas o título cita a participação.
        assertEquals(listOf("Snoop"), ArtistPlaylists.artistsOf(CloudTrack.UNKNOWN_ARTIST, "Hit (feat. Snoop)"))
    }

    @Test fun featuredTrackGoesIntoBothPlaylistsAndCountsForTheMinimum() {
        // 10 músicas da Anitta, 4 delas com participação do Snoop; mais 6 só do Snoop: 10 no total para ele.
        val anitta = many("Anitta", 6, "a") + many("Anitta feat. Snoop", 4, "b")
        val snoop = many("Snoop", 6, "s")
        val f = ArtistPlaylists.build(anitta + snoop)!!
        assertEquals(listOf("Anitta", "Snoop"), f.playlists.map { it.name }.sorted())
        assertEquals(10, f.playlists.first { it.name == "Anitta" }.tracks.size)
        val s = f.playlists.first { it.name == "Snoop" }.tracks.map { it.id }.toSet()
        assertEquals(10, s.size)
        assertTrue(many("Anitta feat. Snoop", 4, "b").all { it.id in s })
    }

    @Test fun artistThatOnlyParticipatesStillGetsAPlaylist() {
        val lib = many("Anitta feat. Raro", 10, "r")
        val f = ArtistPlaylists.build(lib)!!
        assertEquals(listOf("Anitta", "Raro"), f.playlists.map { it.name }.sorted())
    }

    @Test fun reservedNamesAreSkipped() {
        val lib = many("Rock", 12) + many("Linkin Park", 12)
        val reserved = setOf(SmartMatcher.key("rock"))
        assertEquals(listOf("Linkin Park"), ArtistPlaylists.build(lib, reserved)!!.playlists.map { it.name })
        assertNull(ArtistPlaylists.build(many("Rock", 12), reserved))
    }

    @Test fun sameTrackIdCountsOnce() {
        val one = ct("x", "Solo")
        assertNull(ArtistPlaylists.build(List(20) { one }))
    }

    @Test fun generatedChangesWhenArtistsChange() {
        val g1 = ArtistPlaylists.build(many("Banda A", 10))!!.generated
        val g2 = ArtistPlaylists.build(many("Banda A", 10) + many("Banda B", 10))!!.generated
        assertNotEquals(g1, g2)
    }

    @Test fun appliesAsNewPlaylistsAndNeverRemovesUserTracks() {
        val lib = many("Linkin Park", 11)
        val file = ArtistPlaylists.build(lib)!!
        val first = SmartPlaylists.apply(file, lib, emptyMap(), emptyMap())
        assertTrue(first.results.single().created)
        assertEquals(lib.map { it.numericId }.toSet(), first.results.single().finalIds.toSet())
        val mine = listOf(lib[0].numericId, 777L)
        val second = SmartPlaylists.apply(file, lib, emptyMap(), mapOf("Linkin Park" to mine), mapOf("Linkin Park" to first.results.single().syncedIds))
        assertTrue(second.results.single().addedIds.isEmpty())
        assertEquals(mine, second.results.single().finalIds)
    }

    @Test fun playlistKindIsArtist() {
        assertEquals(CloudHomeLogic.KIND_ARTIST, CloudHomeLogic.playlistKind(false, ArtistPlaylists.ORIGIN))
    }
}
