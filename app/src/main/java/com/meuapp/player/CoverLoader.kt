package com.meuapp.player

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.util.Size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Carrega a capa de uma música: miniatura do sistema, imagem embutida no arquivo ou cover.jpg da pasta. */
object CoverLoader {
    private val cache = object : LruCache<String, Bitmap>(((Runtime.getRuntime().maxMemory() / 8L).toInt()).coerceIn(16 * 1024 * 1024, 64 * 1024 * 1024)) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }
    private val missing = HashSet<String>()

    // ---------- avisos de "capa nova chegou" ----------
    /**
     * Sobe (no máximo uma vez a cada ~0,7 s) quando chega uma capa nova da nuvem. As miniaturas que ficaram SEM capa
     * leem este número: quando ele muda, tentam de novo. Antes, a miniatura tentava uma vez, não achava o arquivo
     * (a capa ainda estava sendo lida do Drive) e nunca mais tentava, enquanto o player (que abre depois) achava.
     */
    var version by mutableIntStateOf(0); private set
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var bumpPosted = false
    private val bump = Runnable { bumpPosted = false; version++ }

    /** Número que muda quando a capa de uma música da nuvem é gravada ou apagada (faz parte da chave do cache). */
    private val generation = ConcurrentHashMap<String, Int>()

    /** Chamado pelo armazenamento quando o arquivo da capa de [fileId] muda. Pode ser chamado de qualquer thread. */
    fun onCoverChanged(fileId: String) {
        generation.merge(fileId, 1) { a, b -> a + b }
        if (!bumpPosted) { bumpPosted = true; main.postDelayed(bump, 700) }
    }

    /** Todas as capas foram apagadas (Limpar cache). */
    fun onAllCoversCleared() {
        cache.evictAll()
        generation.keys.toList().forEach { k -> generation.merge(k, 1) { a, b -> a + b } }
        if (!bumpPosted) { bumpPosted = true; main.postDelayed(bump, 700) }
    }

    /**
     * Quem sabe buscar a capa de uma música da nuvem sob demanda (o CloudManager registra aqui).
     * Recebe o id do arquivo no Drive. Só é chamado quando a capa não existe no aparelho.
     */
    @Volatile var requester: ((String) -> Unit)? = null

    fun request(fileId: String) { try { requester?.invoke(fileId) } catch (e: Exception) { } }

    private fun cloudKey(id: String, size: Int) = "c:$id:${generation[id] ?: 0}:$size"

    /** Só olha a memória (rápido, pode ser chamado na tela principal). */
    fun peek(t: Track, size: Int): Bitmap? {
        val id = t.cloudId
        return if (id != null) cache.get(cloudKey(id, size)) else cache.get("${t.id}:$size")
    }

    fun load(ctx: Context, t: Track, size: Int): Bitmap? {
        if (t.cloudId != null) return loadCloud(t, size)
        val key = "${t.id}:$size"
        cache.get(key)?.let { return it }
        synchronized(missing) { if (key in missing) return null }
        val bmp = try { fetch(ctx, t, size) } catch (e: Exception) { null }
        if (bmp != null) cache.put(key, bmp) else synchronized(missing) { missing.add(key) }
        return bmp
    }

    /** Capa da nuvem: arquivo já extraído das tags (cache local). Sem cache negativo: a capa pode chegar depois. */
    private fun loadCloud(t: Track, size: Int): Bitmap? {
        val id = t.cloudId ?: return null
        val key = cloudKey(id, size)
        cache.get(key)?.let { return it }
        val f = com.meuapp.player.cloud.CloudStorage.coverFile(id)
        if (!f.exists() || f.length() <= 0L) return null
        val bmp = try {
            val o = BitmapFactory.Options().apply { inSampleSize = sample(f.absolutePath, size) }
            BitmapFactory.decodeFile(f.absolutePath, o)
        } catch (e: Exception) { null } catch (e: OutOfMemoryError) { null }
        if (bmp != null) cache.put(key, bmp)
        return bmp
    }

    private fun fetch(ctx: Context, t: Track, size: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= 29) {
            try { return ctx.contentResolver.loadThumbnail(t.uri, Size(size, size), null) } catch (e: Exception) { }
        }
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(ctx, t.uri)
            val bytes = r.embeddedPicture
            if (bytes != null) decode(bytes, size)?.let { return it }
        } catch (e: Exception) {
        } finally {
            try { r.release() } catch (e: Exception) { }
        }
        for (n in listOf("cover.jpg", "folder.jpg", "front.jpg", "albumart.jpg", "cover.png", "folder.png")) {
            val f = File(t.folderPath, n)
            if (f.exists()) {
                val o = BitmapFactory.Options().apply { inSampleSize = sample(f.absolutePath, size) }
                BitmapFactory.decodeFile(f.absolutePath, o)?.let { return it }
            }
        }
        return null
    }

    private fun sample(path: String, size: Int): Int {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, o)
        return calc(o.outWidth, o.outHeight, size)
    }

    private fun calc(w: Int, h: Int, size: Int): Int {
        var s = 1
        while (w / (s * 2) >= size && h / (s * 2) >= size) s *= 2
        return s
    }

    private fun decode(bytes: ByteArray, size: Int): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
        val o2 = BitmapFactory.Options().apply { inSampleSize = calc(o.outWidth, o.outHeight, size) }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o2)
    }

    /** Cor média da capa, usada para tingir o fundo do player. */
    fun averageColor(b: Bitmap): Int = Bitmap.createScaledBitmap(b, 1, 1, true).getPixel(0, 0)
}
