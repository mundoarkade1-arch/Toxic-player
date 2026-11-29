package com.meuapp.player.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.meuapp.player.CoverLoader
import com.meuapp.player.Track
import com.meuapp.player.cloud.CloudStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Uma foto para artista, álbum ou pasta: pega a capa da PRIMEIRA música da lista que tiver capa (não precisa ser
 * "a foto do artista"). Se ainda nenhuma tem capa no aparelho, pede ao app para buscar as das primeiras músicas no
 * Drive e mostra quando chegar. Enquanto não há foto, mostra [fallback] (a inicial do nome, um ícone...).
 * O formato (círculo, quadrado arredondado) vem do [modifier] de quem chama.
 */
@Composable
internal fun FirstCover(
    tracks: List<Track>, modifier: Modifier = Modifier, coverPx: Int = 256,
    fallback: @Composable BoxScope.() -> Unit
) {
    var pick by remember(tracks) { mutableStateOf<Track?>(null) }
    val retry = if (pick == null) CoverLoader.version else -1
    LaunchedEffect(tracks, retry) {
        val found = withContext(Dispatchers.IO) {
            tracks.firstOrNull { t ->
                val id = t.cloudId
                id == null || CloudStorage.coverFile(id).let { f -> f.exists() && f.length() > 0L }
            }
        }
        pick = found
        if (found == null) {
            val ask = withContext(Dispatchers.IO) {
                tracks.asSequence().mapNotNull { it.cloudId }.filter { id -> !CloudStorage.coverFile(id).exists() }.take(6).toList()
            }
            ask.forEach { CoverLoader.request(it) }
        }
    }
    val cover = rememberCover(pick, coverPx).value
    Box(modifier, contentAlignment = Alignment.Center) {
        if (cover != null) Image(cover.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else fallback()
    }
}
