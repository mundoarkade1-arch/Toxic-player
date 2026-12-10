package com.meuapp.player.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meuapp.player.PlayerViewModel
import com.meuapp.player.ai.AiUiState

/**
 * "Playlist com IA": o usuário descreve o que quer ouvir, a IA sugere músicas DA BIBLIOTECA e o usuário aprova.
 * Nada é criado antes de tocar em "Criar".
 */
@Composable
internal fun AiPlaylistDialog(vm: PlayerViewModel, onClose: () -> Unit) {
    var request by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var doneMsg by remember { mutableStateOf<String?>(null) }
    val st = vm.aiState
    LaunchedEffect(st) { if (st is AiUiState.Ready) name = st.name }
    val close = { vm.aiReset(); onClose() }

    val done = doneMsg
    if (done != null) {
        GlassDialog(
            onDismissRequest = close,
            title = { Text("Pronto", fontWeight = FontWeight.Bold) },
            text = { Text(done, fontSize = 15.sp) },
            confirmButton = { TextButton(onClick = close) { Text("Fechar", color = Neon.Green, fontWeight = FontWeight.Bold) } }
        )
        return
    }

    GlassDialog(
        onDismissRequest = { if (st !is AiUiState.Working) close() },
        title = { Text(if (st is AiUiState.Ready) "Sugestão da IA" else "Playlist com IA", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                when (st) {
                    is AiUiState.Ready -> {
                        OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text("Nome da playlist") })
                        if (st.reason.isNotBlank()) Text(st.reason, fontSize = 14.sp)
                        Text("${st.lines.size} músicas da sua biblioteca. Só viram playlist se você tocar em Criar.", fontSize = 12.sp, color = Neon.Dim)
                        st.lines.forEach { Text(it, fontSize = 12.sp, color = Neon.Dim, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    }
                    is AiUiState.Working -> {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Neon.Green)
                            Text("A IA está escolhendo as músicas...", fontSize = 14.sp)
                        }
                    }
                    else -> {
                        Text("Descreva o que você quer ouvir. A IA escolhe entre as músicas que você já tem.", fontSize = 13.sp, color = Neon.Dim)
                        OutlinedTextField(
                            value = request, onValueChange = { request = it }, minLines = 2,
                            label = { Text("Ex.: músicas tristes dos anos 2000") }
                        )
                        if (st is AiUiState.Error) Text(st.message, fontSize = 13.sp, color = Color(0xFFFF8A80))
                    }
                }
            }
        },
        confirmButton = {
            when (st) {
                is AiUiState.Ready -> TextButton(onClick = { doneMsg = vm.aiApprove(name) }) { Text("Criar", color = Neon.Green, fontWeight = FontWeight.Bold) }
                is AiUiState.Working -> {}
                else -> TextButton(onClick = { vm.aiSuggest(request) }) { Text("Sugerir", color = Neon.Green, fontWeight = FontWeight.Bold) }
            }
        },
        dismissButton = {
            when (st) {
                is AiUiState.Working -> {}
                is AiUiState.Ready -> TextButton(onClick = { vm.aiReset() }) { Text("Outro pedido") }
                else -> TextButton(onClick = close) { Text("Cancelar") }
            }
        }
    )
}

/** Ajustes > Assistente de IA: estado da chave, colar uma chave própria (opcional) e testar. */
@Composable
internal fun AiSettingsPage(vm: PlayerViewModel) {
    var key by remember { mutableStateOf("") }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            when (vm.aiKeySource) {
                2 -> "Usando a chave que você colou neste aparelho."
                1 -> "Usando a IA do app, sem precisar de chave. Já está pronto para usar."
                else -> "A IA do app está indisponível. Cole uma chave sua abaixo."
            },
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold
        )
        Text(
            "A IA só sugere playlists a partir das músicas que você já tem. Nada é criado, apagado ou mudado sem você tocar em Criar. " +
                "Para usar: Biblioteca > Playlists > Nova playlist > Playlist com IA. " +
                "Sem chave própria, os pedidos passam pelo servidor do app, que só conta o uso do dia (não guarda o conteúdo) e tem um limite diário; " +
                "com a sua chave você não depende desse limite.",
            fontSize = 12.sp, color = Neon.Dim
        )
        OutlinedTextField(
            value = key, onValueChange = { key = it }, singleLine = true,
            label = { Text("Colar chave da IA (opcional)") }, visualTransformation = PasswordVisualTransformation()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { vm.aiSaveKey(key); key = "" }, enabled = key.isNotBlank()) { Text("Salvar chave", color = Neon.Green, fontWeight = FontWeight.Bold) }
            if (vm.aiKeySource == 2) TextButton(onClick = { vm.aiClearKey() }) { Text("Remover a minha") }
        }
        GhostButton("Testar a IA", Modifier.fillMaxWidth()) { vm.aiTest() }
        if (vm.aiTestMessage.isNotBlank()) Text(vm.aiTestMessage, fontSize = 14.sp)
        Text("Organizar gêneros", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(
            "A IA descobre o gênero de cada artista que ainda não tem gênero (Funk, Sertanejo, Rock...). " +
                "Ela recebe só os NOMES dos artistas, nunca o áudio, e o resultado fica guardado neste aparelho. " +
                "Isso roda sozinho quando você abre o app e aparece artista novo; o botão abaixo só força agora. " +
                "Se o limite grátis acabar, ela para e tenta de novo na próxima vez.",
            fontSize = 12.sp, color = Neon.Dim
        )
        if (vm.genreArtistCount > 0) Text("${vm.genreArtistCount} artistas já organizados.", fontSize = 13.sp)
        if (vm.genreWorking) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp, color = Neon.Green)
                Text(vm.genreMessage, fontSize = 14.sp)
            }
            GhostButton("Parar", Modifier.fillMaxWidth()) { vm.stopOrganizeGenres() }
        } else {
            GhostButton("Organizar gêneros", Modifier.fillMaxWidth()) { vm.organizeGenres() }
            if (vm.genreMessage.isNotBlank()) Text(vm.genreMessage, fontSize = 14.sp)
        }
    }
}
