package com.meuapp.player

import android.app.Application
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import android.provider.MediaStore.Audio.Media
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.meuapp.player.audio.AudioFx
import com.meuapp.player.audio.PlaybackService
import com.meuapp.player.cloud.CloudAuth
import com.meuapp.player.cloud.CloudConfig
import com.meuapp.player.cloud.CloudErrorKind
import com.meuapp.player.cloud.CloudHomeLogic
import com.meuapp.player.cloud.CloudLibrary
import com.meuapp.player.cloud.CloudManager
import com.meuapp.player.cloud.CloudPlayback
import com.meuapp.player.cloud.DriveApi
import com.meuapp.player.cloud.SearchMissLog
import com.meuapp.player.cloud.SearchMissStore
import com.meuapp.player.cloud.SmartInfo
import com.meuapp.player.cloud.SmartMatcher
import com.meuapp.player.cloud.SmartPlaylistManager
import com.meuapp.player.ai.AiDailyMixes
import com.meuapp.player.ai.AiMixStore
import com.meuapp.player.ai.AiPlaylistLogic
import com.meuapp.player.ai.ArtistGenreLogic
import com.meuapp.player.ai.ArtistGenreStore
import com.meuapp.player.ai.AiResult
import com.meuapp.player.ai.AiSettings
import com.meuapp.player.ai.AiUiState
import com.meuapp.player.ai.GeminiClient
import com.meuapp.player.taste.Candidate
import com.meuapp.player.taste.DailyMix
import com.meuapp.player.taste.MusicRecommendationEngine
import com.meuapp.player.taste.ContextualPlaylistGenerator
import com.meuapp.player.taste.DailyDiscoveryGate
import com.meuapp.player.taste.ListeningHistoryStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class PlayerViewModel(app: Application) : AndroidViewModel(app) {
    var tracks by mutableStateOf<List<Track>>(emptyList()); private set
    var isPlaying by mutableStateOf(false); private set
    var title by mutableStateOf("Nenhuma faixa"); private set
    var artist by mutableStateOf("Escolha na biblioteca"); private set
    var position by mutableLongStateOf(0L); private set
    var duration by mutableLongStateOf(0L); private set
    var shuffle by mutableStateOf(false); private set
    var repeat by mutableStateOf(false); private set
    var speed by mutableFloatStateOf(1f); private set
    var pitch by mutableFloatStateOf(1f); private set
    var playError by mutableStateOf<String?>(null); private set
    var currentTrack by mutableStateOf<Track?>(null); private set
    var queue by mutableStateOf<List<Track>>(emptyList()); private set
    var queueIndex by mutableIntStateOf(0); private set
    val playlists = mutableStateMapOf<String, List<Long>>()
    /** Último resultado das playlists do Drive, mostrado em destaque nas telas até o usuário fechar. */
    var smartInfo by mutableStateOf<SmartInfo?>(null); private set
    fun dismissSmartInfo() { smartInfo = null }

    // Biblioteca
    var openFolder by mutableStateOf<String?>(null); private set
    var libMode by mutableIntStateOf(0); private set      // 0 pastas, 1 artistas, 2 álbuns, 3 listas
    var query by mutableStateOf(""); private set
    var sortMode by mutableIntStateOf(0); private set     // 0 título, 1 artista, 2 duração

    // Atualização
    var update by mutableStateOf<UpdateInfo?>(null); private set
    var busy by mutableStateOf(false); private set
    var updateMsg by mutableStateOf(""); private set
    var progress by mutableFloatStateOf(-1f); private set

    private var controller: MediaController? = null
    private val prefs = app.getSharedPreferences("session", Context.MODE_PRIVATE)
    private var restored = false
    private var lastSave = 0L
    private var byLong: Map<Long, Track> = emptyMap()

    // ASC Cloud: biblioteca na nuvem, sincronização, cache e downloads offline.
    val cloud = CloudManager(app, viewModelScope)

    // Playlists inteligentes (JSON do site no Drive). Só lógica: as telas chamam importSmartPlaylistsJson / syncSmartPlaylistsNow.
    val smart: SmartPlaylistManager = SmartPlaylistManager(
        app, DriveApi(), viewModelScope,
        library = { cloud.tracks }, paths = { cloud.folderPaths }, playlists = { playlists.toMap() },
        commit = { changed -> changed.forEach { (k, v) -> playlists[k] = v }; savePlaylists() },
        remove = { names -> names.forEach { playlists.remove(it) }; savePlaylists() },
        notify = { smartInfo = it }
    )
    // Histórico de escuta (só no aparelho). Alimenta, nas próximas etapas, o perfil de gosto e as recomendações.
    val history = ListeningHistoryStore(app)
    private val generator = ContextualPlaylistGenerator()
    /** Por que cada música foi sugerida na última playlist por intenção (uma linha por música). Para uma tela futura. */
    var intentReport by mutableStateOf(""); private set
    private var localLoaded = false
    /**
     * Vira true uma vez só, quando o app terminou de carregar: player conectado, músicas do aparelho lidas
     * e índice da nuvem lido do cache. A tela de abertura (ui/AscSplash.kt) para a animação com isso.
     */
    var appReady by mutableStateOf(false); private set
    private fun checkReady() {
        if (!appReady && controller != null && localLoaded && cloud.indexLoaded) appReady = true
    }
    @Volatile private var pendingRetry = false      // erro de rede/sessão: retomar quando possível
    private var tokenRetried = false
    private val connectivity = app.getSystemService(ConnectivityManager::class.java)
    private val netCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (pendingRetry) ContextCompat.getMainExecutor(app).execute { retryPlayback() }
        }
    }

    /** Procura uma faixa local ou da nuvem pelo id numérico. */
    private fun lookup(id: Long): Track? = byLong[id] ?: cloud.trackByNumericId(id)

    /** Sem permissão de áudio local: a restauração da fila não precisa esperar pela biblioteca do aparelho. */
    fun skipLocal() { if (!localLoaded) { localLoaded = true; syncOrRestore() } }

    private fun retryPlayback() {
        val c = controller ?: return
        if (!pendingRetry) return
        pendingRetry = false
        if (c.mediaItemCount > 0 && c.playbackState == Player.STATE_IDLE) { c.prepare() }
    }
    var showTips by mutableStateOf(!prefs.getBoolean("tips_seen", false)); private set
    fun dismissTips() { showTips = false; prefs.edit().putBoolean("tips_seen", true).apply() }

    // ---------- Biblioteca ----------
    /** Tipo da playlist (curtidas, minhas, pasta, motor, cantor) para organizar as telas. Ver [CloudHomeLogic.playlistKind]. */
    fun playlistKind(name: String): Int =
        CloudHomeLogic.playlistKind(name == FAVORITES, smart.origins()[SmartMatcher.key(name)])

    fun groups(mode: Int): List<Folder> {
        if (mode == 3) {
            return playlists.map { (k, v) -> Folder("P:$k", k, v.size) }
                .sortedWith(compareBy<Folder>({ it.name != FAVORITES }, { it.name.lowercase() }))
        }
        return when (mode) {
            1 -> tracks.groupBy { it.artist }.map { (k, l) -> Folder("A:$k", k, l.size) }
            2 -> tracks.groupBy { it.album }.map { (k, l) -> Folder("B:$k", k, l.size) }
            else -> tracks.groupBy { it.folderPath }.map { (p, l) -> Folder("F:$p", l.first().folderName, l.size) }
        }.sortedBy { it.name.lowercase() }
    }

    private fun sorted(l: List<Track>): List<Track> = when (sortMode) {
        1 -> l.sortedBy { it.artist.lowercase() }
        2 -> l.sortedByDescending { it.durationMs }
        else -> l.sortedBy { it.title.lowercase() }
    }

    /** Músicas de uma pasta, artista, álbum ou lista (listas mantêm a ordem em que foram montadas). */
    fun tracksIn(key: String?): List<Track> =
        if (key != null && key.startsWith("P:")) (playlists[key.drop(2)] ?: emptyList()).mapNotNull { lookup(it) }
        else tracksSorted(key)

    private fun tracksSorted(key: String?): List<Track> = sorted(
        when {
            key == null || key == ALL_FOLDERS -> tracks
            key.startsWith("F:") -> tracks.filter { it.folderPath == key.drop(2) }
            key.startsWith("A:") -> tracks.filter { it.artist == key.drop(2) }
            key.startsWith("B:") -> tracks.filter { it.album == key.drop(2) }
            else -> emptyList()
        }
    )

    fun searchResults(): List<Track> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return sorted(tracks.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true) || it.folderName.contains(q, true)
        })
    }

    fun enterFolder(key: String?) { openFolder = key }
    fun changeLibMode(m: Int) { libMode = m; openFolder = null }
    fun changeQuery(q: String) { query = q }
    fun changeSort(m: Int) { sortMode = m }

    // ---------- Conexão com o player ----------
    init {
        AudioFx.init(app)
        loadPlaylists()
        try { connectivity?.registerDefaultNetworkCallback(netCallback) } catch (e: Exception) { /* sem monitor de rede: retomada só manual */ }
        cloud.onIndexLoaded = { syncOrRestore(); refreshCurrent(); refreshQueue(); smart.reapplyStored(); runDailyDiscoveries(); cloud.maybeAutoSync(); organizeGenresAuto(); aiMixesAuto() }
        cloud.onSynced = { smart.onLibrarySynced(); organizeGenresAuto() }
        cloud.onEnterOffline = { playOfflineFavorites() }
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            val c = future.get()
            controller = c
            c.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                    if (playing) { playError = null; pendingRetry = false; tokenRetried = false }
                    if (!playing) savePos()
                }
                override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
                    // Histórico: só quando a faixa mudou ou repetiu sozinha. Remoção de fila e ajustes internos não contam.
                    if (reason == Player.DISCONTINUITY_REASON_REMOVE || reason == Player.DISCONTINUITY_REASON_INTERNAL) return
                    val oldId = oldPosition.mediaItem?.mediaId ?: return
                    val sameItem = newPosition.mediaItem?.mediaId == oldId
                    val natural = reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION
                    if (sameItem && !natural) return          // pulou dentro da mesma música (seek): não conta
                    val t = oldId.toLongOrNull()?.let { lookup(it) } ?: return
                    history.onTrackLeft(t, oldPosition.positionMs, natural, natural && sameItem)
                }
                override fun onPlaybackStateChanged(state: Int) {
                    // Última música da fila terminou: não há troca de faixa, então registra aqui.
                    if (state == Player.STATE_ENDED) currentTrack?.let { history.onTrackLeft(it, it.durationMs, true, false) }
                }
                override fun onMediaMetadataChanged(m: MediaMetadata) {
                    title = m.title?.toString() ?: "Faixa"
                    artist = m.artist?.toString() ?: "Artista desconhecido"
                    refreshCurrent()
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) { savePos(); refreshCurrent(); refreshQueue(); schedulePrefetch(c) }
                override fun onTimelineChanged(timeline: Timeline, reason: Int) { refreshQueue() }
                override fun onPlayerError(error: PlaybackException) {
                    val curId = c.currentMediaItem?.mediaId?.toLongOrNull()
                    if (curId != null && curId < 0) {
                        // Faixa da nuvem: explica o motivo. Falhas de rede/sessão pausam e retomam depois, sem pular faixas.
                        val kind = CloudPlayback.classify(error)
                        playError = kind.message
                        if (kind == CloudErrorKind.TOKEN_EXPIRED) {
                            CloudAuth.invalidateToken()             // força renovação silenciosa na próxima abertura
                            if (!tokenRetried) { tokenRetried = true; c.prepare(); return }
                            cloud.notifyReconnectNeeded()           // a renovação silenciosa falhou: avisa para reconectar
                        }
                        if (CloudPlayback.isRecoverable(kind)) { pendingRetry = true; return }
                        if (c.hasNextMediaItem()) { c.seekToNextMediaItem(); c.prepare(); c.play() }
                        return
                    }
                    // Arquivo removido ou ilegível: avisa e pula para a próxima faixa
                    playError = "Não foi possível tocar esta faixa"
                    if (c.hasNextMediaItem()) { c.seekToNextMediaItem(); c.prepare(); c.play() }
                }
            })
            syncOrRestore()
        }, ContextCompat.getMainExecutor(app))

        viewModelScope.launch {
            while (true) {
                delay(500)
                controller?.let {
                    position = it.currentPosition
                    duration = it.duration.coerceAtLeast(0L)
                    val now = System.currentTimeMillis()
                    if (it.isPlaying && now - lastSave > 5000) { lastSave = now; savePos() }
                }
            }
        }
        checkUpdate()
    }

    // ---------- Continuar de onde parou ----------
    private fun mediaItem(t: Track): MediaItem {
        val meta = MediaMetadata.Builder().setTitle(t.title).setArtist(t.artist).setAlbumTitle(t.album)
        if (t.cloudId != null) {
            cloud.artworkUri(t)?.let { meta.setArtworkUri(it) }
        } else {
            meta.setArtworkUri(ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), t.albumId))
        }
        return MediaItem.Builder()
            .setMediaId(t.id.toString())
            .setUri(if (t.cloudId != null) cloud.playbackUri(t) else t.uri)   // nuvem: arquivo offline ou URI interna de streaming
            .setMediaMetadata(meta.build())
            .build()
    }

    private fun refreshCurrent() {
        val id = controller?.currentMediaItem?.mediaId
        currentTrack = id?.toLongOrNull()?.let { lookup(it) }
    }

    private fun saveQueue(list: List<Track>) {
        val ids = JSONArray(); list.forEach { ids.put(it.id.toString()) }
        prefs.edit().putString("ids", ids.toString()).apply()
    }

    fun savePos() {
        val c = controller ?: return
        if (c.mediaItemCount == 0) return
        prefs.edit()
            .putInt("idx", c.currentMediaItemIndex).putLong("pos", c.currentPosition)
            .putBoolean("sh", c.shuffleModeEnabled).putInt("rp", c.repeatMode)
            .putFloat("sp", speed).putFloat("pt", pitch).apply()
    }

    private fun syncFromController(c: MediaController) {
        isPlaying = c.isPlaying
        shuffle = c.shuffleModeEnabled
        repeat = c.repeatMode != Player.REPEAT_MODE_OFF
        speed = c.playbackParameters.speed
        pitch = c.playbackParameters.pitch
        val m = c.mediaMetadata
        if (m.title != null) { title = m.title.toString(); artist = m.artist?.toString() ?: "Artista desconhecido" }
        refreshCurrent()
    }

    private var prefetchJob: Job? = null

    /**
     * Adianta as próximas músicas da nuvem: guarda o começo delas no cache. Espera a música atual ter áudio de sobra
     * na frente (assim não disputa a internet em conexão lenta) e nunca baixa o que já está offline.
     */
    private fun schedulePrefetch(c: Player) {
        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch {
            try {
                var waited = 0
                while (waited < 30) {
                    if (c.mediaItemCount == 0) return@launch
                    if (!c.isPlaying || c.bufferedPercentage >= 100 || c.bufferedPosition - c.currentPosition > 20_000L) break
                    delay(2_000); waited++
                }
                val idx = ArrayList<Int>()
                if (c.nextMediaItemIndex != C.INDEX_UNSET) idx += c.nextMediaItemIndex
                if (!c.shuffleModeEnabled && c.currentMediaItemIndex + 2 < c.mediaItemCount) idx += c.currentMediaItemIndex + 2
                val items = ArrayList<Pair<String, Long>>()
                for (i in idx) {
                    val uri = c.getMediaItemAt(i).localConfiguration?.uri ?: continue
                    if (uri.scheme != CloudConfig.SCHEME) continue      // só músicas da nuvem em streaming
                    val cid = uri.lastPathSegment ?: continue
                    if (cid in cloud.offlineIds) continue
                    val size = cloud.cloudTrack(cid)?.size ?: continue
                    items += cid to size
                }
                CloudPlayback.prefetch(getApplication<Application>(), items)
            } catch (e: Exception) { /* pré-carregar é só um bônus: nunca atrapalha */ }
        }
    }

    /**
     * Se o serviço ainda tem fila (app só foi reaberto), apenas sincroniza a tela.
     * Se o serviço morreu, recria a última fila PAUSADA, na faixa e no ponto onde parou.
     * Arquivos que não existem mais são descartados. Só roda depois que a biblioteca foi lida.
     */
    private fun syncOrRestore() {
        checkReady()
        val c = controller ?: return
        if (c.mediaItemCount > 0) { syncFromController(c); restored = true; return }
        // Espera as duas bibliotecas (aparelho e nuvem) para não descartar faixas de uma delas por pressa.
        if (restored || !localLoaded || !cloud.indexLoaded) return
        val all = tracks + cloud.playerTracks
        if (all.isEmpty()) return
        restored = true
        val arr = try { JSONArray(prefs.getString("ids", null) ?: return) } catch (e: Exception) { return }
        val byId = all.associateBy { it.id.toString() }
        val savedIdx = prefs.getInt("idx", 0)
        val list = ArrayList<Track>()
        var newIdx = -1; var exact = false
        for (i in 0 until arr.length()) {
            val t = byId[arr.optString(i)] ?: continue
            if (newIdx < 0 && i >= savedIdx) { newIdx = list.size; exact = i == savedIdx }
            list.add(t)
        }
        if (list.isEmpty()) return
        if (newIdx < 0) newIdx = 0
        val sp = prefs.getFloat("sp", 1f); val pt = prefs.getFloat("pt", 1f)
        c.setMediaItems(list.map { mediaItem(it) }, newIdx, if (exact) prefs.getLong("pos", 0L) else 0L)
        c.shuffleModeEnabled = prefs.getBoolean("sh", false)
        c.repeatMode = prefs.getInt("rp", Player.REPEAT_MODE_OFF)
        c.setPlaybackParameters(PlaybackParameters(sp, pt))
        c.prepare()
        syncFromController(c)
        val cur = list[newIdx]
        title = cur.title; artist = cur.artist
        refreshCurrent()
    }

    /** Lê as músicas do celular (MediaStore), guardando pasta, artista e álbum. */
    fun loadTracks() {
        viewModelScope.launch(Dispatchers.IO) {
            val list = mutableListOf<Track>()
            val proj = arrayOf(Media._ID, Media.TITLE, Media.ARTIST, Media.ALBUM, Media.ALBUM_ID, Media.DURATION, Media.DATA)
            try {
                getApplication<Application>().contentResolver.query(
                    Media.EXTERNAL_CONTENT_URI, proj,
                    "${Media.IS_MUSIC} != 0 AND ${Media.DURATION} > 30000", null,
                    "${Media.TITLE} COLLATE NOCASE"
                )?.use { c ->
                    val id = c.getColumnIndexOrThrow(Media._ID)
                    val t = c.getColumnIndexOrThrow(Media.TITLE)
                    val a = c.getColumnIndexOrThrow(Media.ARTIST)
                    val al = c.getColumnIndexOrThrow(Media.ALBUM)
                    val alId = c.getColumnIndexOrThrow(Media.ALBUM_ID)
                    val d = c.getColumnIndexOrThrow(Media.DURATION)
                    val p = c.getColumnIndexOrThrow(Media.DATA)
                    while (c.moveToNext()) {
                        val artistName = c.getString(a)?.takeUnless { it == "<unknown>" } ?: "Artista desconhecido"
                        val albumName = c.getString(al)?.takeUnless { it == "<unknown>" } ?: "Álbum desconhecido"
                        val path = c.getString(p) ?: ""
                        val folderPath = path.substringBeforeLast('/', "")
                        val folderName = folderPath.substringAfterLast('/').ifEmpty { "Sem pasta" }
                        list += Track(c.getLong(id), c.getString(t) ?: "Sem título", artistName, albumName, c.getLong(alId), c.getLong(d), folderPath, folderName, path)
                    }
                }
            } catch (e: Exception) { /* permissão negada ou erro do MediaStore: lista vazia */ }
            withContext(Dispatchers.Main) { tracks = list; byLong = list.associateBy { it.id }; localLoaded = true; syncOrRestore(); refreshCurrent(); refreshQueue() }
        }
    }

    // ---------- Controles ----------
    /** Sem internet: toca as músicas baixadas da pasta "Favoritas", da primeira em diante. */
    private fun playOfflineFavorites() {
        val list = com.meuapp.player.cloud.FolderPlaylists.offlineFolder(cloud.tracks, cloud.folderPaths)
            .filter { cloud.isOffline(it.id) }.sortedBy { it.fileName.lowercase() }
            .mapNotNull { cloud.trackByNumericId(it.numericId) }
        if (list.isNotEmpty()) playList(list, 0)
    }

    /** Toca uma lista (por exemplo, só as músicas de uma pasta) a partir de [index]. */
    fun playList(list: List<Track>, index: Int) {
        val c = controller ?: return
        playError = null
        saveQueue(list)
        c.setMediaItems(list.map { mediaItem(it) }, index, 0L)
        c.prepare()
        c.play()
    }

    fun toggle() {
        controller?.let {
            playError = null
            if (it.isPlaying) it.pause()
            else {
                // Depois de um erro de rede o player fica ocioso: prepara de novo e retoma do mesmo ponto.
                if (it.playbackState == Player.STATE_IDLE && it.mediaItemCount > 0) it.prepare()
                it.play()
            }
        }
    }
    fun next() { controller?.seekToNextMediaItem() }
    fun prev() { controller?.seekToPreviousMediaItem() }
    fun seek(ms: Long) { controller?.seekTo(ms) }

    fun toggleShuffle() {
        controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled; shuffle = it.shuffleModeEnabled; savePos() }
    }

    fun toggleRepeat() {
        controller?.let {
            val on = it.repeatMode == Player.REPEAT_MODE_OFF
            it.repeatMode = if (on) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
            repeat = on; savePos()
        }
    }

    fun changeSpeed(v: Float) { speed = v; controller?.setPlaybackParameters(PlaybackParameters(speed, pitch)) }
    fun changePitch(v: Float) { pitch = v; controller?.setPlaybackParameters(PlaybackParameters(speed, pitch)) }

    // ---------- Fila ----------
    private fun refreshQueue() {
        val c = controller ?: return
        val l = ArrayList<Track>()
        for (i in 0 until c.mediaItemCount) {
            val item = c.getMediaItemAt(i)
            val id = item.mediaId.toLongOrNull() ?: 0L
            l.add(lookup(id) ?: Track(id, item.mediaMetadata.title?.toString() ?: "Faixa", item.mediaMetadata.artist?.toString() ?: "", "", 0L, 0L, "", ""))
        }
        queue = l
        queueIndex = c.currentMediaItemIndex
    }

    private fun saveQueueFromController() {
        val c = controller ?: return
        val ids = JSONArray()
        for (i in 0 until c.mediaItemCount) ids.put(c.getMediaItemAt(i).mediaId)
        prefs.edit().putString("ids", ids.toString()).apply()
    }

    fun playQueueIndex(i: Int) { controller?.let { it.seekTo(i, 0L); it.play() } }

    fun removeFromQueue(i: Int) {
        controller?.let { if (it.mediaItemCount > 1 && i in 0 until it.mediaItemCount) it.removeMediaItem(i) }
        saveQueueFromController()
    }

    fun moveQueueItem(from: Int, to: Int) {
        controller?.let { if (to in 0 until it.mediaItemCount && from in 0 until it.mediaItemCount) it.moveMediaItem(from, to) }
        saveQueueFromController()
    }

    fun playNext(t: Track) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) { playList(listOf(t), 0); return }
        c.addMediaItem(c.currentMediaItemIndex + 1, mediaItem(t))
        saveQueueFromController()
    }

    fun addToQueue(t: Track) {
        val c = controller ?: return
        if (c.mediaItemCount == 0) { playList(listOf(t), 0); return }
        c.addMediaItem(mediaItem(t))
        saveQueueFromController()
    }

    // ---------- Favoritas e listas ----------
    private fun loadPlaylists() {
        val j = try { JSONObject(prefs.getString("playlists", "{}") ?: "{}") } catch (e: Exception) { JSONObject() }
        val ks = j.keys()
        while (ks.hasNext()) {
            val k = ks.next()
            val a = j.optJSONArray(k) ?: continue
            playlists[k] = List(a.length()) { a.optLong(it) }
        }
        if (!playlists.containsKey(FAVORITES)) playlists[FAVORITES] = emptyList()
    }

    private fun savePlaylists() {
        val j = JSONObject()
        playlists.forEach { (k, v) -> val a = JSONArray(); v.forEach { a.put(it) }; j.put(k, a) }
        prefs.edit().putString("playlists", j.toString()).apply()
    }

    fun isFav(id: Long): Boolean = playlists[FAVORITES]?.contains(id) == true

    fun toggleFav(id: Long) {
        val l = playlists[FAVORITES] ?: emptyList()
        val novaLista = if (id in l) l - id else l + id
        playlists[FAVORITES] = novaLista
        lookup(id)?.let { history.setFavorite(it, id in novaLista) }
        savePlaylists()
    }

    fun createPlaylist(name: String): Boolean {
        val n = name.trim()
        if (n.isEmpty() || playlists.containsKey(n)) return false
        playlists[n] = emptyList(); savePlaylists(); return true
    }

    /** Importa uma playlist M3U vinculando cada caminho às músicas já indexadas no aparelho. */
    fun importPlaylist(name: String, entries: List<String>): Int {
        val baseName = name.trim().ifBlank { "Playlist importada" }
        var finalName = baseName
        var suffix = 2
        while (playlists.containsKey(finalName)) { finalName = "$baseName ($suffix)"; suffix++ }
        val matched = M3uPlaylist.match(entries, tracks)
        if (matched.isEmpty()) return 0
        playlists[finalName] = matched.map { it.id }
        savePlaylists()
        return matched.size
    }

    /** Playlists do site (JSON): para as telas usarem depois. Devolvem uma frase simples para mostrar. */
    fun importSmartPlaylistsJson(text: String?): String {
        val msg = smart.importText(text)
        smartInfo = SmartInfo(msg, smart.lastReport)
        return msg
    }
    fun syncSmartPlaylistsNow() {
        if (!cloud.connected) { smartInfo = SmartInfo("Conecte sua conta na aba Cloud primeiro."); return }
        smart.syncFromDrive(manual = true)
    }

    /**
     * Cria (ou completa) uma playlist a partir do nome/intenção. SÓ ACRESCENTA: nunca remove música nem repete.
     * Devolve uma frase simples para mostrar. Os motivos ficam em [intentReport].
     */
    fun createIntentPlaylist(intent: String, limit: Int = 30): String {
        val name = intent.trim()
        intentReport = ""
        if (name.isEmpty() || name == FAVORITES) return "Escreva um nome ou uma intenção para a playlist."
        if (DailyDiscoveryGate.isDiscoveryName(name)) prefs.edit().putBoolean("disc_deleted", false).apply()
        val cands = ArrayList<Candidate>()
        val idByKey = HashMap<String, Long>()
        val genreByKey = HashMap<String, String>()
        for (c in cloud.tracks) {
            val k = "c:${c.id}"
            cands.add(Candidate(k, c.title, c.artist, c.genre, c.addedMs)); idByKey[k] = c.numericId; genreByKey[k] = c.genre
        }
        for (t in tracks) {
            if (t.cloudId != null) continue
            val k = "l:${t.id}"
            cands.add(Candidate(k, t.title, t.artist, "", 0L)); idByKey[k] = t.id
        }
        if (cands.isEmpty()) return "Ainda não tenho músicas na biblioteca. Sincronize o Drive primeiro."
        val existing = playlists[name] ?: emptyList()
        val keyById = idByKey.entries.associate { it.value to it.key }
        val exclude = existing.mapNotNull { keyById[it] }.toSet()
        val now = System.currentTimeMillis()
        val profile = history.profile({ genreByKey[it] ?: "" }, now)
        val gen = generator.generate(name, cands, profile, history.entriesByKey(), now, limit, exclude)
        val newIds = gen.items.mapNotNull { idByKey[it.key] }.filter { it !in existing }.distinct()
        if (newIds.isEmpty()) return "Não achei músicas novas para essa playlist."
        playlists[name] = existing + newIds
        savePlaylists()
        val byKey = cands.associateBy { it.key }
        intentReport = gen.items.joinToString("\n") { r ->
            val c = byKey[r.key]; "${c?.artist ?: ""} - ${c?.title ?: ""}: ${r.reason}"
        }
        val msg = (if (existing.isEmpty()) "Playlist criada" else "Playlist atualizada") + ": ${newIds.size} músicas novas. " + gen.note
        return msg
    }

    // ---------- Assistente de IA (Etapa 2): a IA SÓ SUGERE. A playlist só nasce quando o usuário toca em "Criar". ----------
    val aiSettings = AiSettings(app)
    var aiState by mutableStateOf<AiUiState>(AiUiState.Idle); private set
    /** 0 = sem chave, 1 = chave que veio no app, 2 = chave colada neste aparelho. */
    var aiKeySource by mutableIntStateOf(aiSettings.source()); private set
    var aiTestMessage by mutableStateOf(""); private set

    fun aiSaveKey(k: String) { aiSettings.ownKey = k; aiKeySource = aiSettings.source(); aiTestMessage = "" }
    fun aiClearKey() { aiSettings.ownKey = ""; aiKeySource = aiSettings.source(); aiTestMessage = "" }
    fun aiReset() { if (aiState !is AiUiState.Working) aiState = AiUiState.Idle }

    /** Pergunta pequena só para ver se a chave e a internet funcionam. */
    fun aiTest() {
        if (!aiSettings.hasKey) { aiTestMessage = "Ainda não há chave da IA."; return }
        aiTestMessage = "Testando..."
        viewModelScope.launch {
            val r = GeminiClient.generate(aiSettings.key(), aiSettings.models(), "Responda somente com o JSON {\"ok\":true}")
            aiTestMessage = when (r) {
                is AiResult.Ok -> "A IA respondeu. Está funcionando."
                is AiResult.Fail -> r.message
            }
        }
    }

    // ---------- Gêneros por artista (Etapa B): a IA descobre o gênero; o resultado fica guardado no aparelho ----------
    val artistGenres = ArtistGenreStore(app)
    var genreWorking by mutableStateOf(false); private set
    var genreMessage by mutableStateOf(""); private set
    var genreArtistCount by mutableIntStateOf(artistGenres.all().size); private set
    private var genreStop = false
    /** Depois de um erro, o modo automático não tenta de novo até o app ser aberto outra vez (nunca faz laço de pedidos). */
    private var autoGenreFailed = false

    init {
        // O gênero descoberto pela IA entra nas músicas sem gênero (só na memória). Vem depois de [artistGenres] de propósito.
        cloud.genreByArtist = { artistGenres.all() }
        cloud.reapplyGenres()
    }

    fun stopOrganizeGenres() { if (genreWorking) { genreStop = true; genreMessage = "Parando depois do pedido atual..." } }

    /** Modo automático: roda sozinho ao abrir o app e depois de sincronizar. Só se há chave, internet e artista novo sem gênero. */
    fun organizeGenresAuto() {
        if (autoGenreFailed || genreWorking || !aiSettings.hasKey || !cloud.online) return
        organizeGenres(auto = true)
    }

    /**
     * Pergunta à IA o gênero dos artistas que ainda não têm (só artistas com música sem gênero nas tags), 80 por vez.
     * Só manda NOMES. Para no primeiro erro (limite grátis, sem internet, resposta fora do formato) sem repetir pedido;
     * o que já foi organizado fica guardado e continua depois. Nunca muda o gênero das tags.
     * [auto] = foi o app que começou (sem o usuário tocar): não mostra aviso quando não há nada a fazer.
     */
    fun organizeGenres(auto: Boolean = false) {
        if (genreWorking) return
        if (!aiSettings.hasKey) { if (!auto) genreMessage = "A IA ainda não tem chave. Coloque em Ajustes > Assistente de IA."; return }
        genreWorking = true
        genreStop = false
        if (!auto) genreMessage = "Organizando..."
        val lib = cloud.tracks
        viewModelScope.launch {
            var done = 0
            try {
                // A conta de quem falta organizar roda em segundo plano para não travar a tela.
                val todo = withContext(Dispatchers.Default) { ArtistGenreLogic.pending(lib, artistGenres.all().keys) }
                if (todo.isEmpty()) { if (!auto) genreMessage = "Todos os artistas já têm gênero."; return@launch }
                val batches = todo.chunked(ArtistGenreLogic.BATCH)
                for ((i, names) in batches.withIndex()) {
                    if (genreStop) { genreMessage = "Parado. $done de ${todo.size} artistas organizados. Toque de novo para continuar."; return@launch }
                    genreMessage = "Organizando... $done de ${todo.size} artistas"
                    when (val r = GeminiClient.generate(aiSettings.key(), aiSettings.models(), ArtistGenreLogic.buildPrompt(names), 0.2)) {
                        is AiResult.Fail -> {
                            autoGenreFailed = true
                            genreMessage = r.message + " ($done de ${todo.size} organizados. Toque de novo para continuar.)"
                            return@launch
                        }
                        is AiResult.Ok -> {
                            val parsed = ArtistGenreLogic.parseReply(r.text, names.size)
                            if (parsed == null || parsed.size < names.size / 2) {
                                autoGenreFailed = true
                                genreMessage = "A IA respondeu fora do formato. ($done de ${todo.size} organizados. Tente de novo mais tarde.)"
                                return@launch
                            }
                            val add = HashMap<String, String>()
                            names.forEachIndexed { idx, n -> add[ArtistGenreLogic.keyOf(n)] = parsed[idx + 1] ?: ArtistGenreLogic.OTHER }
                            artistGenres.putAll(add)
                            genreArtistCount = artistGenres.all().size
                            done += names.size
                        }
                    }
                    if (i < batches.lastIndex) delay(4_000)   // o plano grátis aceita ~15 pedidos por minuto
                }
                genreMessage = "Pronto: $done artistas organizados."
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                autoGenreFailed = true
                genreMessage = "Não deu certo agora. Tente de novo mais tarde."
            } finally {
                genreWorking = false
                if (done > 0) {
                    // Os gêneros novos entram nas músicas e as playlists por gênero são refeitas.
                    try { cloud.reapplyGenres(); smart.reapplyStored() } catch (e: Exception) { /* nunca derruba o app */ }
                }
            }
        }
    }

    // ---------- Relatório de buscas sem resultado (Etapa D): só neste aparelho ----------
    private val searchMissStore = SearchMissStore(app)
    var searchMisses by mutableStateOf<List<SearchMissLog.Entry>>(searchMissStore.all()); private set

    /** A busca [text] não achou nada (nem playlist, nem pasta, nem música). Anota no relatório. */
    fun recordSearchMiss(text: String) {
        val next = SearchMissLog.record(searchMisses, text, System.currentTimeMillis())
        if (next === searchMisses) return
        searchMisses = next
        searchMissStore.save(next)
    }

    fun clearSearchMisses() {
        searchMisses = emptyList()
        searchMissStore.clear()
    }

    // ---------- Mixes do dia feitos pela IA (Etapa C): um dia, uma tentativa; sem IA vale o mix por regras ----------
    private val aiMixStore = AiMixStore(app)
    /** Mixes da IA de hoje (vazio = o Início usa os mixes por regras). */
    var aiDailyMixes by mutableStateOf<List<DailyMix>>(aiMixStore.loadFor(System.currentTimeMillis() / 86_400_000L)); private set
    private var aiMixWorking = false

    private class MixPrep(
        val songs: List<Candidate>,
        val profile: com.meuapp.player.taste.UserTasteProfile,
        val prompt: String,
        val genreSections: List<Pair<String, List<Candidate>>>
    )

    /**
     * Roda sozinho ao abrir o app: se ainda não houve tentativa hoje, há chave, internet e músicas, pede à IA o Mix do dia e as
     * Descobertas do dia e, em seguida, uma lista "<Gênero> para hoje" para até 3 gêneros que você mais ouve (2 pedidos, com
     * pausa entre eles). UMA tentativa por dia: deu certo ou não, não repete até amanhã (429, erro ou resposta fora do formato =
     * o Início continua com os mixes por regras). Só vão título, artista e gênero das músicas, nunca o áudio.
     */
    fun aiMixesAuto() {
        if (aiMixWorking || !aiSettings.hasKey || !cloud.online) return
        val now = System.currentTimeMillis()
        val today = now / 86_400_000L
        // A parte principal (mix + descobertas) e a parte dos gêneros têm cada uma a sua tentativa por dia.
        val mainDone = aiMixStore.attemptDay() == today
        if (mainDone && aiMixStore.genreAttemptDay() == today) return
        val lib = cloud.tracks
        if (lib.size < 30) return
        aiMixStore.markAttempt(today)
        aiMixStore.markGenreAttempt(today)
        aiMixWorking = true
        viewModelScope.launch {
            try {
                val prep = withContext(Dispatchers.Default) {
                    val cands = ArrayList<Candidate>(lib.size)
                    val genreByKey = HashMap<String, String>()
                    for (c in lib) { val k = "c:${c.id}"; cands.add(Candidate(k, c.title, c.artist, c.genre, c.addedMs)); genreByKey[k] = c.genre }
                    val profile = history.profile({ genreByKey[it] ?: "" }, now)
                    val entries = history.entriesByKey()
                    val ranked = MusicRecommendationEngine(today).recommend(cands, profile, entries, now, 300).map { it.key }
                    val songs = AiDailyMixes.shortlist(cands, ranked, { profile.isKnownArtist(it) }, today)
                    val prompt = AiDailyMixes.buildPrompt(songs, profile.topArtists(15).map { it.name }, profile.topGenres(6).map { it.name })
                    // Gêneros que mais ouve (ou, sem histórico, os maiores da biblioteca), só os que têm músicas suficientes.
                    val wanted = profile.topGenres(6).map { it.name }.ifEmpty { CloudHomeLogic.topGenres(lib, 6).map { it.name } }
                    val sections = ArrayList<Pair<String, List<Candidate>>>()
                    val seenGenres = HashSet<String>()
                    for (g in wanted) {
                        if (sections.size >= AiDailyMixes.GENRE_MIXES) break
                        if (!seenGenres.add(CloudLibrary.normalize(g).trim())) continue
                        val list = AiDailyMixes.genreSongs(cands, g, ranked, today)
                        if (list.size >= AiDailyMixes.MIN_GENRE_SOURCE) sections.add(Pair(g, list))
                    }
                    MixPrep(songs, profile, prompt, sections)
                }
                // Se a parte principal já foi feita hoje, só falta a dos gêneros: guarda o que já existe.
                var current: List<DailyMix> = aiDailyMixes.filter { !it.id.startsWith(AiDailyMixes.GENRE_ID_PREFIX) }
                if (!mainDone) {
                    when (val r = GeminiClient.generate(aiSettings.key(), aiSettings.models(), prep.prompt, 0.9)) {
                        is AiResult.Fail -> return@launch      // sem mix da IA hoje; vale o mix por regras
                        is AiResult.Ok -> {
                            val mixes = AiDailyMixes.build(r.text, prep.songs, { prep.profile.isKnownArtist(it) }, !prep.profile.isEmpty, !prep.profile.isEmpty)
                            if (mixes.isNotEmpty()) { aiMixStore.save(today, mixes); aiDailyMixes = mixes; current = mixes }
                        }
                    }
                    if (prep.genreSections.isNotEmpty()) delay(4_000)   // o plano grátis aceita ~15 pedidos por minuto
                }
                if (prep.genreSections.isEmpty()) return@launch
                when (val r2 = GeminiClient.generate(aiSettings.key(), aiSettings.models(), AiDailyMixes.buildGenrePrompt(prep.genreSections), 0.9)) {
                    is AiResult.Fail -> { /* ficam só os mixes já salvos */ }
                    is AiResult.Ok -> {
                        val genreMixes = AiDailyMixes.buildGenre(r2.text, prep.genreSections)
                        if (genreMixes.isNotEmpty()) { val all = current + genreMixes; aiMixStore.save(today, all); aiDailyMixes = all }
                    }
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                /* nunca derruba o app: vale o mix por regras */
            } finally {
                aiMixWorking = false
            }
        }
    }

    private class AiLibrary(val cands: List<Candidate>, val idByKey: Map<String, Long>, val genreByKey: Map<String, String>)

    private fun aiLibrary(): AiLibrary {
        val cands = ArrayList<Candidate>()
        val idByKey = HashMap<String, Long>()
        val genreByKey = HashMap<String, String>()
        for (c in cloud.tracks) {
            val k = "c:${c.id}"
            cands.add(Candidate(k, c.title, c.artist, c.genre, c.addedMs)); idByKey[k] = c.numericId; genreByKey[k] = c.genre
        }
        for (t in tracks) {
            if (t.cloudId != null) continue
            val k = "l:${t.id}"
            cands.add(Candidate(k, t.title, t.artist, "", 0L)); idByKey[k] = t.id
        }
        return AiLibrary(cands, idByKey, genreByKey)
    }

    /** Pede à IA uma playlist para [request]. Só preenche [aiState]; não cria nada. */
    fun aiSuggest(request: String) {
        if (aiState is AiUiState.Working) return
        val text = request.trim()
        if (text.isEmpty()) { aiState = AiUiState.Error("Escreva o que você quer ouvir."); return }
        if (!aiSettings.hasKey) { aiState = AiUiState.Error("A IA ainda não tem chave. Coloque em Ajustes > Assistente de IA."); return }
        val lib = aiLibrary()
        if (lib.cands.isEmpty()) { aiState = AiUiState.Error("Ainda não tenho músicas na biblioteca. Sincronize o Drive primeiro."); return }
        val now = System.currentTimeMillis()
        val profile = history.profile({ lib.genreByKey[it] ?: "" }, now)
        val entries = history.entriesByKey()
        aiState = AiUiState.Working
        viewModelScope.launch {
            try {
                val shortlist = withContext(Dispatchers.Default) {
                    val ranked = MusicRecommendationEngine().recommend(lib.cands, profile, entries, now, AiPlaylistLogic.SHORTLIST).map { it.key }
                    AiPlaylistLogic.shortlist(lib.cands, text, ranked)
                }
                val r = GeminiClient.generate(aiSettings.key(), aiSettings.models(), AiPlaylistLogic.buildPrompt(text, shortlist))
                aiState = when (r) {
                    is AiResult.Fail -> AiUiState.Error(r.message)
                    is AiResult.Ok -> {
                        val s = AiPlaylistLogic.parseReply(r.text, shortlist.size)
                        val pairs = (s?.numbers ?: emptyList()).mapNotNull { n ->
                            val c = shortlist[n - 1]
                            lib.idByKey[c.key]?.let { id -> c to id }
                        }
                        if (s == null) AiUiState.Error("A IA respondeu de um jeito que não entendi. Tente de novo.")
                        else if (pairs.isEmpty()) AiUiState.Error("A IA não achou músicas da sua biblioteca para esse pedido. Tente descrever de outro jeito.")
                        else AiUiState.Ready(text, s.name.ifBlank { text.take(40) }, s.reason,
                            pairs.map { (c, _) -> "${c.artist} - ${c.title}" }, pairs.map { (_, id) -> id })
                    }
                }
            } catch (e: Exception) {
                aiState = AiUiState.Error("Algo deu errado ao falar com a IA. Tente de novo.")
            }
        }
    }

    /** O usuário aprovou a sugestão: AGORA cria (ou completa) a playlist. Só acrescenta, nunca remove. */
    fun aiApprove(name: String): String {
        val st = aiState as? AiUiState.Ready ?: return "Não há sugestão para criar."
        val finalName = name.trim().ifBlank { st.name }
        if (finalName == FAVORITES) return "Escolha outro nome para a playlist."
        val existing = playlists[finalName] ?: emptyList()
        val add = st.ids.distinct().filter { it !in existing }
        aiState = AiUiState.Idle
        if (add.isEmpty()) return "Essa playlist já tem todas essas músicas."
        playlists[finalName] = existing + add
        savePlaylists()
        return (if (existing.isEmpty()) "Playlist \"$finalName\" criada" else "Playlist \"$finalName\" atualizada") + ": ${add.size} músicas."
    }

    /**
     * "Descobertas do dia": uma vez por dia, ACRESCENTA músicas novas na playlist. Nunca remove nada.
     * Se o usuário apagar a playlist, ela não volta sozinha (só se ele criar de novo pelo nome).
     */
    private fun runDailyDiscoveries() {
        // DESLIGADO (2026-11-22): o usuário quer só playlists de pastas, com no mínimo 20 músicas.
        // As "Descobertas do dia" já criadas com menos de 20 músicas são apagadas (a playlist é automática).
        try {
            val name = playlists.keys.firstOrNull { DailyDiscoveryGate.isDiscoveryName(it) } ?: return
            if ((playlists[name]?.size ?: 0) < com.meuapp.player.cloud.FolderPlaylists.MIN_TRACKS) {
                playlists.remove(name); savePlaylists()
                prefs.edit().putBoolean("disc_deleted", true).apply()
            }
        } catch (e: Exception) { /* nunca pode atrapalhar a abertura do app */ }
    }

    /**
     * Privacidade: apaga o histórico de escuta e o gosto aprendido (só neste aparelho).
     * NÃO mexe em playlists, favoritas nem músicas. As favoritas continuam valendo como gosto,
     * porque o usuário as escolheu de propósito e elas continuam na lista.
     */
    fun clearListeningHistory() {
        history.clear()
        intentReport = ""
        playlists[FAVORITES]?.forEach { id -> lookup(id)?.let { history.setFavorite(it, true) } }
        history.flush()
    }

    fun deletePlaylist(name: String) {
        if (name == FAVORITES) return
        if (DailyDiscoveryGate.isDiscoveryName(name)) prefs.edit().putBoolean("disc_deleted", true).apply()
        smart.forget(name)
        playlists.remove(name); savePlaylists()
        if (openFolder == "P:$name") openFolder = null
    }

    fun addToPlaylist(name: String, id: Long) {
        val l = playlists[name] ?: emptyList()
        if (id !in l) { playlists[name] = l + id; savePlaylists() }
    }

    fun removeFromPlaylist(name: String, id: Long) {
        val l = playlists[name] ?: return
        playlists[name] = l - id; savePlaylists()
    }

    // ---------- Atualização automática ----------
    fun checkUpdate(force: Boolean = false) {
        if (busy) return
        viewModelScope.launch {
            busy = true
            updateMsg = "Verificando atualizações..."
            var attempt = 0
            while (true) {
                val r = Updater.check(getApplication<Application>(), force)
                when (r) {
                    is Updater.Check.Available -> { update = r.info; updateMsg = "Nova versão ${r.info.versionName} disponível" }
                    is Updater.Check.UpToDate -> { update = null; updateMsg = "Você está na versão mais recente (${r.latestName})" }
                    is Updater.Check.Failed -> updateMsg = r.message
                }
                // Checagem automática ao abrir: a internet pode ainda não ter conectado; tenta de novo (5 s, 10 s, 15 s) sem avisar.
                val retry = !force && r is Updater.Check.Failed && attempt < 3 &&
                    (r.message.startsWith("Sem conexão") || r.message.startsWith("O GitHub respondeu"))
                if (!retry) break
                attempt++
                delay(5000L * attempt)
            }
            busy = false
        }
    }

    fun installUpdate() {
        val info = update ?: return
        if (busy) return
        viewModelScope.launch {
            busy = true
            try {
                val ctx = getApplication<Application>()
                progress = 0f
                updateMsg = "Baixando ${info.versionName}..."
                val file = Updater.download(ctx, info) { progress = it }
                progress = -1f
                val problem = Updater.verifyApk(ctx, file, info)
                if (problem != null) {
                    file.delete()
                    updateMsg = problem
                } else if (Updater.install(ctx, file)) {
                    updateMsg = "Confirme a instalação na tela do Android"
                } else {
                    updateMsg = "Permita instalar apps desconhecidos e toque de novo"
                }
            } catch (e: Exception) {
                progress = -1f
                updateMsg = "Falha no download da atualização. Verifique a conexão e tente de novo."
            }
            busy = false
        }
    }

    override fun onCleared() {
        try { connectivity?.unregisterNetworkCallback(netCallback) } catch (e: Exception) { }
        savePos()
        controller?.release()
        super.onCleared()
    }
}

