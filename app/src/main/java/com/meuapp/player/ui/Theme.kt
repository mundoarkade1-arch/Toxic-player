package com.meuapp.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** TOKENS DE DESIGN: para trocar as cores do app inteiro, mude só aqui. */
object Neon {
    val Bg = Color(0xFF10131C)               // 60%: preto azulado
    val Glow = Color(0xFF252B38)             // 30%: grafite azulado (brilho de fundo)
    val Surface = Color(0xFF252B38)          // 30%: grafite azulado (diálogos, menus e cards)
    val Green = Color(0xFFFF1744)            // 10%: vermelho neon (cor de destaque; o nome "Green" ficou para não mexer em 140 usos)
    val Lime = Color(0xFFFF5C7A)             // vermelho neon claro, ponta do degradê da marca
    val Teal = Color(0xFFFF1744)             // reflexos e brilhos (vermelho neon; o nome "Teal" ficou para não mexer nos usos)
    val OnGreen = Color(0xFFFFFFFF)          // texto branco sobre o vermelho neon
    val Danger = Color(0xFFFF5C6C)
    val Glass = Color(0xFFB8C4E0).copy(alpha = 0.07f)
    val Border = Color(0xFFB8C4E0).copy(alpha = 0.14f)
    val Dim = Color.White.copy(alpha = 0.65f)
    val Faint = Color.White.copy(alpha = 0.50f)   // subiu de 0.38: texto pequeno precisa de contraste mínimo 4,5:1

    /** Degradê da marca (vermelho neon → vermelho claro), usado em botões principais e destaques. */
    val Brand: Brush = Brush.linearGradient(listOf(Green, Lime))
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Neon.Green, onPrimary = Neon.OnGreen,
            secondary = Neon.Lime, onSecondary = Neon.OnGreen,
            background = Neon.Bg, surface = Neon.Bg,
            onBackground = Color.White, onSurface = Color.White,
            surfaceVariant = Neon.Surface, onSurfaceVariant = Neon.Dim,
            outline = Color.White.copy(alpha = 0.28f),
            outlineVariant = Color.White.copy(alpha = 0.12f),
            error = Neon.Danger
        ),
        content = content
    )
}

/**
 * Efeito "vidro líquido" (estilo Apple): vidro translúcido com brilho especular curvo no canto de cima,
 * reflexo verde embaixo à direita, filete de luz na borda de cima e borda que acende nos cantos.
 * Tudo desenhado em degradês (sem desfoque do fundo), então é leve em qualquer celular.
 */
fun Modifier.glass(radius: Dp = 24.dp, strong: Boolean = false): Modifier {
    val s = RoundedCornerShape(radius)
    val top = if (strong) 0.20f else 0.13f
    val bottom = if (strong) 0.08f else 0.04f
    val shine = if (strong) 0.26f else 0.18f
    return this.clip(s)
        .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = top), Color.White.copy(alpha = bottom))), s)
        .drawBehind {
            val r = radius.toPx()
            val big = maxOf(size.width, size.height)
            // Brilho especular: uma "poça" de luz no canto de cima à esquerda.
            drawRect(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = shine), Color.Transparent),
                    center = Offset(size.width * 0.14f, -size.height * 0.10f), radius = big * 0.75f
                )
            )
            // Reflexo da cor da marca no canto de baixo à direita, como luz atravessando o líquido.
            drawRect(
                Brush.radialGradient(
                    listOf(Neon.Teal.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.96f, size.height * 1.05f), radius = big * 0.65f
                )
            )
            // Filete de luz na borda de cima.
            if (size.width > r * 2.5f) {
                drawLine(
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent), startX = r, endX = size.width - r),
                    Offset(r, 1.2f), Offset(size.width - r, 1.2f), strokeWidth = 1.6f
                )
            }
        }
        .border(
            1.dp,
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.48f), Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.05f), Color.White.copy(alpha = 0.26f))),
            s
        )
}

/** Fundo "aurora": brilhos suaves de cor sobre o preto. [glow] normalmente vem da capa da música. */
fun Modifier.aurora(glow: Color): Modifier = this
    .background(Neon.Bg)
    .drawBehind {
        drawRect(
            Brush.radialGradient(
                listOf(glow.copy(alpha = 0.85f), Color.Transparent),
                center = Offset(size.width * 0.12f, 0f), radius = size.width * 1.25f
            )
        )
        drawRect(
            Brush.radialGradient(
                listOf(Neon.Teal.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(size.width * 1.0f, size.height * 0.72f), radius = size.width * 1.0f
            )
        )
        drawRect(
            Brush.radialGradient(
                listOf(Neon.Glow.copy(alpha = 0.60f), Color.Transparent),
                center = Offset(size.width * 0.05f, size.height), radius = size.width * 0.8f
            )
        )
    }

/** Diálogo no estilo do app (mesmos parâmetros do AlertDialog padrão). */
@Composable
internal fun GlassDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        dismissButton = dismissButton,
        title = title,
        text = text,
        shape = RoundedCornerShape(28.dp),
        containerColor = Neon.Surface,
        titleContentColor = Color.White,
        textContentColor = Neon.Dim
    )
}

/** Menu suspenso no estilo do app. */
@Composable
internal fun GlassMenu(expanded: Boolean, onDismissRequest: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = Modifier.background(Neon.Surface),
        content = content
    )
}
