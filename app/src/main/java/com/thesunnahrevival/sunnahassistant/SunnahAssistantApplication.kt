package com.thesunnahrevival.sunnahassistant

import android.app.Application
import com.thesunnahrevival.sunnahassistant.di.appModules
import org.koin.core.context.startKoin

class SunnahAssistantApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        startKoin { modules(appModules(this@SunnahAssistantApplication)) }
    }
}
