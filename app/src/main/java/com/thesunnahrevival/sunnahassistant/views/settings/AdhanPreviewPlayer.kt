package com.thesunnahrevival.sunnahassistant.views.settings

import android.content.Context
import android.media.MediaPlayer
import androidx.annotation.RawRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** Plays one adhan at a time. */
class AdhanPreviewPlayer(private val context: Context) {
    private var player: MediaPlayer? = null

    fun play(@RawRes adhan: Int) {
        stop()
        player = MediaPlayer.create(context, adhan)?.apply {
            setOnCompletionListener { this@AdhanPreviewPlayer.stop() }
            setOnErrorListener { _, _, _ ->
                this@AdhanPreviewPlayer.stop()
                true
            }
            start()
        }
    }

    fun stop() {
        player?.release()
        player = null
    }
}

/** The adhan stops when the app is left or the screen is closed. */
@Composable
fun rememberAdhanPreviewPlayer(): AdhanPreviewPlayer {
    val context = LocalContext.current
    val player = remember(context) { AdhanPreviewPlayer(context) }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { player.stop() }
    DisposableEffect(player) { onDispose(player::stop) }
    return player
}
