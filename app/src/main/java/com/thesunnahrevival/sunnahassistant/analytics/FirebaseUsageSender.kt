package com.thesunnahrevival.sunnahassistant.analytics

import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.core.os.bundleOf
import com.google.firebase.analytics.FirebaseAnalytics
import com.thesunnahrevival.sunnahassistant.BuildConfig

private const val LOG_TAG = "UsageAnalytics"

/** The only place that knows Firebase Analytics. The manifest keeps it off until [setOn]. */
class FirebaseUsageSender(applicationContext: Context) : UsageSender {

    private val firebase = FirebaseAnalytics.getInstance(applicationContext)

    override fun setOn(isOn: Boolean) {
        log("on: $isOn")
        firebase.setAnalyticsCollectionEnabled(isOn)
    }

    override fun resetId() {
        log("reset id")
        firebase.resetAnalyticsData()
    }

    override fun send(event: UsageEvent) {
        log("${event.name} ${event.details}")
        firebase.logEvent(event.name, Bundle().apply { event.details.forEach(::putString) })
    }

    override fun sendScreen(name: String) = firebase.logEvent(
        FirebaseAnalytics.Event.SCREEN_VIEW,
        bundleOf(
            FirebaseAnalytics.Param.SCREEN_NAME to name,
            FirebaseAnalytics.Param.SCREEN_CLASS to name
        )
    )

    override fun setLabels(labels: Map<String, String>) {
        log("labels $labels")
        labels.forEach { (name, value) -> firebase.setUserProperty(name, value) }
    }

    /** To see on a developer's phone what is sent. */
    private fun log(message: String) {
        if (BuildConfig.DEBUG) Log.d(LOG_TAG, message)
    }
}
