package com.meuapp.player

import com.meuapp.player.audio.AudioFx
import com.meuapp.player.audio.DspCore
import com.meuapp.player.audio.DspEngine
import com.meuapp.player.audio.PresetLibrary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** A biblioteca de presets (carro, fone e caixa) carrega, tem nomes únicos e não estoura o som. */
class PresetLibraryTest {
    private val sr = 48000

    private fun musicaQuente(): FloatArray {
        val rnd = Random(11); var lp = 0.0
        val x = FloatArray(sr * 3 * 2)
        for (n in 0 until sr * 3) {
            lp += (rnd.nextGaussian() * 0.25 - lp) * 0.05
            val kick = 0.6 * sin(2 * PI * 50.0 * n / sr) * (if ((n % (sr / 2)) < sr / 5) 1.0 else 0.2)
            val v = (lp * 1.6 + kick + rnd.nextGaussian() * 0.03).coerceIn(-1.0, 1.0).toFloat()
            x[2 * n] = v; x[2 * n + 1] = v
        }
        return x
    }

    @Test fun cadaGrupoTemPresets() {
        assertTrue(PresetLibrary.CARRO.size >= 10)
        assertTrue(PresetLibrary.FONE.size >= 6)
        assertTrue(PresetLibrary.CAIXA.size >= 6)
        for (c in PresetLibrary.Cat.values()) assertTrue(PresetLibrary.byCat(c).isNotEmpty())
    }

    @Test fun nomesSaoUnicosECabemNoLimite() {
        val names = PresetLibrary.ALL.map { it.name }
        assertEquals("nomes repetidos", names.size, names.toSet().size)
        for (n in names) assertTrue("$n: nome grande demais", n.length <= 60)
        for (e in PresetLibrary.ALL) assertTrue("${e.name}: sem descrição", e.info.isNotBlank())
    }

    @Test fun todosCarregamEFicamAtivos() {
        for (e in PresetLibrary.ALL) {
            AudioFx.resetAll()
            assertTrue("${e.name} deve aplicar", AudioFx.applyCarPreset(e.name))
            assertTrue("${e.name}: chave geral ligada", AudioFx.enabled)
            assertTrue("${e.name}: tem filtros", AudioFx.filters.isNotEmpty())
            assertTrue("${e.name}: deve ficar ATIVO", AudioFx.isActive(e.name))
            assertEquals(e.name, "Preset carregado com sucesso.", AudioFx.importJson(e.json))
        }
    }

    @Test fun nenhumPresetEstoura() {
        val x = musicaQuente()
        for (e in PresetLibrary.ALL) {
            AudioFx.resetAll(); AudioFx.applyCarPreset(e.name)
            val p = DspEngine.core.params
            val core = DspCore().also { it.configure(sr, 2); it.params = p }
            val ceil = Math.pow(10.0, p.limCeilingDb / 20.0) + 1e-4
            val out = x.copyOf(); var pos = 0; val frames = out.size / 2
            while (pos < frames) {
                val n = minOf(1024, frames - pos)
                val c = out.copyOfRange(pos * 2, (pos + n) * 2); core.process(c, n); c.copyInto(out, pos * 2); pos += n
            }
            for (v in out) {
                assertTrue("${e.name}: valor inválido", v.isFinite())
                assertTrue("${e.name}: estourou o teto: $v", abs(v) <= ceil)
            }
        }
    }

    // ---------- Regras da biblioteca refeita ----------

    /** Música "de verdade" a cerca de -18 dB RMS: ruído rosado grosseiro, bumbo e voz. */
    private fun musicaNormal(): FloatArray {
        val rnd = Random(21); var lp = 0.0
        val x = FloatArray(sr * 4 * 2)
        for (n in 0 until sr * 4) {
            lp += (rnd.nextGaussian() * 0.25 - lp) * 0.05
            val t = n.toDouble() / sr; val beat = (t % 0.5) / 0.5
            val kick = 0.8 * sin(2 * PI * (48.0 + 40.0 * Math.exp(-beat * 20.0)) * t) * Math.exp(-beat * 6.0)
            val vox = 0.12 * sin(2 * PI * 220.0 * t) + 0.08 * sin(2 * PI * 1800.0 * t)
            val v = (lp * 0.5 + kick * 0.6 + vox).toFloat()
            x[2 * n] = v; x[2 * n + 1] = v
        }
        var s = 0.0; for (v in x) s += v.toDouble() * v
        val g = (Math.pow(10.0, -18.0 / 20.0) / Math.sqrt(s / x.size)).toFloat()
        for (i in x.indices) x[i] = (x[i] * g).coerceIn(-1f, 1f)
        return x
    }

    private fun render(p: com.meuapp.player.audio.DspParams, x: FloatArray): FloatArray {
        val core = DspCore().also { it.configure(sr, 2); it.params = p }
        val out = x.copyOf(); var pos = 0; val frames = out.size / 2
        while (pos < frames) {
            val n = minOf(1024, frames - pos)
            val c = out.copyOfRange(pos * 2, (pos + n) * 2); core.process(c, n); c.copyInto(out, pos * 2); pos += n
        }
        return out
    }

    /** Volume percebido: RMS depois de tirar o grave que o aparelho não toca (caixa 100 Hz, carro 55 Hz, fone 30 Hz). */
    private fun percebido(x: FloatArray, cutHz: Double): Double {
        val c = com.meuapp.player.audio.BiquadCoef.design(com.meuapp.player.audio.EqFilter(com.meuapp.player.audio.FilterType.HIGH_PASS, cutHz.toFloat(), 0f, 0.7071f), sr.toDouble())
        var s = 0.0; var n = 0
        for (ch in 0 until 2) {
            var z1 = 0.0; var z2 = 0.0; var i = ch
            while (i < x.size) {
                val v = x[i].toDouble(); val o = c.b0 * v + z1
                z1 = c.b1 * v - c.a1 * o + z2; z2 = c.b2 * v - c.a2 * o
                if (i > sr * 2) { s += o * o; n++ }
                i += 2
            }
        }
        return 10 * Math.log10(Math.max(s / n, 1e-14))
    }

    @Test fun nenhumPresetDeixaOSomMaisBaixoQueOOriginal() {
        val x = musicaNormal()
        for (e in PresetLibrary.ALL) {
            val cut = when { e.name.contains("Caixa") -> 100.0; e.name.contains("Carro") -> 55.0; else -> 30.0 }
            AudioFx.resetAll(); assertTrue(AudioFx.applyCarPreset(e.name))
            val y = render(DspEngine.core.params, x)
            val delta = percebido(y, cut) - percebido(x, cut)
            assertTrue("${e.name}: ficou mais baixo que o original (${"%.1f".format(delta)} dB)", delta >= 1.0)
        }
    }

    @Test fun presetsDeGraveExtremoUsamPreAmpPositivo() {
        for (c in PresetLibrary.Cat.values()) {
            val e = PresetLibrary.byCat(c).firstOrNull { it.name.endsWith("Grave Extremo") }
            assertTrue("${c.label}: falta o Grave Extremo", e != null)
            AudioFx.resetAll(); assertTrue(AudioFx.applyCarPreset(e!!.name))
            assertTrue("${e.name}: pré-amp tem que ser positivo (era ${AudioFx.preamp})", AudioFx.preamp >= 6f)
        }
    }

    @Test fun cadaCategoriaTemOsEstilosBasicos() {
        for (c in PresetLibrary.Cat.values()) {
            val nomes = PresetLibrary.byCat(c).map { it.name }
            for (estilo in listOf("Grave Extremo", "Grave Forte + Voz", "Tudo Forte e Equilibrado", "Qualidade Hi-Fi", "Volume Baixo")) {
                assertTrue("${c.label}: falta \"$estilo\"", nomes.any { it.contains(estilo) })
            }
            for (n in nomes) assertTrue("$n: nome fora do padrão da categoria", n.startsWith("Toxic ${c.label} · "))
        }
    }

    @Test fun nomeDaBibliotecaVenceONomeAntigoQuandoRepete() {
        val nome = "Toxic Carro · Grave Forte + Voz"
        AudioFx.resetAll(); assertTrue(AudioFx.applyCarPreset(nome))
        val aplicado = AudioFx.exportCurrent()
        AudioFx.resetAll(); AudioFx.importJson(PresetLibrary.json(nome)!!)
        assertEquals(AudioFx.exportCurrent(), aplicado)
    }
}
