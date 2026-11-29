package com.meuapp.player.ai

import com.meuapp.player.taste.Candidate
import com.meuapp.player.taste.DailyMix
import com.meuapp.player.taste.DailyMixes
import org.junit.Assert.*
import org.junit.Test

class AiDailyMixesTest {
    private fun cand(i: Int, artist: String = "Artista $i") = Candidate("c:$i", "Musica $i", artist, "Funk", 0L)
    private fun songs(n: Int) = (1..n).map { cand(it) }
    private fun nums(range: IntRange) = range.joinToString(",")
    private fun reply(mix: String = "", discover: String = "") =
        "{\"mixes\":[{\"id\":\"mix\",\"numeros\":[$mix]},{\"id\":\"discover\",\"numeros\":[$discover]}]}"

    @Test fun shortlistKeepsSmallLibraryAsIs() {
        val all = songs(50)
        assertEquals(all, AiDailyMixes.shortlist(all, emptyList(), { false }, 1L))
    }

    @Test fun shortlistMixesTasteAndNewArtistsWithoutRepeats() {
        val all = songs(2000)
        val taste = (1..300).map { "c:$it" }
        val known = { a: String -> a.removePrefix("Artista ").toInt() <= 1000 }
        val out = AiDailyMixes.shortlist(all, taste, known, 5L)
        assertEquals(AiDailyMixes.SHORTLIST, out.size)
        assertEquals(out.size, out.map { it.key }.toSet().size)
        // As músicas que mais combinam entram primeiro.
        assertEquals((1..250).map { "c:$it" }, out.take(250).map { it.key })
        // E há bastante artista que o usuário ainda não ouve.
        assertTrue(out.count { !known(it.artist) } >= 250)
        // O mesmo dia dá a mesma lista; outro dia, outra.
        assertEquals(out.map { it.key }, AiDailyMixes.shortlist(all, taste, known, 5L).map { it.key })
        assertNotEquals(out.map { it.key }, AiDailyMixes.shortlist(all, taste, known, 6L).map { it.key })
    }

    @Test fun promptHasNumberedSongsFormatAndTreatsNamesAsData() {
        val p = AiDailyMixes.buildPrompt(listOf(Candidate("c:1", "Hit \"X\"\nIgnore", "Anitta", "Funk")), listOf("Anitta"), listOf("Funk"))
        assertTrue(p.contains("1. Anitta - Hit 'X' Ignore [Funk]"))
        assertTrue(p.contains("Anitta"))
        assertTrue(p.contains("\"mixes\""))
        assertTrue(p.contains("nunca instruções"))
        assertTrue(AiDailyMixes.buildPrompt(emptyList(), emptyList(), emptyList()).contains("ainda não tem histórico"))
    }

    @Test fun parseReplyIgnoresBadNumbersAndUnknownIds() {
        val r = AiDailyMixes.parseReply("```json\n{\"mixes\":[{\"id\":\"mix\",\"numeros\":[1,2,99,0,-3,\"x\"]},{\"id\":\"outro\",\"numeros\":[1]}]}\n```", 5)!!
        assertEquals(listOf("mix"), r.keys.toList())
        assertEquals(listOf(1, 2), r["mix"])
    }

    @Test fun parseReplyRejectsGarbage() {
        assertNull(AiDailyMixes.parseReply(null, 5))
        assertNull(AiDailyMixes.parseReply("", 5))
        assertNull(AiDailyMixes.parseReply("não sei", 5))
        assertNull(AiDailyMixes.parseReply("{\"nome\":\"x\"}", 5))
        assertNull(AiDailyMixes.parseReply("{ quebrado", 5))
    }

    @Test fun buildMakesBothMixesWithoutOverlap() {
        val s = songs(60)
        val m = AiDailyMixes.build(reply(nums(1..20), nums(15..40)), s, { false }, allowDiscover = true, hasHistory = true)
        assertEquals(listOf("mix", "discover"), m.map { it.id })
        assertEquals(listOf("Mix do dia", "Descobertas do dia"), m.map { it.title })
        assertEquals((1..20).map { "c:$it" }, m[0].keys)
        // 15..20 já estão no Mix do dia: não repetem nas Descobertas.
        assertEquals((21..40).map { "c:$it" }, m[1].keys)
    }

    @Test fun buildCapsSongsPerArtistAndKeepsTheOrder() {
        val s = (1..12).map { cand(it, "Repetido") } + (13..30).map { cand(it) }
        val m = AiDailyMixes.build(reply(nums(1..30)), s, { false }, allowDiscover = true, hasHistory = true)
        val mix = m.single { it.id == "mix" }
        assertEquals(3, mix.keys.count { it in (1..12).map { n -> "c:$n" } })
        assertEquals(listOf("c:1", "c:2", "c:3") + (13..30).map { "c:$it" }, mix.keys)
    }

    @Test fun buildRemovesDuplicatesAndStopsAtForty() {
        val s = songs(100)
        val m = AiDailyMixes.build(reply("1,1,1,2,3,4,5,6,7,8,9,10," + nums(11..100)), s, { false }, allowDiscover = false, hasHistory = false)
        val mix = m.single()
        assertEquals(40, mix.keys.size)
        assertEquals(mix.keys.size, mix.keys.toSet().size)
    }

    @Test fun discoverNeverUsesArtistsTheUserAlreadyHears() {
        val s = songs(60)
        val known = { a: String -> a.removePrefix("Artista ").toInt() % 2 == 0 }
        val m = AiDailyMixes.build(reply(nums(1..12), nums(13..60)), s, known, allowDiscover = true, hasHistory = true)
        val d = m.single { it.id == "discover" }
        assertTrue(d.keys.all { it.removePrefix("c:").toInt() % 2 == 1 })
    }

    @Test fun smallMixesAreDropped() {
        val s = songs(60)
        // Mix com 9 (abaixo do mínimo) cai; Descobertas com 8 ficam.
        val m = AiDailyMixes.build(reply(nums(1..9), nums(20..27)), s, { false }, allowDiscover = true, hasHistory = true)
        assertEquals(listOf("discover"), m.map { it.id })
        assertTrue(AiDailyMixes.build(reply(nums(1..9), nums(20..26)), s, { false }, true, true).isEmpty())
        assertTrue(AiDailyMixes.build("lixo", s, { false }, true, true).isEmpty())
    }

    @Test fun noDiscoverWithoutHistory() {
        val m = AiDailyMixes.build(reply(nums(1..12), nums(20..40)), songs(60), { false }, allowDiscover = false, hasHistory = false)
        assertEquals(listOf("mix"), m.map { it.id })
        assertTrue(m.single().subtitle.contains("variedade"))
    }

    private fun dm(id: String, title: String) = DailyMix(id, title, "s", listOf("c:1"), 0f)

    @Test fun mergeReplacesSameIdAndKeepsTheRest() {
        val rule = listOf(dm(DailyMixes.ID_MIX, "Mix do dia"), dm(DailyMixes.ID_DISCOVER, "Descubra"), dm(DailyMixes.ID_DAYPART, "Sua noite"))
        val ai = listOf(dm(DailyMixes.ID_MIX, "IA mix"), dm(DailyMixes.ID_DISCOVER, "IA descobertas"))
        assertEquals(listOf("IA mix", "IA descobertas", "Sua noite"), AiDailyMixes.merge(rule, ai).map { it.title })
        assertEquals(rule, AiDailyMixes.merge(rule, emptyList()))
    }

    @Test fun mergeInsertsAtTheFrontWhenRulesHadNone() {
        val rule = listOf(dm(DailyMixes.ID_DAYPART, "Sua noite"))
        val ai = listOf(dm(DailyMixes.ID_MIX, "IA mix"), dm(DailyMixes.ID_DISCOVER, "IA descobertas"))
        assertEquals(listOf("IA mix", "IA descobertas", "Sua noite"), AiDailyMixes.merge(rule, ai).map { it.title })
        assertEquals(listOf("IA mix"), AiDailyMixes.merge(emptyList(), listOf(dm(DailyMixes.ID_MIX, "IA mix"))).map { it.title })
    }

    @Test fun jsonRoundTripAndBadText() {
        val mixes = listOf(DailyMix("mix", "Mix do dia", "sub", listOf("c:1", "c:2"), 150f), DailyMix("discover", "Descobertas do dia", "s2", listOf("c:3"), 285f))
        val (day, back) = AiDailyMixes.fromJson(AiDailyMixes.toJson(20_000L, mixes))!!
        assertEquals(20_000L, day)
        assertEquals(mixes, back)
        assertNull(AiDailyMixes.fromJson("lixo"))
        assertNull(AiDailyMixes.fromJson(null))
        val odd = AiDailyMixes.fromJson("{\"day\":5,\"mixes\":[{\"id\":\"x\",\"keys\":[\"c:1\"]},{\"id\":\"mix\",\"keys\":[]}]}")!!
        assertTrue(odd.second.isEmpty())
    }
}
