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
 * Cores de um tema. Cada tema tem a sua paleta; `Neon` (mais abaixo) lê a paleta do tema escolhido.
 * [green] é a cor de destaque (botões, ícones ativos); [onGreen] é o texto que fica POR CIMA dela.
 */
class ThemePalette(
    val bg: Color,          // 60%: fundo
    val glow: Color,        // 30%: brilho de fundo
    val surface: Color,     // 30%: diálogos, menus e cards
    val green: Color,       // 10%: destaque
    val lime: Color,        // ponta do degradê da marca
    val teal: Color,        // reflexos e brilhos
    val onGreen: Color,     // texto sobre o destaque
    val ink: Color,         // texto principal
    val accentText: Color,  // destaque usado COMO TEXTO (contraste bom no fundo do tema)
    val danger: Color
)

/**
 * Os três temas do app. O padrão é o ESCURO (fundo preto). Cores quentes e vivas: laranja fogo, amarelo e vermelho.
 * - Escuro: fundo preto, destaque laranja fogo.
 * - Claro: fundo creme quente, destaque laranja fogo.
 * - Invertido: os papéis trocam: o laranja vira o fundo e o preto vira o destaque.
 */
enum class AppThemeOption(val label: String, val hint: String, val palette: ThemePalette) {
    DARK(
        "Escuro", "Padrão: fundo preto com laranja fogo",
        ThemePalette(
            bg = Color(0xFF000000), glow = Color(0xFF7A1D00), surface = Color(0xFF2B0F05),
            green = Color(0xFFFF5A1F), lime = Color(0xFFFFC21A), teal = Color(0xFFFF2E63),
            onGreen = Color(0xFF140400), ink = Color(0xFFFFFFFF), accentText = Color(0xFFFF8A3D), danger = Color(0xFFFF2D55)
        )
    ),
    LIGHT(
        "Claro", "Fundo creme quente com laranja fogo",
        ThemePalette(
            bg = Color(0xFFFFF1DD), glow = Color(0xFFFFC27A), surface = Color(0xFFFFDDB0),
            green = Color(0xFFFF4E00), lime = Color(0xFFFFA800), teal = Color(0xFFE6194B),
            onGreen = Color(0xFF1A0600), ink = Color(0xFF1F0A02), accentText = Color(0xFFC23A00), danger = Color(0xFFC4122F)
        )
    ),
    INVERTED(
        "Invertido", "Fundo laranja fogo e destaque preto",
        ThemePalette(
            bg = Color(0xFFFF5A1F), glow = Color(0xFFFFA23D), surface = Color(0xFFFF7A2E),
            green = Color(0xFF000000), lime = Color(0xFF2A1208), teal = Color(0xFF2A1208),
            onGreen = Color(0xFFFFE9CC), ink = Color(0xFF000000), accentText = Color(0xFF000000), danger = Color(0xFF8A0014)
        )
    )
}

/**
 * Tema escolhido pela pessoa em Ajustes. O padrão é o ESCURO.
 * `option` é um estado do Compose: quando muda, as telas que leem `Neon.*` se redesenham sozinhas.
 */
object ThemeMode {
    private const val PREFS = "asc_theme"
    private const val KEY_DARK = "dark"       // escolha antiga (escuro/claro); só é lida se ainda não existir KEY_OPTION
    private const val KEY_OPTION = "option"   // escolha atual: DARK, LIGHT ou INVERTED

    var option by mutableStateOf(AppThemeOption.DARK)
        private set
    private var loaded = false

    /** True só no tema Escuro. Claro e Invertido têm fundo claro (vidro, barras do sistema e textos seguem isso). */
    val dark: Boolean get() = option == AppThemeOption.DARK

    /** Lê a escolha guardada (uma vez). Sem escolha guardada, fica escuro. Quem já tinha escolhido Claro/Escuro mantém a escolha. */
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = prefs.getString(KEY_OPTION, null)
        option = AppThemeOption.values().firstOrNull { it.name == saved }
            ?: if (prefs.getBoolean(KEY_DARK, true)) AppThemeOption.DARK else AppThemeOption.LIGHT
    }

    /** Troca o tema e guarda a escolha. */
    fun setOption(context: Context, value: AppThemeOption) {
        option = value
        loaded = true
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_OPTION, value.name).apply()
    }

    /** Atalho antigo (escuro/claro). */
    fun set(context: Context, value: Boolean) = setOption(context, if (value) AppThemeOption.DARK else AppThemeOption.LIGHT)
}

/**
 * TOKENS DE DESIGN: para trocar as cores do app inteiro, mude só as paletas em [AppThemeOption].
 * O nome é o mesmo nos três temas, então nenhuma tela precisa mudar.
 */
object Neon {
    private val p: ThemePalette get() = ThemeMode.option.palette

    val Bg: Color get() = p.bg                    // 60%: fundo
    val Glow: Color get() = p.glow                // 30%: brilho de fundo
    val Surface: Color get() = p.surface          // 30%: diálogos, menus e cards
    val Green: Color get() = p.green              // destaque (o nome "Green" ficou para não mexer em 140 usos)
    val Lime: Color get() = p.lime                // ponta do degradê da marca
    val Teal: Color get() = p.teal                // reflexos e brilhos (o nome "Teal" ficou para não mexer nos usos)
    val OnGreen: Color get() = p.onGreen          // texto sobre o destaque (escuro no Escuro/Claro, claro no Invertido)
    val Ink: Color get() = p.ink                  // texto principal
    val AccentText: Color get() = p.accentText    // destaque usado COMO TEXTO (contraste bom no fundo de cada tema)
    val Danger: Color get() = p.danger
    val Glass: Color get() = if (ThemeMode.dark) Neon.Green.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.45f)
    val Border: Color get() = Ink.copy(alpha = if (ThemeMode.dark) 0.20f else 0.14f)
    val Dim: Color get() = Ink.copy(alpha = 0.86f)
    val Faint: Color get() = Ink.copy(alpha = 0.72f)                                             // texto pequeno precisa de contraste mínimo

    /** Degradê da marca (destaque → ponta do tema), usado em botões principais e destaques. */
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
        // Claro e Invertido: fundo claro. No Claro o texto sobre o secundário é branco; no Invertido, o texto sobre o destaque já é claro.
        lightColorScheme(
            primary = Neon.Green, onPrimary = Neon.OnGreen,
            secondary = Neon.Lime, onSecondary = if (ThemeMode.option == AppThemeOption.LIGHT) Color.White else Neon.OnGreen,
            background = Neon.Bg, surface = Neon.Bg,
            onBackground = Neon.Ink, onSurface = Neon.Ink,
            surfaceVariant = Neon.Surface, onSurfaceVariant = Neon.Dim,
            outline = Neon.Ink.copy(alpha = 0.35f),
            outlineVariant = Neon.Ink.copy(alpha = 0.15f),
            error = Neon.Danger
        )
    }
    // Barra de cima e de baixo do sistema acompanham o tema (ícones claros no escuro, escuros no claro e no invertido).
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
    val tealGlow = if (dark) 0.30f else 0.16f
    val line = if (dark) 0.40f else 0.95f
    val edgeTop = if (dark) 0.30f else 0.90f
    val edgeMid = if (dark) 0.05f else 0.06f
    val edgeEnd = if (dark) 0.16f else 0.60f
    val edgeMidColor = if (dark) Color.White else Neon.Ink
    return this.clip(s)
        .background(if (dark) Brush.verticalGradient(listOf(Neon.Green.copy(alpha = if (strong) 0.34f else 0.24f), Neon.Teal.copy(alpha = if (strong) 0.20f else 0.12f))) else Brush.verticalGradient(listOf(Color.White.copy(alpha = top), Color.White.copy(alpha = bottom))), s)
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
                listOf(glow.copy(alpha = 0.70f), Color.Transparent),
                center = Offset(size.width * 0.12f, 0f), radius = size.width * 1.25f
            )
        )
        drawRect(
            Brush.radialGradient(
                listOf(Neon.Teal.copy(alpha = 0.42f), Color.Transparent),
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
