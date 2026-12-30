package com.thesunnahrevival.sunnahassistant.audio

import android.content.Intent
import android.content.pm.ServiceInfo
import androidx.annotation.OptIn
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.os.bundleOf
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.utilities.NotificationTarget
import com.thesunnahrevival.sunnahassistant.utilities.QURAN_AUDIO_NOTIFICATION_CHANNEL_ID
import com.thesunnahrevival.sunnahassistant.utilities.QURAN_AUDIO_NOTIFICATION_ID
import com.thesunnahrevival.sunnahassistant.utilities.QURAN_PAGE_FROM_NOTIFICATION
import com.thesunnahrevival.sunnahassistant.utilities.createNotificationPendingIntent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

/** Shows the player on the lock screen and in the notification, and lets it play in the background. */
@OptIn(UnstableApi::class)
class QuranAudioService : MediaSessionService() {

    private val scope: CoroutineScope = MainScope()
    private val controller: QuranAudioController by lazy { KoinPlatform.getKoin().get() }
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val koin = KoinPlatform.getKoin()
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(applicationContext)
                .setNotificationId(QURAN_AUDIO_NOTIFICATION_ID)
                .setChannelId(QURAN_AUDIO_NOTIFICATION_CHANNEL_ID)
                .setChannelName(R.string.quran_audio)
                .build()
                .apply { setSmallIcon(R.drawable.ic_headphones) }
        )
        val newSession = MediaSession.Builder(this, koin.get<Media3TrackPlayer>().sessionPlayer).build()
        session = newSession
        scope.launch { openPlayingPageOnTap(newSession, koin.get()) }
    }

    private suspend fun openPlayingPageOnTap(
        session: MediaSession,
        repository: QuranAudioRepository
    ) {
        controller.playback
            .mapNotNull { it?.track?.ayahId }
            .distinctUntilChanged()
            .mapNotNull(repository::getPage)
            .distinctUntilChanged()
            .collect { page ->
                session.setSessionActivity(
                    createNotificationPendingIntent(
                        this,
                        NotificationTarget.QURAN_READER,
                        QURAN_AUDIO_NOTIFICATION_ID,
                        bundleOf(QURAN_PAGE_FROM_NOTIFICATION to page)
                    )
                )
            }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (controller.playback.value != null) return super.onStartCommand(intent, flags, startId)
        // Android closed the app while it was paused, so there is nothing left to play.
        if (intent != null) showBriefly()
        NotificationManagerCompat.from(this).cancel(QURAN_AUDIO_NOTIFICATION_ID)
        stopSelf()
        return START_NOT_STICKY
    }

    /** Android stops the app if a button in the notification starts the service and it does not do this. */
    private fun showBriefly() {
        NotificationManagerCompat.from(this).createNotificationChannel(
            NotificationChannelCompat.Builder(
                QURAN_AUDIO_NOTIFICATION_CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW
            ).setName(applicationContext.getString(R.string.quran_audio)).build()
        )
        val notification = NotificationCompat.Builder(this, QURAN_AUDIO_NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_headphones)
            .build()
        ServiceCompat.startForeground(
            this, QURAN_AUDIO_NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    }

    /** Listening carries on without the app on the screen, but not when it is paused. */
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (controller.playback.value?.isPlaying != true) controller.stop()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        scope.cancel()
        // The player itself is used again the next time.
        session?.release()
        session = null
        super.onDestroy()
    }
}
