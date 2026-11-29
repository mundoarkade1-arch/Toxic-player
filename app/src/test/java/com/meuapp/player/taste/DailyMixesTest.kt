package com.meuapp.player.taste

import org.junit.Assert.*
import org.junit.Test

class DailyMixesTest {
    private val day = 86_400_000L
    private val now = 1_000 * day

    private fun cand(i: Int, artist: String, genre: String = "") = Candidate("c:$i", "Musica $i", artist, genre)

    private fun heard(key: String, artist: String, parts: List<Int> = DayPart.EMPTY, completes: Int = 3) =
        HistoryEntry(key, key, artist, plays = completes, completes = completes, lastPlayedAt = now - 10 * day, dayParts = parts)

    private fun profileOf(entries: List<HistoryEntry>, genre: String = "Rock") =
        UserTasteProfile.build(entries, { genre }, now)

    @Test fun emptyLibraryGivesNoMixes() =
        assertTrue(DailyMixes.build(emptyList(), profileOf(emptyList()), emptyMap(), now, 9).isEmpty())

    @Test fun coldStartGivesOnlyMixDoDia() {
        val cands = (1..30).map { cand(it, "Art${it % 10}") }
        val r = DailyMixes.build(cands, profileOf(emptyList()), emptyMap(), now, 9)
        assertEquals(listOf(DailyMixes.ID_MIX), r.map { it.id })
        assertEquals("Músicas variadas da sua biblioteca", r[0].subtitle)
    }

    @Test fun tooFewSongsGivesNoMix() {
        val cands = (1..5).map { cand(it, "Art$it") }
        assertTrue(DailyMixes.build(cands, profileOf(emptyList()), emptyMap(), now, 9).isEmpty())
    }

    @Test fun descubraHasOnlyNewArtistsAndNoRepeatsFromMixDoDia() {
        val known = (1..12).map { cand(it, "Conhecido${it % 3}", "Rock") }
        val fresh = (101..160).map { cand(it, "Novo${it}", "Rock") }
        val entries = (1..12).map { heard("c:$it", "Conhecido${it % 3}") }
        val r = DailyMixes.build(known + fresh, profileOf(entries), entries.associateBy { it.key }, now, 9)
        val mix = r.first { it.id == DailyMixes.ID_MIX }
        val disc = r.first { it.id == DailyMixes.ID_DISCOVER }
        assertTrue(disc.keys.size >= DailyMixes.MIN_DISCOVER)
        assertTrue(disc.keys.all { it.removePrefix("c:").toInt() >= 101 })      // só artistas que nunca tocaram
        assertTrue(disc.keys.none { it in mix.keys })                           // não repete o Mix do dia
    }

    @Test fun noDescubraWithoutHistory() {
        val cands = (1..30).map { cand(it, "Art$it", "Rock") }
        assertTrue(DailyMixes.build(cands, profileOf(emptyList()), emptyMap(), now, 9).none { it.id == DailyMixes.ID_DISCOVER })
    }

    @Test fun morningMixUsesOnlyWhatIsHeardMostlyInTheMorning() {
        val cands = (1..20).map { cand(it, "Art${it % 5}") }
        val morning = (1..8).map { heard("c:$it", "Art${it % 5}", listOf(0, 4, 1, 0)) }
        val night = (9..14).map { heard("c:$it", "Art${it % 5}", listOf(0, 0, 0, 5)) }
        val all = morning + night
        val r = DailyMixes.build(cands, profileOf(all), all.associateBy { it.key }, now, 8)
        val m = r.first { it.id == DailyMixes.ID_DAYPART }
        assertEquals("Sua manhã", m.title)
        assertEquals("Mais do que você ouve de manhã", m.subtitle)
        assertEquals(morning.map { it.key }.toSet(), m.keys.toSet())
    }

    @Test fun samePeopleAtNightGetNightMixInstead() {
        val cands = (1..20).map { cand(it, "Art${it % 5}") }
        val night = (1..8).map { heard("c:$it", "Art${it % 5}", listOf(0, 0, 0, 6)) }
        val r = DailyMixes.build(cands, profileOf(night), night.associateBy { it.key }, now, 21)
        assertEquals("Sua noite", r.first { it.id == DailyMixes.ID_DAYPART }.title)
        assertTrue(DailyMixes.build(cands, profileOf(night), night.associateBy { it.key }, now, 8).none { it.id == DailyMixes.ID_DAYPART })
    }

    @Test fun dayPartMixNeedsEnoughSongsAndRespectsArtistCap() {
        val cands = (1..20).map { cand(it, "Mesmo") }
        val few = (1..4).map { heard("c:$it", "Mesmo", listOf(0, 5, 0, 0)) }
        assertTrue(DailyMixes.build(cands, profileOf(few), few.associateBy { it.key }, now, 9).none { it.id == DailyMixes.ID_DAYPART })
        val many = (1..10).map { heard("c:$it", "Mesmo", listOf(0, 5, 0, 0)) }
        // Um artista só: o limite de 3 por artista deixa o mix curto demais, então ele não aparece.
        assertTrue(DailyMixes.build(cands, profileOf(many), many.associateBy { it.key }, now, 9).none { it.id == DailyMixes.ID_DAYPART })
    }

    @Test fun sameDayGivesSameMix() {
        val cands = (1..40).map { cand(it, "Art${it % 8}", "Rock") }
        val e = (1..10).map { heard("c:$it", "Art${it % 8}") }
        val a = DailyMixes.build(cands, profileOf(e), e.associateBy { it.key }, now, 9)
        val b = DailyMixes.build(cands, profileOf(e), e.associateBy { it.key }, now, 9)
        assertEquals(a, b)
    }
}
