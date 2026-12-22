package org.hushio.app.prefs

import org.hushio.app.state.ComboTrack
import org.hushio.app.state.SoundComboItem
import org.json.JSONArray
import org.json.JSONObject

object SavedCollectionsStore {
    const val MAX_COMBOS = 20
    const val MAX_COMBO_NAME_LENGTH = 18

    fun loadFavoriteIds(prefs: HushioPrefs): List<String> {
        val raw = prefs.favoriteIdsJson
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val id = array.optString(i).trim()
                    if (id.isNotBlank() && id !in this) add(id)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveFavoriteIds(prefs: HushioPrefs, ids: List<String>) {
        val array = JSONArray()
        ids.distinct().forEach { id ->
            if (id.isNotBlank()) array.put(id)
        }
        prefs.favoriteIdsJson = array.toString()
    }

    fun loadCombos(prefs: HushioPrefs): List<SoundComboItem> {
        val raw = prefs.savedCombosJson
        if (raw.isBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").trim().takeIf { it.isNotBlank() } ?: continue
                    val tracksArray = obj.optJSONArray("tracks") ?: continue
                    val tracks = buildList {
                        for (j in 0 until tracksArray.length()) {
                            val t = tracksArray.optJSONObject(j) ?: continue
                            val tid = t.optString("id").takeIf { it.isNotBlank() } ?: continue
                            val vol = t.optDouble("vol", 0.55).toFloat().coerceIn(0f, 1f)
                            add(ComboTrack(trackId = tid, volume = vol))
                        }
                    }
                    if (tracks.isEmpty()) continue
                    add(
                        SoundComboItem(
                            id = id,
                            name = name,
                            tracks = tracks,
                            iconKey = obj.optString("iconKey", "wave_sine").ifBlank { "wave_sine" },
                            createdAt = obj.optLong("createdAt", 0L),
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveCombos(prefs: HushioPrefs, combos: List<SoundComboItem>) {
        val array = JSONArray()
        combos.take(MAX_COMBOS).forEach { combo ->
            val tracksArray = JSONArray()
            combo.tracks.forEach { track ->
                tracksArray.put(
                    JSONObject().apply {
                        put("id", track.trackId)
                        put("vol", track.volume.toDouble())
                    },
                )
            }
            array.put(
                JSONObject().apply {
                    put("id", combo.id)
                    put("name", sanitizeComboName(combo.name))
                    put("iconKey", combo.iconKey)
                    put("createdAt", combo.createdAt)
                    put("tracks", tracksArray)
                },
            )
        }
        prefs.savedCombosJson = array.toString()
    }

    fun sanitizeComboName(raw: String): String =
        raw.replace('\n', ' ').replace('\r', ' ').trim().take(MAX_COMBO_NAME_LENGTH)
}
