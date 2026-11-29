package com.meuapp.player.cloud

import org.json.JSONObject

/** Arquivo de áudio como listado pelo Drive (sem tags: o Drive não expõe metadados de áudio). */
data class DriveFile(
    val id: String,
    val name: String,
    val mimeType: String,
    val size: Long,
    val modifiedTime: String,
    val md5: String?,
    val format: CloudFormat,
    val createdTime: String = "",
    val parentId: String = ""          // pasta onde o arquivo está (primeiro pai)
)

data class DriveFolder(val id: String, val name: String, val parentId: String)

/** Atalho do Drive: está na pasta [parentId] e aponta para o arquivo [targetId]. */
data class DriveShortcut(val id: String, val targetId: String, val parentId: String)

/** Arquivo qualquer (não só áudio) achado por nome; usado para o JSON de playlists. */
data class DriveNamedFile(val id: String, val name: String, val modifiedTime: String, val size: Long)

/** Uma entrada do feed de mudanças (changes.list). [file] é null quando o arquivo foi removido ou não é áudio. */
data class DriveChange(val fileId: String, val removed: Boolean, val file: DriveFile?)

data class ChangesPage(val changes: List<DriveChange>, val nextPageToken: String?, val newStartPageToken: String?)
data class FilesPage(val files: List<DriveFile>, val nextPageToken: String?)
data class DriveAbout(val displayName: String, val email: String, val usageBytes: Long, val limitBytes: Long)

/** Interpretação defensiva das respostas JSON. Entradas inválidas são ignoradas, nunca derrubam o app. */
object DriveJson {
    fun parseFile(o: JSONObject?): DriveFile? {
        if (o == null) return null
        val id = o.optString("id").takeIf { it.isNotBlank() && it.length <= 200 && ID_REGEX.matches(it) } ?: return null
        if (o.optBoolean("trashed", false)) return null
        val name = o.optString("name").takeIf { it.isNotBlank() } ?: return null
        val mime = o.optString("mimeType")
        if (mime == "application/vnd.google-apps.folder") return null
        val fmt = CloudFormat.detect(name, mime) ?: return null
        // O Drive devolve "size" como texto; ausente em arquivos nativos do Google (que não são áudio).
        val size = o.optString("size").toLongOrNull() ?: return null
        if (size <= 0L) return null
        return DriveFile(id, name, mime, size, o.optString("modifiedTime"), o.optString("md5Checksum").ifBlank { null }, fmt, o.optString("createdTime"),
            o.optJSONArray("parents")?.optString(0).orEmpty())
    }

    fun parseFilesPage(text: String): FilesPage {
        val j = JSONObject(text)
        val arr = j.optJSONArray("files")
        val out = ArrayList<DriveFile>()
        if (arr != null) for (i in 0 until arr.length()) parseFile(arr.optJSONObject(i))?.let { out += it }
        return FilesPage(out, j.optString("nextPageToken").ifBlank { null })
    }

    /** Pastas do Drive (id, nome, pasta-pai) e o token da próxima página. */
    fun parseFoldersPage(text: String): Pair<List<DriveFolder>, String?> {
        val j = JSONObject(text)
        val arr = j.optJSONArray("files")
        val out = ArrayList<DriveFolder>()
        if (arr != null) for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").takeIf { it.isNotBlank() && ID_REGEX.matches(it) } ?: continue
            out += DriveFolder(id, o.optString("name"), o.optJSONArray("parents")?.optString(0).orEmpty())
        }
        return out to j.optString("nextPageToken").ifBlank { null }
    }

    /** Atalhos e o token da próxima página. Atalho na lixeira, sem destino ou sem pasta é ignorado. */
    fun parseShortcutsPage(text: String): Pair<List<DriveShortcut>, String?> {
        val j = JSONObject(text)
        val arr = j.optJSONArray("files")
        val out = ArrayList<DriveShortcut>()
        if (arr != null) for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optBoolean("trashed", false)) continue
            val id = o.optString("id").takeIf { ID_REGEX.matches(it) } ?: continue
            val target = o.optJSONObject("shortcutDetails")?.optString("targetId").orEmpty().takeIf { ID_REGEX.matches(it) } ?: continue
            val parent = o.optJSONArray("parents")?.optString(0).orEmpty().takeIf { it.isNotBlank() } ?: continue
            out += DriveShortcut(id, target, parent)
        }
        return out to j.optString("nextPageToken").ifBlank { null }
    }

    /** Arquivos achados por nome (id, nome, data, tamanho). Entradas inválidas ou na lixeira são ignoradas. */
    fun parseNamedFiles(text: String): List<DriveNamedFile> {
        val arr = JSONObject(text).optJSONArray("files") ?: return emptyList()
        val out = ArrayList<DriveNamedFile>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").takeIf { it.isNotBlank() && it.length <= 200 && ID_REGEX.matches(it) } ?: continue
            if (o.optBoolean("trashed", false)) continue
            out += DriveNamedFile(id, o.optString("name"), o.optString("modifiedTime"), o.optString("size").toLongOrNull() ?: 0L)
        }
        return out
    }

    fun parseChangesPage(text: String): ChangesPage {
        val j = JSONObject(text)
        val arr = j.optJSONArray("changes")
        val out = ArrayList<DriveChange>()
        if (arr != null) for (i in 0 until arr.length()) {
            val c = arr.optJSONObject(i) ?: continue
            val id = c.optString("fileId").takeIf { it.isNotBlank() && ID_REGEX.matches(it) } ?: continue
            val removed = c.optBoolean("removed", false)
            // Arquivo na lixeira conta como removido; parseFile devolve null para trashed e para não-áudio.
            out += DriveChange(id, removed, if (removed) null else parseFile(c.optJSONObject("file")))
        }
        return ChangesPage(out, j.optString("nextPageToken").ifBlank { null }, j.optString("newStartPageToken").ifBlank { null })
    }

    fun parseAbout(text: String): DriveAbout {
        val j = JSONObject(text)
        val u = j.optJSONObject("user")
        val q = j.optJSONObject("storageQuota")
        return DriveAbout(
            u?.optString("displayName").orEmpty(), u?.optString("emailAddress").orEmpty(),
            q?.optString("usage")?.toLongOrNull() ?: 0L,
            q?.optString("limit")?.toLongOrNull() ?: 0L   // 0 = ilimitado/desconhecido
        )
    }

    /** Extrai apenas o campo "reason" do erro JSON do Google. */
    fun parseErrorReason(text: String): String? = try {
        JSONObject(text).optJSONObject("error")?.optJSONArray("errors")?.optJSONObject(0)?.optString("reason")
            ?: JSONObject(text).optString("error").ifBlank { null }
    } catch (e: Exception) { null }

    private val ID_REGEX = Regex("^[A-Za-z0-9_-]+$")
}
