package org.hushio.app.audio

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import org.hushio.app.MainActivity
import org.hushio.app.R
import org.hushio.app.i18n.HushioLanguage
import org.hushio.app.i18n.HushioStrings
import org.hushio.app.prefs.HushioPrefs

class HushioPlaybackService : Service() {

    private var lastText = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            HushioAudioEngine.getInstance(this).pauseAll()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val count = intent?.getIntExtra(EXTRA_COUNT, 0) ?: 0
        val remainingMs = intent?.getLongExtra(EXTRA_REMAINING_MS, 0L) ?: 0L
        if (count <= 0) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val strings = HushioStrings.forLanguage(HushioLanguage.resolve(HushioPrefs(this).languageCode))
        val text = if (remainingMs > 0L) {
            strings.playingCountWithTimer(count, formatRemaining(remainingMs))
        } else {
            strings.playCount(count)
        }

        if (text != lastText) {
            lastText = text
            startForeground(
                NOTIFICATION_ID,
                buildNotification(text, strings.notifStopAll),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        }
        return START_NOT_STICKY
    }

    private fun ensureChannel() {
        val nm = getSystemService(NotificationManager::class.java) ?: return
        val strings = HushioStrings.forLanguage(HushioLanguage.resolve(HushioPrefs(this).languageCode))
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                strings.notifChannelName,
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String, stopLabel: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, HushioPlaybackService::class.java).apply {
                action = ACTION_STOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopAction = Notification.Action.Builder(
            null,
            stopLabel,
            stopIntent,
        ).build()

        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_hushio_mark)
            .setContentTitle("Hushio")
            .setContentText(text)
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .addAction(stopAction)
            .build()
    }

    companion object {
        const val ACTION_UPDATE = "org.hushio.app.action.UPDATE"
        const val ACTION_STOP = "org.hushio.app.action.STOP"
        const val EXTRA_COUNT = "count"
        const val EXTRA_REMAINING_MS = "remaining_ms"
        private const val CHANNEL_ID = "hushio_playback"
        private const val NOTIFICATION_ID = 1001

        fun formatRemaining(ms: Long): String {
            val totalSeconds = (ms / 1000L).coerceAtLeast(0L)
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0L) {
                "%d:%02d:%02d".format(hours, minutes, seconds)
            } else {
                "%02d:%02d".format(minutes, seconds)
            }
        }
    }
}
