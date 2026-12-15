package com.meuapp.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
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
    val Bg = Color(0xFFDCE7E5)               // 60%: cinza gelo
    val Glow = Color(0xFFB7CBC6)             // 30%: verde acinzentado (brilho de fundo)
    val Surface = Color(0xFFB7CBC6)          // 30%: verde acinzentado (diálogos, menus e cards)
    val Green = Color(0xFF00B98B)            // 5%: menta (cor de destaque; o nome "Green" ficou para não mexer em 140 usos)
    val Lime = Color(0xFF007F65)             // 5%: verde profundo, ponta escura do degradê da marca
    val Teal = Color(0xFF00B98B)             // reflexos e brilhos (menta; o nome "Teal" ficou para não mexer nos usos)
    val OnGreen = Color(0xFF04211A)          // texto escuro sobre a menta
    val Ink = Color(0xFF0F1F1B)              // texto principal (tema claro)
    val AccentText = Color(0xFF007F65)       // destaque usado COMO TEXTO (a menta pura tem pouco contraste no fundo claro)
    val Danger = Color(0xFFC62839)
    val Glass = Color.White.copy(alpha = 0.45f)
    val Border = Ink.copy(alpha = 0.14f)
    val Dim = Ink.copy(alpha = 0.72f)
    val Faint = Ink.copy(alpha = 0.60f)      // texto pequeno precisa de contraste mínimo

    /** Degradê da marca (menta → verde profundo), usado em botões principais e destaques. */
    val Brand: Brush = Brush.linearGradient(listOf(Green, Lime))
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Neon.Green, onPrimary = Neon.OnGreen,
            secondary = Neon.Lime, onSecondary = Color.White,
            background = Neon.Bg, surface = Neon.Bg,
            onBackground = Neon.Ink, onSurface = Neon.Ink,
            surfaceVariant = Neon.Surface, onSurfaceVariant = Neon.Dim,
            outline = Neon.Ink.copy(alpha = 0.35f),
            outlineVariant = Neon.Ink.copy(alpha = 0.15f),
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
    val top = if (strong) 0.75f else 0.60f
    val bottom = if (strong) 0.45f else 0.30f
    val shine = if (strong) 0.60f else 0.45f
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
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.95f), Color.Transparent), startX = r, endX = size.width - r),
                    Offset(r, 1.2f), Offset(size.width - r, 1.2f), strokeWidth = 1.6f
                )
            }
        }
        .border(
            1.dp,
            Brush.linearGradient(listOf(Color.White.copy(alpha = 0.90f), Neon.Ink.copy(alpha = 0.06f), Neon.Ink.copy(alpha = 0.06f), Color.White.copy(alpha = 0.60f))),
            s
        )
}

/** Fundo "aurora": brilhos suaves de cor sobre o preto. [glow] normalmente vem da capa da música. */
fun Modifier.aurora(glow: Color): Modifier = this
    .background(Neon.Bg)
    .drawBehind {
        drawRect(
            Brush.radialGradient(
                listOf(glow.copy(alpha = 0.55f), Color.Transparent),
                center = Offset(size.width * 0.12f, 0f), radius = size.width * 1.25f
            )
        )
        drawRect(
            Brush.radialGradient(
                listOf(Neon.Teal.copy(alpha = 0.30f), Color.Transparent),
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
        titleContentColor = Neon.Ink,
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
