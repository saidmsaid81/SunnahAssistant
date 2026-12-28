package com.thesunnahrevival.sunnahassistant.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownload
import org.koin.mp.KoinPlatform

class RecitationDownloadCancelReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) =
        KoinPlatform.getKoin().get<RecitationDownload>().cancel()
}
