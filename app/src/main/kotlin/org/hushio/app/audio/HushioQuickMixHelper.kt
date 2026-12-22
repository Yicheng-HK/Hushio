package org.hushio.app.audio

import android.content.Context
import android.net.Uri
import org.hushio.app.i18n.HushioLanguage
import org.hushio.app.i18n.HushioStrings
import org.hushio.app.i18n.SoundTranslations
import org.hushio.app.prefs.HushioPrefs
import org.hushio.app.prefs.SavedCollectionsStore
import org.hushio.app.state.ComboTrack
import org.hushio.app.state.SoundComboItem
import org.hushio.app.ui.components.builtinCategoryId
import org.hushio.app.ui.components.resolveSoundIconKey
import org.json.JSONArray
import org.json.JSONObject

data class QuickPanelSoundItem(
    val id: String,
    val title: String,
    val iconKey: String,
    val defaultVolume: Float,
    val externalTrack: ExternalTrack? = null,
)

data class QuickPanelSections(
    val favorites: List<QuickPanelSoundItem>,
    val frequentAndCurated: List<QuickPanelSoundItem>,
)

object HushioQuickMixHelper {
    const val FALLBACK_SOUND_ID = "umbrella_rain"

    /** Ordered curated built-in sounds shown in the Control Center floating panel. */
    val CuratedSoundIds: List<String> = listOf(
        "umbrella_rain",
        "heavy_rain",
        "thunder",
        "campfire",
        "forest_birds",
        "wind",
        "rowing",
        "drifting",
        "snow_walking",
        "morning_coffee",
        "library",
        "clock",
    )

    fun saveLastMix(prefs: HushioPrefs, ids: Set<String>, volumes: Map<String, Float>) {
        if (ids.isEmpty()) return
        val array = JSONArray()
        ids.forEach { id ->
            val defaultVol = SoundCatalog.find(id)?.defaultVolume ?: 0.55f
            val vol = (volumes[id] ?: defaultVol).coerceIn(0f, 1f)
            array.put(
                JSONObject().apply {
                    put("id", id)
                    put("vol", vol.toDouble())
                },
            )
        }
        prefs.lastPlayedMixJson = array.toString()
    }

    fun loadLastMix(prefs: HushioPrefs): List<ComboTrack> {
        val raw = prefs.lastPlayedMixJson
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val vol = obj.optDouble("vol", 0.55).toFloat().coerceIn(0f, 1f)
                    add(ComboTrack(trackId = id, volume = vol))
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Resolves playable targets (built-in, cached remote, or existing local audio) without network IO. */
    suspend fun resolveLocalTargets(
        context: Context,
        tracks: List<ComboTrack>,
        lang: HushioLanguage,
    ): Pair<List<Pair<String, Float>>, Map<String, ExternalTrack>> {
        val needsRemote = tracks.any { it.trackId.startsWith("remote_") }
        val needsLocal = tracks.any { it.trackId.startsWith("local_") }
        val repository = if (needsRemote) {
            RemoteAudioRepository.getInstance(context).also { it.ensureLoaded() }
        } else {
            null
        }
        val importer = if (needsLocal) {
            ImportedAudioManager.getInstance(context).also { it.ensureInitialized() }
        } else {
            null
        }
        val strings = HushioStrings.forLanguage(lang)
        val targets = mutableListOf<Pair<String, Float>>()
        val externals = mutableMapOf<String, ExternalTrack>()

        tracks.forEach { ct ->
            when {
                SoundCatalog.find(ct.trackId) != null -> {
                    targets.add(ct.trackId to ct.volume)
                }
                ct.trackId.startsWith("remote_") && repository != null -> {
                    val sound = repository.manifest.value.sounds.firstOrNull { it.trackId == ct.trackId }
                    val file = sound?.let { repository.getCachedFile(it.id) }
                    if (sound != null && file != null) {
                        val catName = repository.manifest.value.categories
                            .firstOrNull { it.id == sound.categoryId }
                            ?.let { SoundTranslations.categoryName(it.id, it.name, lang) }
                            .orEmpty()
                        externals[sound.trackId] = ExternalTrack(
                            id = sound.trackId,
                            title = SoundTranslations.soundName(sound.trackId, sound.name, lang),
                            subtitle = catName,
                            iconKey = resolveSoundIconKey(sound.id, sound.name, sound.categoryId, "wave_sine"),
                            uri = Uri.fromFile(file),
                        )
                        targets.add(sound.trackId to ct.volume)
                    }
                }
                ct.trackId.startsWith("local_") && importer != null -> {
                    val audio = importer.audios.value.firstOrNull { it.id == ct.trackId }
                    val file = audio?.let { importer.getFile(it) }
                    if (audio != null && file != null && file.exists()) {
                        externals[audio.id] = ExternalTrack(
                            id = audio.id,
                            title = audio.displayName,
                            subtitle = "${strings.localSubtitlePrefix} · ${ImportedAudioManager.formatDuration(audio.durationMs)}",
                            iconKey = resolveSoundIconKey(audio.id, audio.displayName, fallback = "music"),
                            uri = Uri.fromFile(file),
                        )
                        targets.add(audio.id to ct.volume)
                    }
                }
            }
        }
        return targets to externals
    }

    /**
     * Starts the last played mix synchronously when all tracks are built-in (zero coroutine hop
     * so Quick Settings tiles update immediately inside onClick). Returns true if started.
     */
    fun tryPlayLastOrFallbackSync(context: Context, engine: HushioAudioEngine): Boolean {
        val prefs = HushioPrefs(context)
        val last = loadLastMix(prefs)
        if (last.isEmpty()) {
            val fallbackVol = SoundCatalog.find(FALLBACK_SOUND_ID)?.defaultVolume ?: 0.70f
            engine.switchToCombo(
                listOf(FALLBACK_SOUND_ID to prefs.getVolume(FALLBACK_SOUND_ID, fallbackVol)),
                emptyMap(),
            )
            return true
        }
        val needsExternal = last.any { it.trackId.startsWith("remote_") || it.trackId.startsWith("local_") }
        if (needsExternal) return false
        val targets = last.mapNotNull { ct ->
            if (SoundCatalog.find(ct.trackId) != null) ct.trackId to ct.volume else null
        }
        if (targets.isNotEmpty()) {
            engine.switchToCombo(targets, emptyMap())
        } else {
            val fallbackVol = SoundCatalog.find(FALLBACK_SOUND_ID)?.defaultVolume ?: 0.70f
            engine.switchToCombo(
                listOf(FALLBACK_SOUND_ID to prefs.getVolume(FALLBACK_SOUND_ID, fallbackVol)),
                emptyMap(),
            )
        }
        return true
    }

    /** Resumes the last mix immediately; falls back to a built-in rain sound if nothing cached is available. */
    suspend fun playLastOrFallback(context: Context, engine: HushioAudioEngine) {
        if (tryPlayLastOrFallbackSync(context, engine)) return
        val prefs = HushioPrefs(context)
        val lang = HushioLanguage.resolve(prefs.languageCode)
        val last = loadLastMix(prefs)
        val (targets, externals) = resolveLocalTargets(context, last, lang)
        if (targets.isNotEmpty()) {
            engine.switchToCombo(targets, externals)
            return
        }
        val fallbackVol = SoundCatalog.find(FALLBACK_SOUND_ID)?.defaultVolume ?: 0.70f
        engine.switchToCombo(
            listOf(FALLBACK_SOUND_ID to prefs.getVolume(FALLBACK_SOUND_ID, fallbackVol)),
            emptyMap(),
        )
    }

    /** Best-effort subtitle for immediate optimistic tile updates before async external resolution. */
    fun predictNextSubtitle(context: Context, lang: HushioLanguage, strings: HushioStrings): String {
        val prefs = HushioPrefs(context)
        val lastIds = loadLastMix(prefs).mapTo(mutableSetOf()) { it.trackId }
        if (lastIds.isEmpty()) {
            return SoundTranslations.builtInName(FALLBACK_SOUND_ID, lang)
        }
        return activeSubtitle(context, lastIds, lang, strings)
    }

    /** Human-readable subtitle for the QS tile when playback is active. */
    fun activeSubtitle(
        context: Context,
        playingIds: Set<String>,
        lang: HushioLanguage,
        strings: HushioStrings,
    ): String {
        if (playingIds.isEmpty()) return ""
        val prefs = HushioPrefs(context)
        val combos = SavedCollectionsStore.loadCombos(prefs)
        matchingCombo(playingIds, combos)?.let { return it.name }
        if (playingIds.size > 1) return strings.playCount(playingIds.size)
        val singleId = playingIds.first()
        SoundCatalog.find(singleId)?.let { return SoundTranslations.soundName(it.id, it.title, lang) }
        if (singleId.startsWith("remote_")) {
            val repo = RemoteAudioRepository.getInstance(context)
            repo.manifest.value.sounds.firstOrNull { it.trackId == singleId }?.let {
                return SoundTranslations.soundName(it.trackId, it.name, lang)
            }
        }
        if (singleId.startsWith("local_")) {
            val importer = ImportedAudioManager.getInstance(context)
            importer.audios.value.firstOrNull { it.id == singleId }?.let { return it.displayName }
        }
        return strings.playCount(1)
    }

    fun matchingCombo(playingIds: Set<String>, combos: List<SoundComboItem>): SoundComboItem? {
        if (playingIds.isEmpty()) return null
        return combos.firstOrNull { combo ->
            combo.tracks.mapTo(mutableSetOf()) { it.trackId } == playingIds
        }
    }

    fun loadPlayCounts(prefs: HushioPrefs): Map<String, Int> {
        val raw = prefs.soundPlayCountsJson
        if (raw.isBlank()) return emptyMap()
        return try {
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val count = obj.optInt(key, 0)
                    if (key.isNotBlank() && count > 0) put(key, count)
                }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun incrementPlayCounts(prefs: HushioPrefs, ids: Collection<String>) {
        if (ids.isEmpty()) return
        val counts = loadPlayCounts(prefs).toMutableMap()
        var changed = false
        ids.forEach { id ->
            if (id.isNotBlank()) {
                counts[id] = (counts[id] ?: 0) + 1
                changed = true
            }
        }
        if (!changed) return
        val obj = JSONObject()
        counts.forEach { (id, count) -> obj.put(id, count) }
        prefs.soundPlayCountsJson = obj.toString()
    }

    /**
     * Builds instant-playable sections for the Control Center floating panel:
     * favorites first (in saved order), then remaining tracks ranked by usage count
     * with curated built-in sounds filling out ties. Uncached remote tracks are skipped.
     */
    suspend fun loadQuickPanelSections(
        context: Context,
        lang: HushioLanguage,
        maxOtherCount: Int = 12,
    ): QuickPanelSections {
        val prefs = HushioPrefs(context)
        val strings = HushioStrings.forLanguage(lang)
        val favoriteIds = SavedCollectionsStore.loadFavoriteIds(prefs)
        val playCounts = loadPlayCounts(prefs)
        val allCandidateIds = LinkedHashSet<String>().apply {
            addAll(favoriteIds)
            addAll(playCounts.keys)
            addAll(CuratedSoundIds)
        }
        val needsRemote = allCandidateIds.any { it.startsWith("remote_") }
        val needsLocal = allCandidateIds.any { it.startsWith("local_") }
        val repo = if (needsRemote) RemoteAudioRepository.getInstance(context).also { it.ensureLoaded() } else null
        val importer = if (needsLocal) ImportedAudioManager.getInstance(context).also { it.ensureInitialized() } else null

        val favoriteItems = favoriteIds.mapNotNull { id ->
            resolveQuickPanelItem(id, lang, repo, importer, strings)
        }
        val favoriteIdSet = favoriteItems.mapTo(mutableSetOf()) { it.id }

        val curatedOrder = CuratedSoundIds.withIndex().associate { it.value to it.index }
        val otherIds = (playCounts.keys + CuratedSoundIds)
            .distinct()
            .filterNot { it in favoriteIdSet }
            .sortedWith(
                compareByDescending<String> { playCounts[it] ?: 0 }
                    .thenBy { curatedOrder[it] ?: Int.MAX_VALUE },
            )
        val otherItems = buildList {
            for (id in otherIds) {
                if (size >= maxOtherCount) break
                resolveQuickPanelItem(id, lang, repo, importer, strings)?.let(::add)
            }
        }
        return QuickPanelSections(favorites = favoriteItems, frequentAndCurated = otherItems)
    }

    private fun resolveQuickPanelItem(
        id: String,
        lang: HushioLanguage,
        repo: RemoteAudioRepository?,
        importer: ImportedAudioManager?,
        strings: HushioStrings,
    ): QuickPanelSoundItem? {
        SoundCatalog.find(id)?.let { spec ->
            return QuickPanelSoundItem(
                id = spec.id,
                title = SoundTranslations.soundName(spec.id, spec.title, lang),
                iconKey = resolveSoundIconKey(spec.id, spec.title, builtinCategoryId(spec.id), spec.iconKey),
                defaultVolume = spec.defaultVolume,
            )
        }
        if (id.startsWith("remote_") && repo != null) {
            val sound = repo.manifest.value.sounds.firstOrNull { it.trackId == id } ?: return null
            val file = repo.getCachedFile(sound.id) ?: return null
            val catName = repo.manifest.value.categories
                .firstOrNull { it.id == sound.categoryId }
                ?.let { SoundTranslations.categoryName(it.id, it.name, lang) }
                .orEmpty()
            val title = SoundTranslations.soundName(sound.trackId, sound.name, lang)
            val iconKey = resolveSoundIconKey(sound.id, sound.name, sound.categoryId, "wave_sine")
            return QuickPanelSoundItem(
                id = sound.trackId,
                title = title,
                iconKey = iconKey,
                defaultVolume = 0.55f,
                externalTrack = ExternalTrack(
                    id = sound.trackId,
                    title = title,
                    subtitle = catName,
                    iconKey = iconKey,
                    uri = Uri.fromFile(file),
                ),
            )
        }
        if (id.startsWith("local_") && importer != null) {
            val audio = importer.audios.value.firstOrNull { it.id == id } ?: return null
            val file = importer.getFile(audio)
            if (!file.exists()) return null
            val iconKey = resolveSoundIconKey(audio.id, audio.displayName, fallback = "music")
            return QuickPanelSoundItem(
                id = audio.id,
                title = audio.displayName,
                iconKey = iconKey,
                defaultVolume = 0.55f,
                externalTrack = ExternalTrack(
                    id = audio.id,
                    title = audio.displayName,
                    subtitle = "${strings.localSubtitlePrefix} · ${ImportedAudioManager.formatDuration(audio.durationMs)}",
                    iconKey = iconKey,
                    uri = Uri.fromFile(file),
                ),
            )
        }
        return null
    }
}
