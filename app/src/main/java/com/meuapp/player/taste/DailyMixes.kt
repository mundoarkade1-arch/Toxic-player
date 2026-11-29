package com.meuapp.player.taste

/** Um mix pronto. [keys] são chaves de música ("c:<idDoDrive>") já na ordem final. [hue] é a cor do cartão (0..360). */
data class DailyMix(val id: String, val title: String, val subtitle: String, val keys: List<String>, val hue: Float)

/**
 * Mixes automáticos da tela inicial, SEM internet e SEM IA. Lógica pura, sem Android.
 * Usa só o que o app já sabe: histórico de escuta, perfil de gosto e o motor de recomendação.
 *  - "Mix do dia": o seu gosto, com um pouco de novidade. Muda a cada dia.
 *  - "Descubra": só artistas que você ainda não ouviu, em estilos que você gosta.
 *  - "Sua manhã/tarde/noite/madrugada": o que você mais ouve nesse período do dia.
 * Cada mix só aparece se tiver músicas suficientes (nunca mostra lista pequena ou vazia).
 */
object DailyMixes {
    const val ID_MIX = "mix"
    const val ID_DISCOVER = "discover"
    const val ID_DAYPART = "daypart"

    const val MIN_MIX = 10
    const val MIN_DISCOVER = 8
    const val MIN_DAYPART = 6
    /** Escutas mínimas no período para a música contar como "do período". */
    const val MIN_PLAYS_IN_PART = 2

    private const val DAY_MS = 86_400_000L

    fun build(
        candidates: List<Candidate>,
        profile: UserTasteProfile,
        history: Map<String, HistoryEntry>,
        now: Long,
        hour: Int,
        limit: Int = 40
    ): List<DailyMix> {
        if (candidates.isEmpty()) return emptyList()
        val out = ArrayList<DailyMix>()
        // O motor usa o número do dia como semente: o mesmo dia dá o mesmo mix; outro dia, outro.
        val engine = MusicRecommendationEngine(now / DAY_MS)

        // 1) Mix do dia.
        val daily = engine.recommend(candidates, profile, history, now, limit, emptySet(), 0.15, 3)
        val dailyKeys = daily.map { it.key }.toSet()
        if (daily.size >= MIN_MIX) {
            val sub = if (profile.isEmpty) "Músicas variadas da sua biblioteca" else "Feito com o que você mais ouve"
            out += DailyMix(ID_MIX, "Mix do dia", sub, daily.map { it.key }, 150f)
        }

        // 2) Descubra: só quem o perfil ainda não conhece. Sem histórico não há como saber o que é novo.
        if (!profile.isEmpty) {
            val found = engine.recommend(candidates, profile, history, now, 30, dailyKeys, 1.0, 2)
                .filter { it.isDiscovery }
            if (found.size >= MIN_DISCOVER) {
                out += DailyMix(ID_DISCOVER, "Descubra", "Artistas novos no estilo que você gosta", found.map { it.key }, 285f)
            }
        }

        // 3) Período do dia.
        val part = DayPart.of(hour)
        val inLibrary = candidates.map { it.key }.toHashSet()
        val ranked = history.values
            .filter { e -> e.key in inLibrary && e.dayParts.size == DayPart.COUNT && e.dayParts[part] >= MIN_PLAYS_IN_PART }
            .mapNotNull { e ->
                val total = e.dayParts.sum()
                val share = e.dayParts[part].toDouble() / total
                if (share < 0.5) null                          // "mais do que você ouve neste período"
                else e to (e.dayParts[part] * share + e.score() * 0.1)
            }
            .sortedByDescending { it.second }
        val perArtist = HashMap<String, Int>()
        val keys = ArrayList<String>()
        for ((e, _) in ranked) {
            if (keys.size >= limit) break
            val a = UserTasteProfile.norm(e.artist)
            val used = perArtist[a] ?: 0
            if (used >= 3) continue
            perArtist[a] = used + 1
            keys += e.key
        }
        if (keys.size >= MIN_DAYPART) {
            out += DailyMix(ID_DAYPART, DayPart.title(part), "Mais do que você ouve ${DayPart.label(part)}", keys, partHue(part))
        }
        return out
    }

    private fun partHue(part: Int): Float = when (part) { 1 -> 45f; 2 -> 20f; 3 -> 235f; else -> 265f }
}
