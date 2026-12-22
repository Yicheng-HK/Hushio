package org.hushio.app.prefs

import android.content.Context
import android.content.SharedPreferences

class HushioPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    var colorMode: Int
        get() = prefs.getInt(KEY_COLOR_MODE, 0)
        set(value) = prefs.edit().putInt(KEY_COLOR_MODE, value).apply()

    var accentIndex: Int
        get() = prefs.getInt(KEY_ACCENT_INDEX, 1)
        set(value) = prefs.edit().putInt(KEY_ACCENT_INDEX, value).apply()

    var enableProgressiveBlur: Boolean
        get() = prefs.getBoolean(KEY_PROGRESSIVE_BLUR, true)
        set(value) = prefs.edit().putBoolean(KEY_PROGRESSIVE_BLUR, value).apply()

    var enableSquircle: Boolean
        get() = prefs.getBoolean(KEY_SQUIRCLE, true)
        set(value) = prefs.edit().putBoolean(KEY_SQUIRCLE, value).apply()

    var enableAtmosphereBackdrop: Boolean
        get() = prefs.getBoolean(KEY_ATMOSPHERE, false)
        set(value) = prefs.edit().putBoolean(KEY_ATMOSPHERE, value).apply()

    var timerFadeOut: Boolean
        get() = prefs.getBoolean(KEY_TIMER_FADE_OUT, true)
        set(value) = prefs.edit().putBoolean(KEY_TIMER_FADE_OUT, value).apply()

    var focusMinutes: Int
        get() = prefs.getInt(KEY_FOCUS_MINUTES, 25).coerceIn(5, 90)
        set(value) = prefs.edit().putInt(KEY_FOCUS_MINUTES, value.coerceIn(5, 90)).apply()

    var shortBreakMinutes: Int
        get() = prefs.getInt(KEY_SHORT_BREAK_MINUTES, 5).coerceIn(1, 30)
        set(value) = prefs.edit().putInt(KEY_SHORT_BREAK_MINUTES, value.coerceIn(1, 30)).apply()

    var longBreakMinutes: Int
        get() = prefs.getInt(KEY_LONG_BREAK_MINUTES, 15).coerceIn(5, 45)
        set(value) = prefs.edit().putInt(KEY_LONG_BREAK_MINUTES, value.coerceIn(5, 45)).apply()

    var chimeIndex: Int
        get() = prefs.getInt(KEY_CHIME_INDEX, 0).coerceIn(0, 4)
        set(value) = prefs.edit().putInt(KEY_CHIME_INDEX, value.coerceIn(0, 4)).apply()

    var flipClockShowSeconds: Boolean
        get() = prefs.getBoolean(KEY_FLIP_SECONDS, false)
        set(value) = prefs.edit().putBoolean(KEY_FLIP_SECONDS, value).apply()

    var importedAudiosJson: String
        get() = prefs.getString(KEY_IMPORTED_AUDIOS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_IMPORTED_AUDIOS, value).apply()

    var collapsedFolders: Set<String>
        get() = prefs.getStringSet(KEY_COLLAPSED_FOLDERS, emptySet())?.toSet() ?: emptySet()
        set(value) = prefs.edit().putStringSet(KEY_COLLAPSED_FOLDERS, value.toSet()).apply()

    var expandedRemoteFolders: Set<String>
        get() = prefs.getStringSet(KEY_EXPANDED_REMOTE_FOLDERS, null)?.toSet() ?: setOf("nature", "favorites")
        set(value) = prefs.edit().putStringSet(KEY_EXPANDED_REMOTE_FOLDERS, value.toSet()).apply()

    var favoriteIdsJson: String
        get() = prefs.getString(KEY_FAVORITE_IDS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_FAVORITE_IDS, value).apply()

    var savedCombosJson: String
        get() = prefs.getString(KEY_SAVED_COMBOS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SAVED_COMBOS, value).apply()

    var weatherEnabled: Boolean
        get() = prefs.getBoolean(KEY_WEATHER_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_WEATHER_ENABLED, value).apply()

    var weatherCacheJson: String
        get() = prefs.getString(KEY_WEATHER_CACHE, "") ?: ""
        set(value) = prefs.edit().putString(KEY_WEATHER_CACHE, value).apply()

    var pauseOnHeadsetDisconnect: Boolean
        get() = prefs.getBoolean(KEY_PAUSE_HEADSET_DISCONNECT, true)
        set(value) = prefs.edit().putBoolean(KEY_PAUSE_HEADSET_DISCONNECT, value).apply()

    var allowMixWithOtherApps: Boolean
        get() = prefs.getBoolean(KEY_ALLOW_MIX_OTHER_APPS, true)
        set(value) = prefs.edit().putBoolean(KEY_ALLOW_MIX_OTHER_APPS, value).apply()

    var fadeInOnStart: Boolean
        get() = prefs.getBoolean(KEY_FADE_IN_ON_START, true)
        set(value) = prefs.edit().putBoolean(KEY_FADE_IN_ON_START, value).apply()

    var meanderEnabled: Boolean
        get() = prefs.getBoolean(KEY_MEANDER_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_MEANDER_ENABLED, value).apply()

    var noiseModeIndex: Int
        get() = prefs.getInt(KEY_NOISE_MODE_INDEX, 1).coerceIn(0, 4) // default Pink noise
        set(value) = prefs.edit().putInt(KEY_NOISE_MODE_INDEX, value.coerceIn(0, 4)).apply()

    var noiseVolume: Float
        get() = prefs.getFloat(KEY_NOISE_VOLUME, 0.45f).coerceIn(0f, 1f)
        set(value) = prefs.edit().putFloat(KEY_NOISE_VOLUME, value.coerceIn(0f, 1f)).apply()

    var noiseEqCsv: String
        get() = prefs.getString(KEY_NOISE_EQ_CSV, "") ?: ""
        set(value) = prefs.edit().putString(KEY_NOISE_EQ_CSV, value).apply()

    var binauralPresetIndex: Int
        get() = prefs.getInt(KEY_BINAURAL_PRESET_INDEX, 0).coerceIn(0, 3)
        set(value) = prefs.edit().putInt(KEY_BINAURAL_PRESET_INDEX, value.coerceIn(0, 3)).apply()

    var binauralCarrierHz: Float
        get() = prefs.getFloat(KEY_BINAURAL_CARRIER_HZ, 200f).coerceIn(120f, 360f)
        set(value) = prefs.edit().putFloat(KEY_BINAURAL_CARRIER_HZ, value.coerceIn(120f, 360f)).apply()

    var binauralVolume: Float
        get() = prefs.getFloat(KEY_BINAURAL_VOLUME, 0.30f).coerceIn(0f, 1f)
        set(value) = prefs.edit().putFloat(KEY_BINAURAL_VOLUME, value.coerceIn(0f, 1f)).apply()

    var languageCode: String
        get() = prefs.getString(KEY_LANGUAGE_CODE, "system") ?: "system"
        set(value) = prefs.edit().putString(KEY_LANGUAGE_CODE, value).apply()

    var lastPlayedMixJson: String
        get() = prefs.getString(KEY_LAST_PLAYED_MIX, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_PLAYED_MIX, value).apply()

    var soundPlayCountsJson: String
        get() = prefs.getString(KEY_SOUND_PLAY_COUNTS, "") ?: ""
        set(value) = prefs.edit().putString(KEY_SOUND_PLAY_COUNTS, value).apply()

    fun getVolume(id: String, defaultValue: Float): Float =
        prefs.getFloat(KEY_VOL_PREFIX + id, defaultValue).coerceIn(0f, 1f)

    fun setVolume(id: String, volume: Float) {
        prefs.edit().putFloat(KEY_VOL_PREFIX + id, volume.coerceIn(0f, 1f)).apply()
    }

    private companion object {
        const val NAME = "hushio_next_prefs"
        const val KEY_COLOR_MODE = "color_mode"
        const val KEY_ACCENT_INDEX = "accent_index"
        const val KEY_PROGRESSIVE_BLUR = "progressive_blur"
        const val KEY_SQUIRCLE = "squircle"
        const val KEY_ATMOSPHERE = "atmosphere_backdrop"
        const val KEY_TIMER_FADE_OUT = "timer_fade_out"
        const val KEY_FOCUS_MINUTES = "focus_minutes"
        const val KEY_SHORT_BREAK_MINUTES = "short_break_minutes"
        const val KEY_LONG_BREAK_MINUTES = "long_break_minutes"
        const val KEY_CHIME_INDEX = "chime_index"
        const val KEY_FLIP_SECONDS = "flip_clock_show_seconds"
        const val KEY_IMPORTED_AUDIOS = "imported_audios_json"
        const val KEY_COLLAPSED_FOLDERS = "collapsed_sound_folders"
        const val KEY_EXPANDED_REMOTE_FOLDERS = "expanded_remote_folders"
        const val KEY_FAVORITE_IDS = "favorite_sound_ids_json"
        const val KEY_SAVED_COMBOS = "saved_combos_json"
        const val KEY_WEATHER_ENABLED = "weather_enabled"
        const val KEY_WEATHER_CACHE = "weather_cache_json"
        const val KEY_PAUSE_HEADSET_DISCONNECT = "pause_on_headset_disconnect"
        const val KEY_ALLOW_MIX_OTHER_APPS = "allow_mix_other_apps"
        const val KEY_FADE_IN_ON_START = "fade_in_on_start"
        const val KEY_MEANDER_ENABLED = "meander_enabled"
        const val KEY_NOISE_MODE_INDEX = "noise_mode_index"
        const val KEY_NOISE_VOLUME = "noise_volume"
        const val KEY_NOISE_EQ_CSV = "noise_eq_csv"
        const val KEY_BINAURAL_PRESET_INDEX = "binaural_preset_index"
        const val KEY_BINAURAL_CARRIER_HZ = "binaural_carrier_hz"
        const val KEY_BINAURAL_VOLUME = "binaural_volume"
        const val KEY_LANGUAGE_CODE = "language_code"
        const val KEY_LAST_PLAYED_MIX = "last_played_mix_json"
        const val KEY_SOUND_PLAY_COUNTS = "sound_play_counts_json"
        const val KEY_VOL_PREFIX = "vol_"
    }
}
