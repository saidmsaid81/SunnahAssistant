package com.thesunnahrevival.sunnahassistant.analytics

/** Sends usage data to the analytics service, but only while it is on. */
interface UsageSender {

    /** Stays like this after the app is closed. It is off until this is called the first time. */
    fun setOn(isOn: Boolean)

    /** Forgets the id that connects what was sent before. */
    fun resetId()

    fun send(event: UsageEvent)

    fun sendScreen(name: String)

    /** How the app is set up, such as its theme. */
    fun setLabels(labels: Map<String, String>)
}
