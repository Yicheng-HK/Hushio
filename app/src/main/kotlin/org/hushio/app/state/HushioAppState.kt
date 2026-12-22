package org.hushio.app.state

import androidx.compose.runtime.Immutable

enum class SoundCategory(val label: String) {
    All("全部"),
    Nature("自然"),
    Night("夜晚"),
    Focus("专注"),
}

@Immutable
data class SoundItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: SoundCategory,
    val iconKey: String,
    val playing: Boolean = false,
    val volume: Float = 0.55f,
)

@Immutable
data class ComboTrack(
    val trackId: String,
    val volume: Float,
)

@Immutable
data class SoundComboItem(
    val id: String,
    val name: String,
    val tracks: List<ComboTrack>,
    val iconKey: String,
    val createdAt: Long,
)

@Immutable
data class HushioUiState(
    val navIndex: Int = 0,
    val selectedCategory: SoundCategory = SoundCategory.All,
    val sounds: List<SoundItem> = emptyList(),
    val externalActiveSounds: List<SoundItem> = emptyList(),
    val favoriteIds: List<String> = emptyList(),
    val savedCombos: List<SoundComboItem> = emptyList(),
    val weatherEnabled: Boolean = false,
    val pauseOnHeadsetDisconnect: Boolean = true,
    val allowMixWithOtherApps: Boolean = true,
    val fadeInOnStart: Boolean = true,
    val meanderEnabled: Boolean = false,
    val languageCode: String = "system",
    val timerRemainingMs: Long = 0L,
    val timerFadeOut: Boolean = true,
    val colorMode: Int = 0,
    val accentIndex: Int = 1,
    val enableProgressiveBlur: Boolean = true,
    val enableSquircle: Boolean = true,
    val enableAtmosphereBackdrop: Boolean = false,
    val showMixerSheet: Boolean = false,
    val showTimerDialog: Boolean = false,
    val showAboutDialog: Boolean = false,
    val showTopMenu: Boolean = false,
    val searchExpanded: Boolean = false,
) {
    val activeSounds: List<SoundItem> get() = sounds.filter { it.playing } + externalActiveSounds
    val timerActive: Boolean get() = timerRemainingMs > 0L
    val timerMinutesRounded: Int?
        get() = if (timerRemainingMs > 0L) ((timerRemainingMs + 59_999L) / 60_000L).toInt().coerceAtLeast(1) else null
    val filteredSounds: List<SoundItem>
        get() = if (selectedCategory == SoundCategory.All) {
            sounds
        } else {
            sounds.filter { it.category == selectedCategory }
        }
}

val TimerPresets = listOf(15, 30, 45, 60, 90)

enum class ExploreDestination {
    Breathing,
    FocusTimer,
    FlipClock,
    NoiseSynth,
    Binaural,
}
