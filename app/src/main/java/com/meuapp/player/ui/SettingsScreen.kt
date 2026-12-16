package com.meuapp.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meuapp.player.PlayerViewModel

/**
 * Ajustes: no topo o cartão "Tema do app" (Escuro, Claro ou Invertido, cada um com prévia) e depois 3 itens: Conta do Google, Áudio e equalizador e "App e dados".
 * "App e dados" (página 7) junta: Assistente de IA (6), Buscas sem resultado (8), Privacidade (janela), Sincronização e
 * armazenamento (4) e Atualização do app (3). O voltar das páginas 3, 4, 6 e 8 leva para a 7; das demais, para a principal.
 * As músicas salvas no aparelho ficam na aba Biblioteca. [startPage] abre direto numa página.
 */
@Composable
fun SettingsScreen(vm: PlayerViewModel, granted: Boolean, askPerm: () -> Unit, startPage: Int = 0) {
    var page by remember(startPage) { mutableIntStateOf(startPage) }
    var askClear by remember { mutableStateOf(false) }
    var clearDone by remember { mutableStateOf(false) }
    BackHandler(enabled = page != 0) { page = parentPage(page) }
    if (page == 0) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PageHeader("ASC MUSIC", "Ajustes")
            ThemeChoice()
            SettingsRow(Icons.Rounded.Cloud, "Conta do Google", if (vm.cloud.connected) "Conectado: ${vm.cloud.accountEmail.ifBlank { "conta Google" }}" else "Entrar com o Google", false) { page = 1 }
            SettingsRow(Icons.Rounded.Tune, "Áudio e equalizador", "Equalizador, dinâmica, efeitos e presets", false) { page = 2 }
            SettingsRow(Icons.Rounded.Apps, "App e dados", "Assistente de IA, buscas sem resultado, privacidade, sincronização e atualização", vm.update != null) { page = 7 }
        }
    } else {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.padding(start = 8.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { page = parentPage(page) }) { Icon(Icons.Rounded.ArrowBack, "Voltar para Ajustes", tint = Neon.Green) }
                Text(when (page) { 1 -> "Conta do Google"; 2 -> "Áudio e equalizador"; 4 -> "Sincronização e armazenamento"; 6 -> "Assistente de IA"; 8 -> "Buscas sem resultado"; 7 -> "App e dados"; else -> "Atualização do app" }, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (page) {
                    1 -> Box(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp)) { CloudSettings(vm) }
                    2 -> MesaScreen(vm)
                    6 -> AiSettingsPage(vm)
                    8 -> SearchMissesPage(vm)
                    7 -> Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SettingsRow(Icons.Rounded.AutoAwesome, "Assistente de IA", if (vm.aiKeySource != 0) "Pronto: sugere playlists e você aprova" else "Falta a chave da IA", false) { page = 6 }
                        SettingsRow(
                            Icons.Rounded.Search, "Buscas sem resultado",
                            if (vm.searchMisses.isEmpty()) "O que você procurou e o app não achou" else "${vm.searchMisses.size} buscas anotadas", false
                        ) { page = 8 }
                        SettingsRow(Icons.Rounded.Lock, "Privacidade", "Apagar o que o app aprendeu sobre o que você ouve", false) { askClear = true }
                        SettingsRow(Icons.Rounded.Build, "Sincronização e armazenamento", "Sincronizar, cache e downloads", false) { page = 4 }
                        SettingsRow(Icons.Rounded.SystemUpdate, "Atualização do app", "Versão instalada e novas versões", vm.update != null) { page = 3 }
                    }
                    4 -> Box(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp)) { CloudSettings(vm, advanced = true) }
                    else -> UpdateScreen(vm)
                }
            }
        }
    }
    if (askClear) {
        GlassDialog(
            onDismissRequest = { askClear = false },
            title = { Text("Apagar o que o app aprendeu?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Isso apaga o histórico de escuta e o gosto aprendido, só neste aparelho. Suas playlists, suas favoritas e suas músicas não são apagadas. O app começa a aprender de novo do zero.", fontSize = 14.sp)
            },
            confirmButton = {
                TextButton(onClick = { vm.clearListeningHistory(); askClear = false; clearDone = true }) {
                    Text("Apagar", color = Neon.Green, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { askClear = false }) { Text("Cancelar") } }
        )
    }
    if (clearDone) {
        GlassDialog(
            onDismissRequest = { clearDone = false },
            title = { Text("Pronto", fontWeight = FontWeight.Bold) },
            text = { Text("O histórico de escuta foi apagado.", fontSize = 14.sp) },
            confirmButton = { TextButton(onClick = { clearDone = false }) { Text("Fechar", color = Neon.Green, fontWeight = FontWeight.Bold) } }
        )
    }
}

/** Para onde o voltar leva: IA (6), buscas sem resultado (8), sincronização (4) e atualização (3) voltam para "App e dados" (7); o resto, para Ajustes. */
private fun parentPage(page: Int): Int = if (page == 3 || page == 4 || page == 6 || page == 8) 7 else 0

@Composable
private fun SettingsRow(icon: ImageVector, title: String, sub: String, badge: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().glass(20.dp).clickable(onClick = onClick).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).clip(CircleShape).background(Neon.Green.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Neon.Green)
        }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(sub, fontSize = 12.sp, color = Neon.Dim)
        }
        if (badge) Box(Modifier.padding(end = 8.dp).size(9.dp).clip(CircleShape).background(Neon.Lime))
        Icon(Icons.Rounded.ChevronRight, null, tint = Neon.Dim)
    }
}

/**
 * Cartão "Tema do app": três prévias (Escuro, Claro e Invertido). Tocar numa prévia troca o tema na hora.
 * A escolha fica guardada no aparelho (`ThemeMode`).
 */
@Composable
private fun ThemeChoice() {
    val context = LocalContext.current
    val current = ThemeMode.option
    Column(Modifier.fillMaxWidth().glass(20.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(Neon.Green.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Palette, null, tint = Neon.Green)
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text("Tema do app", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("${current.label}: ${current.hint}", fontSize = 12.sp, color = Neon.Dim)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (option in AppThemeOption.values()) {
                ThemePreviewOption(option, option == current, Modifier.weight(1f)) { ThemeMode.setOption(context, option) }
            }
        }
    }
}

/**
 * Uma prévia de tema: uma telinha desenhada com as cores do próprio tema (fundo, cartão, botão de destaque) e o nome embaixo.
 * As cores da prévia vêm da paleta do tema mostrado; o anel e o selo de "escolhido" usam as cores do tema atual, para sempre aparecerem.
 */
@Composable
private fun ThemePreviewOption(option: AppThemeOption, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val p = option.palette
    val frame = RoundedCornerShape(14.dp)
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(frame)
                .background(p.bg)
                .border(if (selected) 2.5.dp else 1.dp, if (selected) Neon.Green else Neon.Border, frame)
                .padding(8.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(Modifier.fillMaxWidth(0.5f).height(6.dp).clip(CircleShape).background(p.ink.copy(alpha = 0.75f)))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(p.surface).padding(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(Modifier.size(16.dp).clip(CircleShape).background(p.green))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.width(26.dp).height(4.dp).clip(CircleShape).background(p.ink.copy(alpha = 0.8f)))
                        Box(Modifier.width(18.dp).height(3.dp).clip(CircleShape).background(p.ink.copy(alpha = 0.45f)))
                    }
                }
                Box(
                    Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(7.dp)).background(p.green),
                    contentAlignment = Alignment.Center
                ) {
                    Box(Modifier.width(26.dp).height(3.dp).clip(CircleShape).background(p.onGreen.copy(alpha = 0.9f)))
                }
            }
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd).size(20.dp).clip(CircleShape).background(Neon.Green),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Check, null, tint = Neon.OnGreen, modifier = Modifier.size(14.dp))
                }
            }
        }
        Text(option.label, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold, color = Neon.Ink)
    }
}
