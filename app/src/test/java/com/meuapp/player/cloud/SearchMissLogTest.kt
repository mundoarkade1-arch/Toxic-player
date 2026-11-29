package com.meuapp.player.cloud

import org.junit.Assert.*
import org.junit.Test

class SearchMissLogTest {
    @Test fun recordsNewAndSumsTheSameTextIgnoringAccentCaseAndSpaces() {
        var l = SearchMissLog.record(emptyList(), "Charlie  Brown Jr", 100L)
        l = SearchMissLog.record(l, "charlie brown jr", 200L)
        l = SearchMissLog.record(l, "  CHARLIÉ BROWN JR ", 300L)
        assertEquals(1, l.size)
        assertEquals(3, l[0].count)
        assertEquals(300L, l[0].lastMs)
        assertEquals("CHARLIÉ BROWN JR", l[0].text)   // fica a última grafia digitada
    }

    @Test fun ignoresBlankAndTooShortSearches() {
        val empty = emptyList<SearchMissLog.Entry>()
        assertEquals(empty, SearchMissLog.record(empty, "", 1L))
        assertEquals(empty, SearchMissLog.record(empty, "   ", 1L))
        assertEquals(empty, SearchMissLog.record(empty, "a", 1L))
        assertEquals(1, SearchMissLog.record(empty, "ab", 1L).size)
    }

    @Test fun cutsLongTextAndDoesNotChangeTheOldList() {
        val old = listOf(SearchMissLog.Entry("x1", 1, 1L))
        val l = SearchMissLog.record(old, "a".repeat(200), 2L)
        assertEquals(1, old.size)
        assertEquals(SearchMissLog.MAX_TEXT, l.last().text.length)
    }

    @Test fun keepsOnlyTheMostRecentEntries() {
        var l = emptyList<SearchMissLog.Entry>()
        for (i in 1..(SearchMissLog.MAX_ENTRIES + 5)) l = SearchMissLog.record(l, "busca $i", i.toLong())
        assertEquals(SearchMissLog.MAX_ENTRIES, l.size)
        assertFalse(l.any { it.text == "busca 1" })
        assertTrue(l.any { it.text == "busca ${SearchMissLog.MAX_ENTRIES + 5}" })
    }

    @Test fun sortedAndTextPutTheMostSearchedFirst() {
        var l = SearchMissLog.record(emptyList(), "rara", 1L)
        l = SearchMissLog.record(l, "comum", 2L)
        l = SearchMissLog.record(l, "comum", 3L)
        l = SearchMissLog.record(l, "nova", 4L)
        assertEquals(listOf("comum", "nova", "rara"), SearchMissLog.sorted(l).map { it.text })
        assertEquals("comum (2 vezes)\nnova\nrara", SearchMissLog.toText(l))
    }

    @Test fun jsonRoundTripAndBadText() {
        val l = listOf(SearchMissLog.Entry("skate", 2, 500L), SearchMissLog.Entry("funk antigo", 1, 600L))
        assertEquals(l, SearchMissLog.fromJson(SearchMissLog.toJson(l)))
        assertTrue(SearchMissLog.fromJson("lixo").isEmpty())
        assertTrue(SearchMissLog.fromJson(null).isEmpty())
        assertTrue(SearchMissLog.fromJson("[{\"t\":\"a\",\"n\":1},{\"n\":3}]").isEmpty())
    }
}
