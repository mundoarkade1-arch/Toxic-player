package com.meuapp.player.cloud

import org.junit.Assert.*
import org.junit.Test

class PlaylistSearchTest {
    private val none = { emptyList<String>() }

    @Test fun nameMatchIgnoresAccentCaseAndPunctuation() {
        assertEquals(PlaylistSearch.BY_NAME, PlaylistSearch.score("charlie brown jr.", "Charlie Brown Jr", none, 30))
        assertEquals(PlaylistSearch.BY_NAME, PlaylistSearch.score("SERTANEJO", "Sertanejo Universitário", none, 30))
        assertEquals(PlaylistSearch.BY_NAME, PlaylistSearch.score("universitario", "Sertanejo Universitário", none, 30))
    }

    @Test fun contentMatchWhenMostTracksAreFromTheArtist() {
        val names = { List(12) { "Charlie Brown Jr." } + List(18) { "Outro" } }   // 12 de 30 = 40%
        assertEquals(PlaylistSearch.BY_CONTENT, PlaylistSearch.score("Charlie Brown Jr", "Rock nacional", names, 30))
    }

    @Test fun fewTracksFromTheArtistDoNotMatch() {
        val names = { List(3) { "Charlie Brown Jr." } + List(27) { "Outro" } }    // 10%
        assertEquals(PlaylistSearch.NO_MATCH, PlaylistSearch.score("Charlie Brown Jr", "Rock nacional", names, 30))
    }

    @Test fun emptyQueryAndEmptyPlaylistNeverMatch() {
        assertEquals(PlaylistSearch.NO_MATCH, PlaylistSearch.score("  ", "Rock", none, 30))
        assertEquals(PlaylistSearch.NO_MATCH, PlaylistSearch.score("...", "Rock", none, 30))
        assertEquals(PlaylistSearch.NO_MATCH, PlaylistSearch.score("rock", "Pop", { listOf("Rock") }, 0))
    }

    @Test fun namesAreOnlyReadWhenNameDidNotMatch() {
        var called = false
        PlaylistSearch.score("rock", "Rock", { called = true; emptyList() }, 30)
        assertFalse(called)
    }

    // ---------- busca inteligente ----------
    private fun rank(q: String, name: String) = PlaylistSearch.nameRank(q, name)

    @Test fun startOfNameFindsPlaylist() {
        assertTrue(rank("ch", "Charlie Brown Jr") > 0)
        assertTrue(rank("char", "Charlie Brown Jr") > 0)
        assertTrue(rank("br", "Charlie Brown Jr") > 0)          // começo de outra palavra
        assertTrue(rank("charlie b", "Charlie Brown Jr") > 0)
    }

    @Test fun wordOrderDoesNotMatter() {
        assertTrue(rank("brown charlie", "Charlie Brown Jr") > 0)
        assertTrue(rank("ch br", "Charlie Brown Jr") > 0)
    }

    @Test fun initialsFindPlaylist() {
        assertTrue(rank("cbj", "Charlie Brown Jr") > 0)
        assertTrue(rank("cb", "Charlie Brown Jr") > 0)
        assertEquals(0, rank("cbx", "Charlie Brown Jr"))
    }

    @Test fun oneTypoIsForgiven() {
        assertTrue(rank("charlei", "Charlie Brown Jr") > 0)     // letras trocadas de lugar
        assertTrue(rank("charli", "Charlie Brown Jr") > 0)      // faltou uma letra
        assertTrue(rank("charlye", "Charlie Brown Jr") > 0)     // uma letra errada
        assertEquals(0, rank("charxxx", "Charlie Brown Jr"))
        assertEquals(0, rank("zeca", "Charlie Brown Jr"))
    }

    @Test fun betterMatchesRankHigher() {
        assertTrue(rank("charlie brown jr", "Charlie Brown Jr") > rank("charlie", "Charlie Brown Jr"))
        assertTrue(rank("charlie", "Charlie Brown Jr") > rank("brown", "Charlie Brown Jr"))
        assertTrue(rank("brown", "Charlie Brown Jr") > rank("arlie", "Charlie Brown Jr"))
    }

    @Test fun contentMatchIgnoresInitialsAndTypos() {
        // "ad" são as iniciais de "Artista desconhecido": não pode puxar playlist por causa disso.
        val names = { List(30) { "Artista desconhecido Álbum desconhecido" } }
        assertEquals(PlaylistSearch.NO_MATCH, PlaylistSearch.score("ad", "Rock", names, 30))
    }

    @Test fun nameMatchBeatsContentMatchInRelevance() {
        val names = { List(30) { "Charlie Brown Jr." } }
        val byName = PlaylistSearch.relevance("charlie", "Charlie Brown Jr", names, 30)
        val byContent = PlaylistSearch.relevance("charlie", "Rock nacional", names, 30)
        assertTrue(byName > byContent)
        assertTrue(byContent > 0)
    }

    @Test fun withinOneCases() {
        assertTrue(PlaylistSearch.withinOne("abc", "abc"))
        assertTrue(PlaylistSearch.withinOne("abc", "abd"))
        assertTrue(PlaylistSearch.withinOne("abc", "ab"))
        assertTrue(PlaylistSearch.withinOne("ab", "abc"))
        assertTrue(PlaylistSearch.withinOne("abcd", "abdc"))
        assertFalse(PlaylistSearch.withinOne("abc", "xyz"))
        assertFalse(PlaylistSearch.withinOne("abc", "a"))
    }
}
