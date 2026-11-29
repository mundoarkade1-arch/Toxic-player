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
}
