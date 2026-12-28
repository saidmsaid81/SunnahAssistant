package com.thesunnahrevival.sunnahassistant.audio

import androidx.annotation.OptIn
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
    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val koin = KoinPlatform.getKoin()
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setNotificationId(QURAN_AUDIO_NOTIFICATION_ID)
                .setChannelId(QURAN_AUDIO_NOTIFICATION_CHANNEL_ID)
                .setChannelName(R.string.quran_audio)
                .build()
                .apply { setSmallIcon(R.drawable.ic_headphones) }
        )
        val newSession = MediaSession.Builder(this, koin.get<Media3TrackPlayer>().sessionPlayer).build()
        session = newSession
        scope.launch { openPlayingPageOnTap(newSession, koin.get(), koin.get()) }
    }

    private suspend fun openPlayingPageOnTap(
        session: MediaSession,
        controller: QuranAudioController,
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

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onDestroy() {
        scope.cancel()
        // The player itself is used again the next time.
        session?.release()
        session = null
        super.onDestroy()
    }
}
