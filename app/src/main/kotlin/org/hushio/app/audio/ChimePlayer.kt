package org.hushio.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import org.hushio.app.R

data class ChimeOption(
    val id: String,
    val label: String,
    val rawRes: Int?,
)

object ChimeCatalog {
    val All: List<ChimeOption> = listOf(
        ChimeOption("chime", "清铃", R.raw.ringtone_chime),
        ChimeOption("ding", "轻叩", R.raw.ringtone_ding),
        ChimeOption("marimba", "木琴", R.raw.ringtone_marimba),
        ChimeOption("windchime", "风铃", R.raw.ringtone_windchime),
        ChimeOption("none", "静音", null),
    )

    fun byIndex(index: Int): ChimeOption = All.getOrElse(index) { All.first() }
}

object ChimePlayer {
    private var activePlayer: MediaPlayer? = null

    fun play(context: Context, index: Int) {
        val rawRes = ChimeCatalog.byIndex(index).rawRes ?: return
        stop()
        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(context.applicationContext, Uri.parse("android.resource://${context.packageName}/$rawRes"))
                isLooping = false
                setOnCompletionListener {
                    if (activePlayer === it) activePlayer = null
                    it.release()
                }
                prepare()
                start()
            }
            activePlayer = player
        } catch (_: Exception) {
            stop()
        }
    }

    fun stop() {
        try {
            activePlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            activePlayer = null
        }
    }
}
