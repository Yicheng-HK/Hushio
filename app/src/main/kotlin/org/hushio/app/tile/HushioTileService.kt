package org.hushio.app.tile

import android.content.ComponentName
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.hushio.app.R
import org.hushio.app.audio.HushioAudioEngine
import org.hushio.app.audio.HushioQuickMixHelper
import org.hushio.app.i18n.HushioLanguage
import org.hushio.app.i18n.HushioStrings
import org.hushio.app.prefs.HushioPrefs

class HushioTileService : TileService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var lastPushedState: TilePushState? = null

    override fun onStartListening() {
        super.onStartListening()
        activeInstance = this
        lastPushedState = null
        val playingIds = HushioAudioEngine.getInstance(this).playingIds.value
        renderTile(playingIds)
    }

    override fun onStopListening() {
        if (activeInstance === this) {
            activeInstance = null
        }
        super.onStopListening()
    }

    override fun onClick() {
        super.onClick()
        val engine = HushioAudioEngine.getInstance(this)
        val prefs = HushioPrefs(this)
        val lang = HushioLanguage.resolve(prefs.languageCode)
        val strings = HushioStrings.forLanguage(lang)
        val tile = qsTile

        if (engine.playingIds.value.isNotEmpty()) {
            // Mutate and push tile state synchronously before stopping service.
            applyTileState(tile, active = false, subtitle = "", strings = strings)
            engine.pauseAll()
        } else {
            // Mutate and push tile state synchronously before starting playback/service.
            val predictedSubtitle = HushioQuickMixHelper.predictNextSubtitle(this, lang, strings)
            applyTileState(tile, active = true, subtitle = predictedSubtitle, strings = strings)
            val startedSync = HushioQuickMixHelper.tryPlayLastOrFallbackSync(this, engine)
            if (!startedSync) {
                scope.launch {
                    HushioQuickMixHelper.playLastOrFallback(this@HushioTileService, engine)
                    renderTile(engine.playingIds.value)
                }
            }
        }
    }

    override fun onDestroy() {
        if (activeInstance === this) {
            activeInstance = null
        }
        scope.cancel()
        super.onDestroy()
    }

    private fun renderTile(playingIds: Set<String>) {
        val tile = qsTile ?: return
        val prefs = HushioPrefs(this)
        val lang = HushioLanguage.resolve(prefs.languageCode)
        val strings = HushioStrings.forLanguage(lang)
        val active = playingIds.isNotEmpty()
        val subtitle = if (active) {
            HushioQuickMixHelper.activeSubtitle(this, playingIds, lang, strings)
        } else {
            ""
        }
        applyTileState(tile, active = active, subtitle = subtitle, strings = strings)
    }

    private fun applyTileState(
        tile: Tile?,
        active: Boolean,
        subtitle: String,
        strings: HushioStrings,
    ) {
        tile ?: return
        val next = TilePushState(active = active, label = strings.tileLabel, subtitle = subtitle)
        if (next == lastPushedState) return
        lastPushedState = next
        tile.icon = Icon.createWithResource(this, R.drawable.ic_hushio_mark)
        tile.label = next.label
        tile.subtitle = next.subtitle
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        try {
            tile.updateTile()
        } catch (_: Exception) {
        }
    }

    private data class TilePushState(
        val active: Boolean,
        val label: String,
        val subtitle: String,
    )

    companion object {
        private val mainHandler = Handler(Looper.getMainLooper())

        @Volatile
        private var activeInstance: HushioTileService? = null

        fun requestUpdate(context: Context, playingIds: Set<String>? = null) {
            val current = activeInstance
            if (current != null) {
                val ids = playingIds ?: HushioAudioEngine.getInstance(context).playingIds.value
                if (Looper.myLooper() == Looper.getMainLooper()) {
                    current.renderTile(ids)
                } else {
                    mainHandler.post { activeInstance?.renderTile(ids) }
                }
                return
            }
            try {
                requestListeningState(
                    context.applicationContext,
                    ComponentName(context.applicationContext, HushioTileService::class.java),
                )
            } catch (_: Exception) {
            }
        }
    }
}
