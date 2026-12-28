package com.thesunnahrevival.sunnahassistant.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.thesunnahrevival.sunnahassistant.audio.QuranAudioDownloads
import org.koin.mp.KoinPlatform

class AudioDownloadCancelReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) =
        KoinPlatform.getKoin().get<QuranAudioDownloads>().cancelAll()
}
