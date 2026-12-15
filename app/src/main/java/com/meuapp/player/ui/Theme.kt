package com.meuapp.player.ui

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

/**
 * Tema escolhido pela pessoa em Ajustes. O padrão é o ESCURO (menta + cinza azulado).
 * `dark` é um estado do Compose: quando muda, as telas que leem `Neon.*` se redesenham sozinhas.
 */
object ThemeMode {
    private const val PREFS = "asc_theme"
    private const val KEY_DARK = "dark"

    var dark by mutableStateOf(true)
        private set
    private var loaded = false

    /** Lê a escolha guardada (uma vez). Sem escolha guardada, fica escuro. */
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        dark = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DARK, true)
    }

    /** Troca o tema e guarda a escolha. */
    fun set(context: Context, value: Boolean) {
        dark = value
        loaded = true
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_DARK, value).apply()
    }
}

/**
 * TOKENS DE DESIGN: para trocar as cores do app inteiro, mude só aqui.
 * Cada cor tem o valor ESCURO (padrão) e o CLARO; o nome é o mesmo nos dois, então nenhuma tela precisa mudar.
 */
object Neon {
    val Bg: Color get() = if (ThemeMode.dark) Color(0xFF263B43) else Color(0xFFDCE7E5)          // 60%: azul acinzentado / cinza gelo
    val Glow: Color get() = if (ThemeMode.dark) Color(0xFF405A62) else Color(0xFFB7CBC6)        // 30%: cinza petróleo / verde acinzentado (brilho de fundo)
    val Surface: Color get() = if (ThemeMode.dark) Color(0xFF405A62) else Color(0xFFB7CBC6)     // 30%: diálogos, menus e cards
    val Green: Color get() = if (ThemeMode.dark) Color(0xFF00D6A3) else Color(0xFF00B98B)       // menta (cor de destaque; o nome "Green" ficou para não mexer em 140 usos)
    val Lime: Color get() = if (ThemeMode.dark) Color(0xFF70F0C5) else Color(0xFF007F65)        // escuro: menta claro; claro: verde profundo (ponta do degradê da marca)
    val Teal: Color get() = if (ThemeMode.dark) Color(0xFF00D6A3) else Color(0xFF00B98B)        // reflexos e brilhos (o nome "Teal" ficou para não mexer nos usos)
    val OnGreen: Color get() = Color(0xFF04211A)                                                 // texto escuro sobre a menta (vale nos dois temas)
    val Ink: Color get() = if (ThemeMode.dark) Color(0xFFF2F8F7) else Color(0xFF0F1F1B)         // texto principal
    val AccentText: Color get() = if (ThemeMode.dark) Color(0xFF70F0C5) else Color(0xFF007F65)  // destaque usado COMO TEXTO (contraste bom no fundo de cada tema)
    val Danger: Color get() = if (ThemeMode.dark) Color(0xFFFF6B7A) else Color(0xFFC62839)
    val Glass: Color get() = if (ThemeMode.dark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.45f)
    val Border: Color get() = Ink.copy(alpha = if (ThemeMode.dark) 0.20f else 0.14f)
    val Dim: Color get() = Ink.copy(alpha = 0.72f)
    val Faint: Color get() = Ink.copy(alpha = 0.60f)                                             // texto pequeno precisa de contraste mínimo

    /** Degradê da marca (menta → ponta do tema), usado em botões principais e destaques. */
    val Brand: Brush get() = Brush.linearGradient(listOf(Green, Lime))
}

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    ThemeMode.load(LocalContext.current)
    val dark = ThemeMode.dark
    val colors = if (dark) {
        darkColorScheme(
            primary = Neon.Green, onPrimary = Neon.OnGreen,
            secondary = Neon.Lime, onSecondary = Neon.OnGreen,
            background = Neon.Bg, surface = Neon.Bg,
            onBackground = Neon.Ink, onSurface = Neon.Ink,
            surfaceVariant = Neon.Surface, onSurfaceVariant = Neon.Dim,
            outline = Neon.Ink.copy(alpha = 0.35f),
            outlineVariant = Neon.Ink.copy(alpha = 0.15f),
            error = Neon.Danger
        )
    } else {
        lightColorScheme(
            primary = Neon.Green, onPrimary = Neon.OnGreen,
            secondary = Neon.Lime, onSecondary = Color.White,
            background = Neon.Bg, surface = Neon.Bg,
            onBackground = Neon.Ink, onSurface = Neon.Ink,
            surfaceVariant = Neon.Surface, onSurfaceVariant = Neon.Dim,
            outline = Neon.Ink.copy(alpha = 0.35f),
            outlineVariant = Neon.Ink.copy(alpha = 0.15f),
            error = Neon.Danger
        )
    }
    // Barra de cima e de baixo do sistema acompanham o tema (ícones claros no escuro, escuros no claro).
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = Neon.Bg.toArgb()
                window.navigationBarColor = Neon.Bg.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(colorScheme = colors, content = content)
}

/**
 * Efeito "vidro líquido" (estilo Apple): vidro translúcido com brilho especular curvo no canto de cima,
 * reflexo verde embaixo à direita, filete de luz na borda de cima e borda que acende nos cantos.
 * Tudo desenhado em degradês (sem desfoque do fundo), então é leve em qualquer celular.
 * No tema escuro o vidro é bem mais fraco (branco com pouca força), senão o painel ficaria claro demais.
 */
fun Modifier.glass(radius: Dp = 24.dp, strong: Boolean = false): Modifier {
    val s = RoundedCornerShape(radius)
    val dark = ThemeMode.dark
    val top = if (dark) (if (strong) 0.16f else 0.10f) else (if (strong) 0.75f else 0.60f)
    val bottom = if (dark) (if (strong) 0.08f else 0.04f) else (if (strong) 0.45f else 0.30f)
    val shine = if (dark) (if (strong) 0.16f else 0.11f) else (if (strong) 0.60f else 0.45f)
    val tealGlow = if (dark) 0.14f else 0.16f
    val line = if (dark) 0.40f else 0.95f
    val edgeTop = if (dark) 0.30f else 0.90f
    val edgeMid = if (dark) 0.05f else 0.06f
    val edgeEnd = if (dark) 0.16f else 0.60f
    val edgeMidColor = if (dark) Color.White else Neon.Ink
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
                    listOf(Neon.Teal.copy(alpha = tealGlow), Color.Transparent),
                    center = Offset(size.width * 0.96f, size.height * 1.05f), radius = big * 0.65f
                )
            )
            // Filete de luz na borda de cima.
            if (size.width > r * 2.5f) {
                drawLine(
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = line), Color.Transparent), startX = r, endX = size.width - r),
                    Offset(r, 1.2f), Offset(size.width - r, 1.2f), strokeWidth = 1.6f
                )
            }
        }
        .border(
            1.dp,
            Brush.linearGradient(listOf(Color.White.copy(alpha = edgeTop), edgeMidColor.copy(alpha = edgeMid), edgeMidColor.copy(alpha = edgeMid), Color.White.copy(alpha = edgeEnd))),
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
