package org.hushio.app.audio

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.hushio.app.prefs.HushioPrefs
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class ImportedAudioManager private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = HushioPrefs(appContext)
    private val dir = File(appContext.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    @Volatile
    var onTracksDeleted: ((Set<String>) -> Unit)? = null

    private val _audios = MutableStateFlow<List<ImportedAudio>>(emptyList())
    val audios: StateFlow<List<ImportedAudio>> = _audios.asStateFlow()

    @Volatile
    private var initialized = false

    sealed interface ImportResult {
        data class Success(val audio: ImportedAudio) : ImportResult
        data class Error(val message: String) : ImportResult
    }

    fun ensureInitialized() {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            initialized = true
            val stored = readMetadata()
            val valid = stored.filter { File(dir, it.fileName).exists() }
            if (valid.size != stored.size) {
                writeMetadata(valid)
            }
            val keepNames = valid.mapTo(mutableSetOf()) { it.fileName }
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.name !in keepNames) {
                    try {
                        file.delete()
                    } catch (_: Exception) {
                    }
                }
            }
            _audios.value = valid.sortedByDescending { it.importedAt }
        }
    }

    fun getFile(audio: ImportedAudio): File = File(dir, audio.fileName)

    suspend fun importFromUri(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        ensureInitialized()
        val current = _audios.value
        if (current.size >= MAX_COUNT) {
            return@withContext ImportResult.Error("最多支持导入 $MAX_COUNT 个本地音频")
        }
        try {
            val (rawName, declaredSize) = queryUriMeta(uri)
            val ext = rawName?.substringAfterLast('.', "")?.lowercase().orEmpty()
            if (ext !in ALLOWED_EXTENSIONS) {
                return@withContext ImportResult.Error("仅支持 MP3 / M4A / AAC / WAV / OGG / FLAC")
            }
            if (declaredSize > MAX_FILE_SIZE_BYTES) {
                return@withContext ImportResult.Error("单个文件不能超过 200 MB")
            }
            if (declaredSize > 0L && !hasEnoughSpace(declaredSize)) {
                return@withContext ImportResult.Error("存储空间不足")
            }

            val id = ID_PREFIX + UUID.randomUUID().toString().replace("-", "")
            val fileName = "$id.$ext"
            val target = File(dir, fileName)

            val copied = copyStream(uri, target)
            if (!copied) {
                target.delete()
                return@withContext ImportResult.Error("读取或复制音频失败")
            }

            val durationMs = readDuration(target)
            if (durationMs <= 0L) {
                target.delete()
                return@withContext ImportResult.Error("无法解析音频时长，文件可能已损坏")
            }

            val originalName = rawName ?: fileName
            val displayName = sanitizeName(originalName.substringBeforeLast('.', originalName))
                .ifBlank { originalName }
            val audio = ImportedAudio(
                id = id,
                displayName = displayName,
                fileName = fileName,
                durationMs = durationMs,
                sizeBytes = target.length(),
                importedAt = System.currentTimeMillis(),
                originalName = originalName,
            )
            val updated = (readMetadata().filterNot { it.id == audio.id } + audio)
                .sortedByDescending { it.importedAt }
            writeMetadata(updated)
            _audios.value = updated
            ImportResult.Success(audio)
        } catch (_: Exception) {
            ImportResult.Error("导入失败，请检查文件是否可用")
        }
    }

    suspend fun rename(id: String, newName: String) = withContext(Dispatchers.IO) {
        val clean = sanitizeName(newName)
        if (clean.isBlank()) return@withContext
        val updated = readMetadata().map { audio ->
            if (audio.id == id) audio.copy(displayName = clean) else audio
        }.sortedByDescending { it.importedAt }
        writeMetadata(updated)
        _audios.value = updated
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        onTracksDeleted?.invoke(setOf(id))
        val list = readMetadata()
        list.firstOrNull { it.id == id }?.let { audio ->
            try {
                getFile(audio).delete()
            } catch (_: Exception) {
            }
        }
        val remaining = list.filterNot { it.id == id }.sortedByDescending { it.importedAt }
        writeMetadata(remaining)
        _audios.value = remaining
    }

    private fun hasEnoughSpace(bytes: Long): Boolean {
        return try {
            val needed = bytes + bytes / 5L
            StatFs(dir.absolutePath).availableBytes >= needed
        } catch (_: Exception) {
            true
        }
    }

    private fun queryUriMeta(uri: Uri): Pair<String?, Long> {
        var name: String? = null
        var size = -1L
        try {
            appContext.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) name = cursor.getString(nameIdx)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        } catch (_: Exception) {
        }
        return name to size
    }

    private fun copyStream(uri: Uri, target: File): Boolean {
        val input = appContext.contentResolver.openInputStream(uri) ?: return false
        return try {
            input.use { source ->
                target.outputStream().use { sink ->
                    val buffer = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val read = source.read(buffer)
                        if (read < 0) break
                        total += read
                        if (total > MAX_FILE_SIZE_BYTES) return false
                        sink.write(buffer, 0, read)
                    }
                    sink.flush()
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun readDuration(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun sanitizeName(raw: String): String =
        raw.replace('\n', ' ').replace('\r', ' ').trim().take(MAX_NAME_LENGTH)

    private fun readMetadata(): List<ImportedAudio> {
        val raw = prefs.importedAudiosJson
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val fileName = obj.optString("fileName").takeIf { it.isNotBlank() } ?: continue
                    add(
                        ImportedAudio(
                            id = id,
                            displayName = obj.optString("displayName", fileName),
                            fileName = fileName,
                            durationMs = obj.optLong("durationMs", 0L),
                            sizeBytes = obj.optLong("sizeBytes", 0L),
                            importedAt = obj.optLong("importedAt", 0L),
                            originalName = obj.optString("originalName", fileName),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeMetadata(list: List<ImportedAudio>) {
        val array = JSONArray()
        list.forEach { audio ->
            array.put(
                JSONObject().apply {
                    put("id", audio.id)
                    put("displayName", audio.displayName)
                    put("fileName", audio.fileName)
                    put("durationMs", audio.durationMs)
                    put("sizeBytes", audio.sizeBytes)
                    put("importedAt", audio.importedAt)
                    put("originalName", audio.originalName)
                },
            )
        }
        prefs.importedAudiosJson = array.toString()
    }

    companion object {
        const val MAX_COUNT = 50
        const val MAX_FILE_SIZE_BYTES = 200L * 1024 * 1024
        const val MAX_NAME_LENGTH = 30
        private const val DIR_NAME = "user_audio"
        private const val ID_PREFIX = "local_"
        val ALLOWED_EXTENSIONS = setOf("mp3", "m4a", "aac", "wav", "ogg", "flac")

        @Volatile
        private var instance: ImportedAudioManager? = null

        fun getInstance(context: Context): ImportedAudioManager =
            instance ?: synchronized(this) {
                instance ?: ImportedAudioManager(context).also { instance = it }
            }

        fun formatDuration(ms: Long): String {
            val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
            val minutes = totalSeconds / 60L
            val seconds = totalSeconds % 60L
            return "%d:%02d".format(minutes, seconds)
        }
    }
}
