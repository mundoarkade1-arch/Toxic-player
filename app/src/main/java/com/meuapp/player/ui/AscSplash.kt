package com.meuapp.player.ui

import android.os.SystemClock
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Comprimento de cada uma das 72 barras do logo (em pixels de um desenho de 1024), iguais às do ícone do app. */
private val BAR_LEN = floatArrayOf(
        110f, 149f, 183f, 124f, 146f, 170f, 144f, 119f, 144f, 173f, 123f, 127f,
        173f, 178f, 103f, 153f, 181f, 161f, 149f, 172f, 184f, 100f, 182f, 166f,
        124f, 130f, 168f, 176f, 107f, 171f, 181f, 134f, 150f, 157f, 141f, 109f,
        176f, 171f, 130f, 152f, 175f, 151f, 137f, 177f, 163f, 141f, 150f, 192f,
        170f, 115f, 190f, 157f, 133f, 162f, 162f, 159f, 105f, 177f, 185f, 139f,
        168f, 169f, 167f, 131f, 173f, 171f, 150f, 172f, 176f, 165f, 108f, 179f
)

private const val BAR_R0 = 262f      // onde as barras começam (raio, no desenho de 1024)
private const val RING_R = 200f      // raio do anel do botão play
private const val DESIGN_R = 525f    // raio total reservado (barras no máximo da animação cabem aqui)

/**
 * Tela de abertura: o logo (barras em volta + play) fica pulsando como um equalizador enquanto o app carrega.
 * Quando [ready] vira true (e já passou o tempo mínimo), a animação PARA: as barras assentam no desenho
 * parado do logo e a tela some suavemente, mostrando o app por baixo.
 *
 * - [minShowMs]: tempo mínimo na tela, para a animação não piscar quando o app abre rápido.
 * - [maxWaitMs]: trava de segurança; se algo demorar demais, a tela sai sozinha e o app não fica preso.
 */
@Composable
fun AscSplash(ready: Boolean, minShowMs: Long = 1500L, maxWaitMs: Long = 10_000L) {
    // Já pronto na primeira composição (ex.: girou a tela com o app aberto): não repete a animação.
    var gone by remember { mutableStateOf(ready) }
    var done by remember { mutableStateOf(false) }
    val startedAt = remember { SystemClock.elapsedRealtime() }

    LaunchedEffect(ready) {
        if (ready) {
            val wait = minShowMs - (SystemClock.elapsedRealtime() - startedAt)
            if (wait > 0) delay(wait)
            done = true
        }
    }
    LaunchedEffect(Unit) { delay(maxWaitMs); done = true }

    if (!gone) {
        // 1) A animação para: o balanço das barras vai a zero e o logo assenta no desenho parado.
        val amp by animateFloatAsState(if (done) 0f else 1f, tween(500, easing = FastOutSlowInEasing), label = "splashAmp")
        // 2) Depois de assentar, a tela inteira some e é removida.
        val fade by animateFloatAsState(
            targetValue = if (done) 0f else 1f,
            animationSpec = tween(350, delayMillis = 650),
            finishedListener = { if (done) gone = true },
            label = "splashFade"
        )
        val time by rememberInfiniteTransition(label = "splashTime").animateFloat(
            initialValue = 0f,
            targetValue = (2 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
            label = "splashTimeValue"
        )
        Box(
            Modifier
                .fillMaxSize()
                .alpha(fade)
                .background(Brush.radialGradient(listOf(Neon.Glow, Neon.Bg), radius = 1400f))
                .pointerInput(Unit) { detectTapGestures { } },   // engole toques: o app por baixo ainda não está pronto
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(300.dp)) { drawAscLogo(time, amp) }
        }
    }
}

/** Desenha o logo. [amp] 1 = animado, 0 = desenho parado. Fogo: ondas de choque saem do centro e as barras pulam no ritmo. */
private fun DrawScope.drawAscLogo(time: Float, amp: Float) {
    val s = size.minDimension / 2f / DESIGN_R
    val c = center
    val pulse = sin(time) * 0.5f + 0.5f

    // brilho quente atrás de tudo
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Neon.Green.copy(alpha = 0.45f + 0.30f * pulse * amp), Color.Transparent),
            center = c, radius = 520f * s
        ),
        radius = 520f * s, center = c
    )

    // ondas de choque: 3 anéis que saem do disco e somem (batida de música)
    if (amp > 0.01f) {
        val tt = time / (2 * PI).toFloat()
        for (k in 0 until 3) {
            val p = (tt * 2f + k / 3f) % 1f
            drawCircle(
                Neon.Lime.copy(alpha = (1f - p) * 0.55f * amp),
                radius = (RING_R + (DESIGN_R - RING_R) * p) * s, center = c, style = Stroke(6f * s)
            )
        }
    }

    // barras do equalizador (amarelo em cima, laranja no meio, rosa-vermelho embaixo)
    val barBrush = Brush.verticalGradient(
        0f to Neon.Lime, 0.5f to Neon.Green, 1f to Neon.Teal,
        startY = c.y - 454f * s, endY = c.y + 454f * s
    )
    val n = BAR_LEN.size
    for (i in 0 until n) {
        val a = (-90.0 + i * 360.0 / n) * PI / 180.0
        val w1 = sin(time + i * 0.55f) * 0.5f + 0.5f
        val w2 = sin(time * 2f - i * 0.9f) * 0.5f + 0.5f
        val f = 1f + amp * 0.55f * ((w1 * 0.6f + w2 * 0.4f) - 0.5f) * 2f
        val r1 = BAR_R0 + BAR_LEN[i] * f
        val dx = cos(a).toFloat(); val dy = sin(a).toFloat()
        drawLine(
            brush = barBrush,
            start = Offset(c.x + BAR_R0 * s * dx, c.y + BAR_R0 * s * dy),
            end = Offset(c.x + r1 * s * dx, c.y + r1 * s * dy),
            strokeWidth = 15f * s,
            cap = StrokeCap.Round
        )
    }

    // disco cheio de cor (degradê da marca) e o play por cima, na cor do texto sobre o destaque
    val k = 1f + 0.08f * pulse * amp
    drawCircle(
        brush = Brush.linearGradient(
            listOf(Neon.Lime, Neon.Green, Neon.Teal),
            start = Offset(c.x - RING_R * s, c.y - RING_R * s),
            end = Offset(c.x + RING_R * s, c.y + RING_R * s)
        ),
        radius = RING_R * k * s, center = c
    )
    val tri = Path().apply {
        moveTo(c.x + (-66f) * k * s, c.y + (-88f) * k * s)
        lineTo(c.x + 92f * k * s, c.y + (-2f) * k * s)
        lineTo(c.x + (-66f) * k * s, c.y + 86f * k * s)
        close()
    }
    drawPath(tri, Neon.OnGreen)
    drawPath(tri, Neon.OnGreen, style = Stroke(16f * s, join = StrokeJoin.Round))
}
