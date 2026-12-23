package app.iduanju.music

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import app.iduanju.IdjApp

/**
 * Dedicated background Media3 service for serverless music playback.
 * Promotes itself to foreground immediately with a placeholder notification:
 * started via startForegroundService, Android kills the whole app if
 * startForeground is not called within ~5s (Media3 only promotes later,
 * once playback/notification state settles).
 */
@OptIn(UnstableApi::class)
class MusicPlaybackService : MediaSessionService() {

    override fun onCreate() {
        super.onCreate()
        if (app.iduanju.BuildConfig.MUSIC_CRASH_FIX) promoteToForeground()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (app.iduanju.BuildConfig.MUSIC_CRASH_FIX && !promoteToForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }
        val controller = runCatching { IdjApp.instance.musicPlayer }.getOrNull()
        val session = controller?.mediaSession ?: run {
            stopSelf()
            return START_NOT_STICKY
        }
        if (session !in sessions) addSession(session)
        return super.onStartCommand(intent, flags, startId)
    }

    private fun promoteToForeground(): Boolean = runCatching {
        val nm = getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26 && nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "音乐播放", NotificationManager.IMPORTANCE_LOW),
            )
        }
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("音乐播放")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        true
    }.getOrDefault(false)

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        runCatching { IdjApp.instance.musicPlayer.mediaSession }.getOrNull()

    // Keep service foreground across brief track-resolve gaps so Android never kills screen-off next-track changes.
    override fun onUpdateNotification(session: MediaSession, startInForegroundRequired: Boolean) {
        val changing = runCatching { IdjApp.instance.musicPlayer.changing }.getOrDefault(false)
        super.onUpdateNotification(session, startInForegroundRequired || changing)
    }

    private companion object {
        const val CHANNEL_ID = "idj-music-playback"
        const val NOTIFICATION_ID = 1001
    }
}
