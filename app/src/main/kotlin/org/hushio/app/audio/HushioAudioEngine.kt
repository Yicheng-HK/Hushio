package org.hushio.app.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager as SystemAudioManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.hushio.app.prefs.HushioPrefs
import org.hushio.app.state.SoundCategory
import org.hushio.app.state.SoundItem
import org.hushio.app.tile.HushioTileService
import kotlin.math.PI
import kotlin.math.cos
import kotlin.random.Random

class HushioAudioEngine private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = HushioPrefs(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val players = LinkedHashMap<String, ExoPlayer>()
    private val externalTracks = HashMap<String, ExternalTrack>()
    private val activeOrder = ArrayDeque<String>()
    private val fadeInScales = HashMap<String, Float>()
    private val fadeInJobs = HashMap<String, Job>()
    private val meanderStates = HashMap<String, MeanderState>()
    private var meanderJob: Job? = null
    private val synthEngine = SynthAudioEngine.getInstance(appContext)
    private var pausedByTransientFocus = false
    private var focusScale = 1f
    private var timerFadeScale = 1f
    private var timerJob: Job? = null
    private var timerEndTimeMs = 0L

    private val _playingIds = MutableStateFlow<Set<String>>(emptySet())
    val playingIds: StateFlow<Set<String>> = _playingIds.asStateFlow()

    private val _volumes = MutableStateFlow<Map<String, Float>>(
        SoundCatalog.All.associate { it.id to prefs.getVolume(it.id, it.defaultVolume) },
    )
    val volumes: StateFlow<Map<String, Float>> = _volumes.asStateFlow()

    private val _activeExternalSounds = MutableStateFlow<List<SoundItem>>(emptyList())
    val activeExternalSounds: StateFlow<List<SoundItem>> = _activeExternalSounds.asStateFlow()

    private val _timerRemainingMs = MutableStateFlow(0L)
    val timerRemainingMs: StateFlow<Long> = _timerRemainingMs.asStateFlow()

    private val _timerFadeOut = MutableStateFlow(prefs.timerFadeOut)
    val timerFadeOut: StateFlow<Boolean> = _timerFadeOut.asStateFlow()

    private val _allowMixWithOtherApps = MutableStateFlow(prefs.allowMixWithOtherApps)
    val allowMixWithOtherApps: StateFlow<Boolean> = _allowMixWithOtherApps.asStateFlow()

    private val _fadeInOnStart = MutableStateFlow(prefs.fadeInOnStart)
    val fadeInOnStart: StateFlow<Boolean> = _fadeInOnStart.asStateFlow()

    private val _meanderEnabled = MutableStateFlow(prefs.meanderEnabled)
    val meanderEnabled: StateFlow<Boolean> = _meanderEnabled.asStateFlow()

    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == SystemAudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                if (prefs.pauseOnHeadsetDisconnect && (_playingIds.value.isNotEmpty() || synthEngine.activeCount > 0)) {
                    pauseAll()
                }
            }
        }
    }

    init {
        RemoteAudioRepository.getInstance(appContext).onTracksDeleted = { ids -> releaseTracks(ids) }
        ImportedAudioManager.getInstance(appContext).onTracksDeleted = { ids -> releaseTracks(ids) }
        synthEngine.onAnyStateChanged = {
            scope.launch {
                if (synthEngine.activeCount > 0 && !_allowMixWithOtherApps.value && _playingIds.value.isEmpty()) {
                    focusController.request(appContext)
                } else if (synthEngine.activeCount == 0 && _playingIds.value.isEmpty()) {
                    pausedByTransientFocus = false
                    focusController.abandon(appContext)
                }
                applySynthScale()
                syncService()
            }
        }
        try {
            ContextCompat.registerReceiver(
                appContext,
                noisyReceiver,
                IntentFilter(SystemAudioManager.ACTION_AUDIO_BECOMING_NOISY),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        } catch (_: Exception) {
        }
    }

    private val focusController = AudioFocusController(
        onLoss = { pauseAll() },
        onTransientLoss = {
            if (_playingIds.value.isNotEmpty()) {
                pausedByTransientFocus = true
                players.values.forEach { it.pause() }
            }
        },
        onDuck = {
            focusScale = 0.25f
            applyAllVolumes()
        },
        onGain = {
            focusScale = 1f
            if (pausedByTransientFocus) {
                pausedByTransientFocus = false
                _playingIds.value.forEach { id -> players[id]?.play() }
            }
            applyAllVolumes()
        },
    )

    fun toggle(id: String) {
        if (_playingIds.value.contains(id)) {
            pause(id)
        } else {
            play(id)
        }
    }

    fun toggleExternal(track: ExternalTrack) {
        externalTracks[track.id] = track
        if (!_volumes.value.containsKey(track.id)) {
            val saved = prefs.getVolume(track.id, track.defaultVolume)
            _volumes.value = _volumes.value.toMutableMap().apply { put(track.id, saved) }
        }
        if (_playingIds.value.contains(track.id)) {
            pause(track.id)
        } else {
            playUri(track.id, track.uri)
        }
    }

    /** Atomically switches active playback to the given track IDs and preset volumes. */
    fun switchToCombo(
        targetVolumes: List<Pair<String, Float>>,
        externalMap: Map<String, ExternalTrack>,
    ) {
        scope.launch {
            val limited = targetVolumes.take(MAX_CONCURRENT)
            val targetIdSet = limited.mapTo(mutableSetOf()) { it.first }
            val updatedVols = _volumes.value.toMutableMap()

            // Register external metadata and update preset volumes first.
            limited.forEach { (id, vol) ->
                val clamped = vol.coerceIn(0f, 1f)
                externalMap[id]?.let { externalTracks[id] = it }
                prefs.setVolume(id, clamped)
                updatedVols[id] = clamped
            }
            _volumes.value = updatedVols

            // Pause any currently playing track outside the combo.
            val toPause = _playingIds.value - targetIdSet
            toPause.forEach { id ->
                players[id]?.pause()
                cancelFadeIn(id)
                meanderStates.remove(id)
                activeOrder.remove(id)
            }

            // Ensure audio focus when transitioning from idle and mixing is disallowed.
            val nextPlaying = _playingIds.value.toMutableSet()
            nextPlaying.removeAll(toPause)
            if (!_allowMixWithOtherApps.value && nextPlaying.isEmpty() && synthEngine.activeCount == 0 && limited.isNotEmpty()) {
                focusController.request(appContext)
            }

            val previouslyPlaying = _playingIds.value
            val newlyStarted = mutableListOf<String>()
            timerFadeScale = 1f
            limited.forEach { (id, _) ->
                val uri = SoundCatalog.find(id)?.let { spec ->
                    Uri.parse("android.resource://${appContext.packageName}/${spec.rawRes}")
                } ?: externalMap[id]?.uri ?: externalTracks[id]?.uri ?: return@forEach
                val player = getOrCreatePlayer(id, uri)
                val wasPlaying = id in previouslyPlaying
                if (!wasPlaying && _fadeInOnStart.value) {
                    fadeInScales[id] = 0f
                } else {
                    fadeInScales[id] = 1f
                }
                player.volume = effectiveVolume(id)
                player.playWhenReady = true
                activeOrder.remove(id)
                activeOrder.addLast(id)
                nextPlaying.add(id)
                if (!wasPlaying) {
                    newlyStarted.add(id)
                    if (_fadeInOnStart.value) startFadeIn(id)
                }
            }
            if (newlyStarted.isNotEmpty()) {
                HushioQuickMixHelper.incrementPlayCounts(prefs, newlyStarted)
            }

            _playingIds.value = nextPlaying
            if (nextPlaying.isEmpty() && synthEngine.activeCount == 0) {
                pausedByTransientFocus = false
                focusController.abandon(appContext)
            }
            syncMeanderLoop()
            applySynthScale()
            syncActiveExternalSounds()
            syncService()
        }
    }

    /** Plays a single external track at an explicit volume (used when a combo finishes downloading a remote track). */
    fun playExternalAtVolume(track: ExternalTrack, volume: Float) {
        externalTracks[track.id] = track
        val clamped = volume.coerceIn(0f, 1f)
        prefs.setVolume(track.id, clamped)
        _volumes.value = _volumes.value.toMutableMap().apply { put(track.id, clamped) }
        playUri(track.id, track.uri)
    }

    fun updateExternalMeta(id: String, title: String, subtitle: String? = null) {
        val current = externalTracks[id] ?: return
        externalTracks[id] = current.copy(
            title = title,
            subtitle = subtitle ?: current.subtitle,
        )
        syncActiveExternalSounds()
    }

    fun releaseTracks(ids: Set<String>) {
        if (ids.isEmpty()) return
        scope.launch {
            var changed = false
            ids.forEach { id ->
                players.remove(id)?.let { player ->
                    try {
                        player.release()
                    } catch (_: Exception) {
                    }
                }
                externalTracks.remove(id)
                if (activeOrder.remove(id)) changed = true
                if (_playingIds.value.contains(id)) {
                    _playingIds.value = _playingIds.value - id
                    changed = true
                }
            }
            if (_playingIds.value.isEmpty()) {
                pausedByTransientFocus = false
                focusController.abandon(appContext)
            }
            if (changed) {
                syncActiveExternalSounds()
                syncService()
            }
        }
    }

    fun play(id: String) {
        val spec = SoundCatalog.find(id) ?: return
        val uri = Uri.parse("android.resource://${appContext.packageName}/${spec.rawRes}")
        playUri(id, uri)
    }

    private fun playUri(id: String, uri: Uri) {
        scope.launch {
            val wasPlaying = _playingIds.value.contains(id)
            if (!_allowMixWithOtherApps.value && _playingIds.value.isEmpty() && synthEngine.activeCount == 0) {
                focusController.request(appContext)
            }
            // Enforce max concurrent tracks by pausing the oldest one.
            if (!activeOrder.contains(id) && activeOrder.size >= MAX_CONCURRENT) {
                val oldest = activeOrder.removeFirstOrNull()
                if (oldest != null) {
                    players[oldest]?.pause()
                    cancelFadeIn(oldest)
                    meanderStates.remove(oldest)
                    _playingIds.value = _playingIds.value - oldest
                }
            }
            val player = getOrCreatePlayer(id, uri)
            timerFadeScale = 1f
            fadeInScales[id] = if (!wasPlaying && _fadeInOnStart.value) 0f else 1f
            player.volume = effectiveVolume(id)
            player.playWhenReady = true
            activeOrder.remove(id)
            activeOrder.addLast(id)
            _playingIds.value = _playingIds.value + id
            if (!wasPlaying) {
                HushioQuickMixHelper.incrementPlayCounts(prefs, listOf(id))
                if (_fadeInOnStart.value) startFadeIn(id)
            }
            syncMeanderLoop()
            applySynthScale()
            syncActiveExternalSounds()
            syncService()
        }
    }

    private fun getOrCreatePlayer(id: String, uri: Uri): ExoPlayer =
        players.getOrPut(id) {
            ExoPlayer.Builder(appContext).build().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(C.USAGE_MEDIA)
                        .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                        .build(),
                    false,
                )
                repeatMode = Player.REPEAT_MODE_ONE
                setMediaItem(MediaItem.fromUri(uri))
                prepare()
            }
        }

    fun pause(id: String) {
        scope.launch {
            players[id]?.pause()
            cancelFadeIn(id)
            meanderStates.remove(id)
            activeOrder.remove(id)
            _playingIds.value = _playingIds.value - id
            if (_playingIds.value.isEmpty() && synthEngine.activeCount == 0) {
                pausedByTransientFocus = false
                focusController.abandon(appContext)
            }
            syncMeanderLoop()
            syncActiveExternalSounds()
            syncService()
        }
    }

    fun pauseAll() {
        scope.launch {
            players.values.forEach { it.pause() }
            fadeInJobs.values.forEach { it.cancel() }
            fadeInJobs.clear()
            fadeInScales.clear()
            meanderStates.clear()
            activeOrder.clear()
            _playingIds.value = emptySet()
            synthEngine.stopAll()
            pausedByTransientFocus = false
            timerFadeScale = 1f
            focusScale = 1f
            focusController.abandon(appContext)
            syncMeanderLoop()
            applySynthScale()
            syncActiveExternalSounds()
            syncService()
        }
    }

    fun setVolume(id: String, volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        prefs.setVolume(id, clamped)
        _volumes.value = _volumes.value.toMutableMap().apply { put(id, clamped) }
        if (_playingIds.value.contains(id)) {
            HushioQuickMixHelper.saveLastMix(prefs, _playingIds.value, _volumes.value)
        }
        syncActiveExternalSounds()
        scope.launch {
            players[id]?.volume = effectiveVolume(id)
        }
    }

    fun setTimerFadeOut(enabled: Boolean) {
        prefs.timerFadeOut = enabled
        _timerFadeOut.value = enabled
        if (!enabled && timerFadeScale != 1f) {
            timerFadeScale = 1f
            scope.launch { applyAllVolumes() }
        }
    }

    fun startTimer(minutes: Int?) {
        timerJob?.cancel()
        timerJob = null
        timerFadeScale = 1f
        if (minutes == null || minutes <= 0) {
            timerEndTimeMs = 0L
            _timerRemainingMs.value = 0L
            scope.launch { applyAllVolumes() }
            syncService()
            return
        }
        val durationMs = minutes * 60_000L
        timerEndTimeMs = System.currentTimeMillis() + durationMs
        _timerRemainingMs.value = durationMs
        syncService()
        timerJob = scope.launch {
            while (true) {
                val left = timerEndTimeMs - System.currentTimeMillis()
                if (left <= 0L) {
                    _timerRemainingMs.value = 0L
                    timerEndTimeMs = 0L
                    timerFadeScale = 1f
                    pauseAll()
                    break
                }
                _timerRemainingMs.value = left
                if (_timerFadeOut.value && left <= FADE_OUT_WINDOW_MS) {
                    timerFadeScale = (left.toFloat() / FADE_OUT_WINDOW_MS.toFloat()).coerceIn(0f, 1f)
                    applyAllVolumes()
                }
                syncService()
                delay(if (left <= FADE_OUT_WINDOW_MS) 250L else 1_000L)
            }
        }
    }

    fun setAllowMixWithOtherApps(enabled: Boolean) {
        prefs.allowMixWithOtherApps = enabled
        _allowMixWithOtherApps.value = enabled
        scope.launch {
            if (enabled) {
                focusScale = 1f
                if (pausedByTransientFocus) {
                    pausedByTransientFocus = false
                    _playingIds.value.forEach { id -> players[id]?.play() }
                }
                focusController.abandon(appContext)
                applyAllVolumes()
            } else if (_playingIds.value.isNotEmpty() || synthEngine.activeCount > 0) {
                focusController.request(appContext)
            }
        }
    }

    fun setFadeInOnStart(enabled: Boolean) {
        prefs.fadeInOnStart = enabled
        _fadeInOnStart.value = enabled
        if (!enabled) {
            scope.launch {
                fadeInJobs.values.forEach { it.cancel() }
                fadeInJobs.clear()
                fadeInScales.clear()
                applyAllVolumes()
            }
        }
    }

    fun setMeanderEnabled(enabled: Boolean) {
        prefs.meanderEnabled = enabled
        _meanderEnabled.value = enabled
        scope.launch {
            syncMeanderLoop()
            if (!enabled) {
                meanderStates.clear()
                applyAllVolumes()
            }
        }
    }

    private fun startFadeIn(id: String) {
        fadeInJobs.remove(id)?.cancel()
        fadeInScales[id] = 0f
        fadeInJobs[id] = scope.launch {
            val startMs = System.currentTimeMillis()
            while (true) {
                if (!_playingIds.value.contains(id) || !_fadeInOnStart.value) {
                    fadeInScales.remove(id)
                    break
                }
                val t = ((System.currentTimeMillis() - startMs).toFloat() / FADE_IN_DURATION_MS).coerceIn(0f, 1f)
                // Smoothstep curve sounds calmer than linear gain ramp.
                fadeInScales[id] = t * t * (3f - 2f * t)
                players[id]?.volume = effectiveVolume(id)
                if (t >= 1f) {
                    fadeInScales.remove(id)
                    break
                }
                delay(40L)
            }
            fadeInJobs.remove(id)
        }
    }

    private fun cancelFadeIn(id: String) {
        fadeInJobs.remove(id)?.cancel()
        fadeInScales.remove(id)
    }

    private fun syncMeanderLoop() {
        val shouldRun = _meanderEnabled.value && _playingIds.value.isNotEmpty()
        if (!shouldRun) {
            meanderJob?.cancel()
            meanderJob = null
            return
        }
        if (meanderJob?.isActive == true) return
        meanderJob = scope.launch {
            while (_meanderEnabled.value && _playingIds.value.isNotEmpty()) {
                val now = System.currentTimeMillis()
                _playingIds.value.forEach { id ->
                    val state = meanderStates.getOrPut(id) {
                        MeanderState(
                            from = 1f,
                            to = randomMeanderTarget(),
                            startMs = now,
                            durationMs = randomMeanderDuration(),
                        )
                    }
                    val elapsed = now - state.startMs
                    if (elapsed >= state.durationMs) {
                        val nextFrom = state.to
                        meanderStates[id] = MeanderState(
                            from = nextFrom,
                            to = randomMeanderTarget(),
                            startMs = now,
                            durationMs = randomMeanderDuration(),
                        )
                        state.current = nextFrom
                    } else {
                        val u = (elapsed.toFloat() / state.durationMs.toFloat()).coerceIn(0f, 1f)
                        val eased = (1f - cos(u * PI.toFloat())) * 0.5f
                        state.current = state.from + (state.to - state.from) * eased
                    }
                    players[id]?.volume = effectiveVolume(id)
                }
                delay(200L)
            }
            meanderJob = null
        }
    }

    private fun randomMeanderTarget(): Float = 0.62f + Random.nextFloat() * 0.38f

    private fun randomMeanderDuration(): Long = 5_000L + Random.nextLong(7_000L)

    private fun effectiveVolume(id: String): Float {
        val defaultVol = SoundCatalog.find(id)?.defaultVolume
            ?: externalTracks[id]?.defaultVolume
            ?: 0.5f
        val base = _volumes.value[id] ?: defaultVol
        val fadeIn = fadeInScales[id] ?: 1f
        val meander = if (_meanderEnabled.value) meanderStates[id]?.current ?: 1f else 1f
        return (base * focusScale * timerFadeScale * fadeIn * meander).coerceIn(0f, 1f)
    }

    private fun applySynthScale() {
        synthEngine.setGlobalScale(focusScale * timerFadeScale)
    }

    private fun syncActiveExternalSounds() {
        val playing = _playingIds.value
        val vols = _volumes.value
        _activeExternalSounds.value = activeOrder.mapNotNull { id ->
            if (!playing.contains(id)) return@mapNotNull null
            val track = externalTracks[id] ?: return@mapNotNull null
            SoundItem(
                id = track.id,
                title = track.title,
                subtitle = track.subtitle,
                category = SoundCategory.All,
                iconKey = track.iconKey,
                playing = true,
                volume = vols[id] ?: track.defaultVolume,
            )
        }
    }

    private fun applyAllVolumes() {
        players.forEach { (id, player) ->
            player.volume = effectiveVolume(id)
        }
        applySynthScale()
    }

    private fun syncService() {
        val activeIds = _playingIds.value
        val activeCount = activeIds.size + synthEngine.activeCount
        if (activeIds.isNotEmpty()) {
            HushioQuickMixHelper.saveLastMix(prefs, activeIds, _volumes.value)
        }
        HushioTileService.requestUpdate(appContext, activeIds)
        val intent = Intent(appContext, HushioPlaybackService::class.java)
        if (activeCount > 0) {
            intent.action = HushioPlaybackService.ACTION_UPDATE
            intent.putExtra(HushioPlaybackService.EXTRA_COUNT, activeCount)
            intent.putExtra(HushioPlaybackService.EXTRA_REMAINING_MS, _timerRemainingMs.value)
            try {
                appContext.startForegroundService(intent)
            } catch (_: Exception) {
            }
        } else {
            try {
                appContext.stopService(intent)
            } catch (_: Exception) {
            }
        }
    }

    private class MeanderState(
        val from: Float,
        val to: Float,
        val startMs: Long,
        val durationMs: Long,
        var current: Float = from,
    )

    companion object {
        const val MAX_CONCURRENT = 10
        private const val FADE_OUT_WINDOW_MS = 30_000L
        private const val FADE_IN_DURATION_MS = 1_500f

        @Volatile
        private var instance: HushioAudioEngine? = null

        fun getInstance(context: Context): HushioAudioEngine =
            instance ?: synchronized(this) {
                instance ?: HushioAudioEngine(context).also { instance = it }
            }
    }
}
