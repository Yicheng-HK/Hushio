package org.hushio.app.audio

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

class RemoteAudioRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val cacheDir = File(appContext.filesDir, CACHE_DIR_NAME).apply { if (!exists()) mkdirs() }
    private val manifestCacheFile = File(appContext.filesDir, MANIFEST_CACHE_FILE)

    private val cachedFileIndex = ConcurrentHashMap<String, File>()
    private val knownMissing = ConcurrentHashMap.newKeySet<String>()
    private val activeDownloads = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    var onTracksDeleted: ((Set<String>) -> Unit)? = null

    private val _manifest = MutableStateFlow(RemoteManifest())
    val manifest: StateFlow<RemoteManifest> = _manifest.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _cachedIds = MutableStateFlow<Set<String>>(emptySet())
    val cachedIds: StateFlow<Set<String>> = _cachedIds.asStateFlow()

    private val _downloadingProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadingProgress: StateFlow<Map<String, Float>> = _downloadingProgress.asStateFlow()

    private val _downloadErrors = MutableStateFlow<Map<String, String>>(emptyMap())
    val downloadErrors: StateFlow<Map<String, String>> = _downloadErrors.asStateFlow()

    private val _cacheSizeBytes = MutableStateFlow(0L)
    val cacheSizeBytes: StateFlow<Long> = _cacheSizeBytes.asStateFlow()

    suspend fun ensureLoaded() {
        if (_loaded.value) return
        withContext(Dispatchers.IO) {
            if (_loaded.value) return@withContext
            val rawJson = when {
                manifestCacheFile.exists() && manifestCacheFile.length() > 0L ->
                    try {
                        manifestCacheFile.readText(Charsets.UTF_8)
                    } catch (_: Exception) {
                        readBundledManifest()
                    }
                else -> readBundledManifest()
            }
            if (!rawJson.isNullOrBlank()) {
                val parsed = parseManifest(rawJson)
                if (parsed.sounds.isNotEmpty()) {
                    _manifest.value = parsed
                } else {
                    readBundledManifest()?.let { _manifest.value = parseManifest(it) }
                }
            }
            reindexCache()
            _loaded.value = true
        }
    }

    suspend fun refreshManifest(): Result<Unit> = withContext(Dispatchers.IO) {
        if (_refreshing.value) return@withContext Result.success(Unit)
        _refreshing.value = true
        try {
            val timestamp = System.currentTimeMillis()
        val urls = buildCandidateUrls(MANIFEST_RAW_URL).map { "$it?t=$timestamp" }
        var lastError: Exception? = null
        for (url in urls) {
            try {
                val body = fetchString(url)
                val parsed = parseManifest(body)
                if (parsed.sounds.isEmpty()) throw IOException("目录内容为空")
                manifestCacheFile.writeText(body, Charsets.UTF_8)
                _manifest.value = parsed
                _loaded.value = true
                return@withContext Result.success(Unit)
            } catch (e: Exception) {
                lastError = e
            }
        }
        Result.failure(lastError ?: IOException("刷新失败"))
        } finally {
            _refreshing.value = false
        }
    }

    fun getCachedFile(soundId: String): File? {
        cachedFileIndex[soundId]?.let { file ->
            if (file.exists() && file.length() > 0L) return file
            cachedFileIndex.remove(soundId)
        }
        if (knownMissing.contains(soundId)) return null
        val found = cacheDir.listFiles()?.firstOrNull { file ->
            file.isFile && !file.name.endsWith(".part") && file.name.startsWith("$soundId.") && file.length() > 0L
        }
        if (found != null) {
            cachedFileIndex[soundId] = found
        } else {
            knownMissing.add(soundId)
        }
        return found
    }

    suspend fun download(sound: RemoteSound): Result<File> = withContext(Dispatchers.IO) {
        getCachedFile(sound.id)?.let { return@withContext Result.success(it) }
        if (!activeDownloads.add(sound.id)) {
            return@withContext Result.failure(IOException("正在下载中"))
        }
        clearError(sound.id)
        setProgress(sound.id, 0f)
        try {
            val ext = sound.format.lowercase().ifBlank {
                sound.remoteUrl.substringAfterLast('.', "ogg").substringBefore('?')
            }
            val target = File(cacheDir, "${sound.id}.$ext")
            val part = File(cacheDir, "${sound.id}.$ext.part")
            val candidateUrls = buildCandidateUrls(sound.remoteUrl)
            var lastError: Exception? = null

            for (url in candidateUrls) {
                for (attempt in 1..MAX_RETRIES) {
                    try {
                        downloadFile(url, part) { progress ->
                            setProgress(sound.id, progress)
                        }
                        if (target.exists()) target.delete()
                        if (!part.renameTo(target)) {
                            part.copyTo(target, overwrite = true)
                            part.delete()
                        }
                        knownMissing.remove(sound.id)
                        cachedFileIndex[sound.id] = target
                        updateCacheStats()
                        return@withContext Result.success(target)
                    } catch (e: NonRetryableHttpException) {
                        part.delete()
                        lastError = e
                        break
                    } catch (e: Exception) {
                        part.delete()
                        lastError = e
                        if (attempt < MAX_RETRIES) {
                            delay(350L * attempt)
                        }
                    }
                }
            }
            val message = lastError?.message ?: "下载失败，请稍后重试"
            setError(sound.id, message)
            Result.failure(lastError ?: IOException(message))
        } finally {
            activeDownloads.remove(sound.id)
            setProgress(sound.id, null)
        }
    }

    suspend fun deleteCache(soundId: String) = withContext(Dispatchers.IO) {
        onTracksDeleted?.invoke(setOf("remote_$soundId"))
        cacheDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith("$soundId.")) {
                file.delete()
            }
        }
        cachedFileIndex.remove(soundId)
        knownMissing.add(soundId)
        clearError(soundId)
        updateCacheStats()
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) {
        val trackIds = _cachedIds.value.mapTo(mutableSetOf()) { "remote_$it" }
        if (trackIds.isNotEmpty()) {
            onTracksDeleted?.invoke(trackIds)
        }
        cacheDir.listFiles()?.forEach { it.delete() }
        cachedFileIndex.clear()
        knownMissing.clear()
        _downloadErrors.value = emptyMap()
        updateCacheStats()
    }

    private fun reindexCache() {
        cachedFileIndex.clear()
        knownMissing.clear()
        cacheDir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.endsWith(".part")) {
                file.delete()
            } else if (file.isFile && file.length() > 0L) {
                val id = file.name.substringBeforeLast('.')
                if (id.isNotBlank()) cachedFileIndex[id] = file
            }
        }
        updateCacheStats()
    }

    private fun updateCacheStats() {
        val files = cacheDir.listFiles()?.filter { it.isFile && !it.name.endsWith(".part") && it.length() > 0L }.orEmpty()
        _cachedIds.value = files.mapTo(mutableSetOf()) { it.name.substringBeforeLast('.') }
        _cacheSizeBytes.value = files.sumOf { it.length() }
    }

    private fun setProgress(soundId: String, value: Float?) {
        _downloadingProgress.value = _downloadingProgress.value.toMutableMap().apply {
            if (value == null) remove(soundId) else put(soundId, value.coerceIn(0f, 1f))
        }
    }

    private fun setError(soundId: String, message: String) {
        _downloadErrors.value = _downloadErrors.value.toMutableMap().apply {
            put(soundId, message)
        }
    }

    private fun clearError(soundId: String) {
        if (_downloadErrors.value.containsKey(soundId)) {
            _downloadErrors.value = _downloadErrors.value.toMutableMap().apply { remove(soundId) }
        }
    }

    private fun readBundledManifest(): String? = try {
        appContext.assets.open(ASSET_MANIFEST_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
    } catch (_: Exception) {
        null
    }

    private fun buildCandidateUrls(rawUrl: String): List<String> {
        val githubRegex = Regex("https://raw\\.githubusercontent\\.com/([^/]+)/([^/]+)/([^/]+)/(.+)")
        val jsdelivrRegex = Regex("https://(?:cdn|fastly|gcore|testingcf)\\.jsdelivr\\.net/gh/([^/]+)/([^/]+)@([^/]+)/(.+)")
        val parts = githubRegex.find(rawUrl)?.destructured ?: jsdelivrRegex.find(rawUrl)?.destructured
        if (parts != null) {
            val (owner, repo, branch, path) = parts
            val baseGithub = "https://raw.githubusercontent.com/$owner/$repo/$branch/$path"
            return (JSDELIVR_MIRRORS.map { host ->
                "https://$host/gh/$owner/$repo@$branch/$path"
            } + baseGithub).distinct()
        }
        return listOf(rawUrl)
    }

    private fun fetchString(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = MANIFEST_READ_TIMEOUT_MS
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json, text/plain, */*")
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("HTTP $code")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun downloadFile(urlString: String, target: File, onProgress: (Float) -> Unit) {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = FILE_READ_TIMEOUT_MS
            requestMethod = "GET"
        }
        try {
            val code = conn.responseCode
            if (code == 403 || code == 404) {
                throw NonRetryableHttpException("资源不可用 (HTTP $code)")
            }
            if (code !in 200..299) {
                throw IOException("HTTP $code")
            }
            val total = conn.contentLengthLong
            var readTotal = 0L
            var lastReported = -1
            conn.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        output.write(buffer, 0, read)
                        readTotal += read
                        if (total > 0L) {
                            val pct = ((readTotal * 100L) / total).toInt().coerceIn(0, 100)
                            if (pct != lastReported) {
                                lastReported = pct
                                onProgress(pct / 100f)
                            }
                        }
                    }
                    output.flush()
                }
            }
            if (readTotal <= 0L) throw IOException("文件为空")
        } finally {
            conn.disconnect()
        }
    }

    private fun parseManifest(json: String): RemoteManifest {
        return try {
            val root = JSONObject(json)
            val version = root.optString("version", "")
            val categoriesArray = root.optJSONArray("categories")
            val categories = buildList {
                if (categoriesArray != null) {
                    for (i in 0 until categoriesArray.length()) {
                        val obj = categoriesArray.optJSONObject(i) ?: continue
                        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val name = obj.optString("name", id)
                        add(RemoteCategory(id = id, name = name, order = obj.optInt("order", i)))
                    }
                }
            }.sortedBy { it.order }

            val soundsArray = root.optJSONArray("sounds")
            val sounds = buildList {
                if (soundsArray != null) {
                    for (i in 0 until soundsArray.length()) {
                        val obj = soundsArray.optJSONObject(i) ?: continue
                        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val remoteUrl = obj.optString("remoteUrl").takeIf { it.isNotBlank() } ?: continue
                        add(
                            RemoteSound(
                                id = id,
                                name = obj.optString("name", id),
                                categoryId = obj.optString("category", "nature"),
                                remoteUrl = remoteUrl,
                                format = obj.optString("format", "ogg"),
                                order = obj.optInt("order", i),
                            ),
                        )
                    }
                }
            }.sortedBy { it.order }

            RemoteManifest(version = version, categories = categories, sounds = sounds)
        } catch (_: Exception) {
            RemoteManifest()
        }
    }

    private class NonRetryableHttpException(message: String) : IOException(message)

    companion object {
        private const val CACHE_DIR_NAME = "audio_cache"
        private const val MANIFEST_CACHE_FILE = "remote_manifest_cache.json"
        private const val ASSET_MANIFEST_NAME = "sounds_remote.json"
        private const val MANIFEST_RAW_URL =
            "https://raw.githubusercontent.com/Tosencen/XMSLEEP/main/sounds_remote.json"
        // Prefer jsDelivr edges reachable directly on mainland networks; keep cdn + raw as fallbacks.
        private val JSDELIVR_MIRRORS = listOf(
            "fastly.jsdelivr.net",
            "testingcf.jsdelivr.net",
            "gcore.jsdelivr.net",
            "cdn.jsdelivr.net",
        )
        private const val CONNECT_TIMEOUT_MS = 6_000
        private const val MANIFEST_READ_TIMEOUT_MS = 12_000
        private const val FILE_READ_TIMEOUT_MS = 60_000
        private const val MAX_RETRIES = 1

        @Volatile
        private var instance: RemoteAudioRepository? = null

        fun getInstance(context: Context): RemoteAudioRepository =
            instance ?: synchronized(this) {
                instance ?: RemoteAudioRepository(context).also { instance = it }
            }

        fun formatBytes(bytes: Long): String {
            if (bytes < 1024L) return "$bytes B"
            val kb = bytes / 1024.0
            if (kb < 1024.0) return "%.0f KB".format(kb)
            val mb = kb / 1024.0
            return "%.1f MB".format(mb)
        }
    }
}
