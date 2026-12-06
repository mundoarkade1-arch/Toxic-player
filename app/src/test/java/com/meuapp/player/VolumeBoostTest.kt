package com.meuapp.player

import com.meuapp.player.audio.AudioFx
import com.meuapp.player.audio.DspCore
import com.meuapp.player.audio.DspEngine
import com.meuapp.player.audio.DspParams
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/** "Volume acima de 100%": ganho digital extra, sempre dentro do limitador, que não é mexido pelos presets. */
class VolumeBoostTest {
    private val sr = 48000

    @After fun volta() { AudioFx.setBoost(100f); AudioFx.resetAll() }

    private fun render(p: DspParams, x: FloatArray): FloatArray {
        val core = DspCore().also { it.configure(sr, 2); it.params = p }
        val out = x.copyOf(); var pos = 0; val frames = out.size / 2
        while (pos < frames) {
            val n = minOf(1024, frames - pos)
            val c = out.copyOfRange(pos * 2, (pos + n) * 2); core.process(c, n); c.copyInto(out, pos * 2); pos += n
        }
        return out
    }

    private fun rmsDb(x: FloatArray, from: Int): Double {
        var s = 0.0; var n = 0
        for (i in from until x.size) { s += x[i].toDouble().pow(2); n++ }
        return 10 * log10(max(s / n, 1e-14))
    }

    /** Música fraca: ruído suave + dois tons (grave e voz), sem picos altos. */
    private fun fraca(): FloatArray {
        val rnd = Random(3)
        val x = FloatArray(sr * 3 * 2)
        for (n in 0 until sr * 3) {
            val v = (0.02 * rnd.nextGaussian() + 0.05 * sin(2 * PI * 110.0 * n / sr) + 0.03 * sin(2 * PI * 1500.0 * n / sr)).toFloat()
            x[2 * n] = v; x[2 * n + 1] = v
        }
        return x
    }

    private fun gritada(): FloatArray {
        val rnd = Random(4)
        val x = FloatArray(sr * 3 * 2)
        for (n in 0 until sr * 3) {
            val v = (0.9 * sin(2 * PI * 80.0 * n / sr) + 0.3 * rnd.nextGaussian()).coerceIn(-1.0, 1.0).toFloat()
            x[2 * n] = v; x[2 * n + 1] = v
        }
        return x
    }

    @Test fun ganhoSobeNaMedidaPedidaEmMusicaFraca() {
        val x = fraca()
        for (db in listOf(3f, 6f, 9f)) {
            val y = render(DspParams(enabled = false, boostDb = db), x)
            val got = rmsDb(y, sr) - rmsDb(x, sr)
            assertEquals("+$db dB pedidos", db.toDouble(), got, 0.6)
        }
    }

    @Test fun nuncaPassaDoTetoDeSegurancaMesmoComAChaveGeralDesligada() {
        val ceil = 10.0.pow(-1.0 / 20.0) + 1e-4
        for (enabled in listOf(false, true)) {
            for (db in listOf(6f, 12f)) {
                val y = render(DspParams(enabled = enabled, limOn = false, boostDb = db), gritada())
                for (v in y) {
                    assertTrue("valor inválido", v.isFinite())
                    assertTrue("estourou o teto com enabled=$enabled boost=$db: $v", abs(v) <= ceil)
                }
            }
        }
    }

    @Test fun semGanhoOSomNaoMuda() {
        val x = fraca()
        val a = render(DspParams(enabled = false), x)
        val b = render(DspParams(enabled = false, boostDb = 0f), x)
        for (i in a.indices) assertEquals(a[i], b[i], 0f)
    }

    @Test fun controleSegueAFaixaDe100a400PorCento() {
        AudioFx.setBoost(100f); assertEquals(0f, AudioFx.boostDb(), 0.001f)
        AudioFx.setBoost(200f); assertEquals(6.02f, AudioFx.boostDb(), 0.02f)
        AudioFx.setBoost(400f); assertEquals("400% = teto de +12 dB", 12f, AudioFx.boostDb(), 0.02f)
        AudioFx.setBoost(50f); assertEquals("abaixo de 100% vale 100%", 100f, AudioFx.boostPct, 0f)
        AudioFx.setBoost(9999f); assertEquals("acima de 400% vale 400%", 400f, AudioFx.boostPct, 0f)
        AudioFx.setBoost(Float.NaN); assertEquals(100f, AudioFx.boostPct, 0f)
    }

    @Test fun motorRecebeOGanhoNaHora() {
        AudioFx.setBoost(250f)
        assertEquals(AudioFx.boostDb(), DspEngine.core.params.boostDb, 0.001f)
        AudioFx.setBoost(100f)
        assertEquals(0f, DspEngine.core.params.boostDb, 0f)
    }

    @Test fun presetEResetNaoMexemNoVolumeAcimaDe100() {
        AudioFx.setBoost(300f)
        AudioFx.applyPreset("Bass"); assertEquals(300f, AudioFx.boostPct, 0f)
        assertTrue(AudioFx.applyCarPreset("Toxic Fone · Grave Extremo")); assertEquals(300f, AudioFx.boostPct, 0f)
        assertEquals("o motor continua com o ganho", AudioFx.boostDb(), DspEngine.core.params.boostDb, 0.001f)
        AudioFx.resetAll(); assertEquals(300f, AudioFx.boostPct, 0f)
        assertTrue("exportar não leva o ganho junto", !AudioFx.exportCurrent().contains("boost"))
    }
}
