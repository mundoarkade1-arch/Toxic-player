package com.meuapp.player.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.meuapp.player.PlayerViewModel
import com.meuapp.player.cloud.SearchMissLog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ajustes > App e dados > Buscas sem resultado: o que você procurou e o app não achou. Só neste aparelho. */
@Composable
fun SearchMissesPage(vm: PlayerViewModel) {
    val list = remember(vm.searchMisses) { SearchMissLog.sorted(vm.searchMisses) }
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var askClear by remember { mutableStateOf(false) }
    val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale("pt", "BR")) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            "Quando você busca algo e o app não acha nada, ele anota aqui. Serve para você ver o que falta na sua biblioteca. " +
                "A lista fica só neste aparelho.",
            fontSize = 12.sp, color = Neon.Dim
        )
        if (list.isEmpty()) {
            Text("Nenhuma busca sem resultado ainda.", fontSize = 14.sp)
        } else {
            Text("${list.size} ${if (list.size == 1) "busca" else "buscas"} sem resultado", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            GhostButton(if (copied) "Lista copiada" else "Copiar a lista", Modifier.fillMaxWidth()) {
                clipboard.setText(AnnotatedString(SearchMissLog.toText(list)))
                copied = true
            }
            for (e in list) {
                Row(Modifier.fillMaxWidth().glass(16.dp).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(e.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            (if (e.count == 1) "1 vez" else "${e.count} vezes") + " · última: " + fmt.format(Date(e.lastMs)),
                            fontSize = 12.sp, color = Neon.Dim
                        )
                    }
                }
            }
            GhostButton("Apagar a lista", Modifier.fillMaxWidth()) { askClear = true }
        }
        Spacer(Modifier.height(16.dp))
    }
    if (askClear) {
        GlassDialog(
            onDismissRequest = { askClear = false },
            title = { Text("Apagar a lista de buscas?", fontWeight = FontWeight.Bold) },
            text = { Text("Isso apaga só este relatório, neste aparelho. Suas músicas e playlists não são mexidas.", fontSize = 14.sp) },
            confirmButton = {
                TextButton(onClick = { vm.clearSearchMisses(); askClear = false; copied = false }) {
                    Text("Apagar", color = Neon.Green, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { askClear = false }) { Text("Cancelar") } }
        )
    }
}
