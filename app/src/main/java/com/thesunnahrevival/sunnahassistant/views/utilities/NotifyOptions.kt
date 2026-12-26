package com.thesunnahrevival.sunnahassistant.views.utilities

/** Positions in `R.array.notify_options`; the ones between these are in [offsetByNotifyOption]. */
const val NO_NOTIFICATION_OPTION = 0
const val CUSTOM_OFFSET_OPTION = 5

val offsetByNotifyOption = mapOf(1 to 0, 2 to -5, 3 to -15, 4 to -30)

fun getNotifyOption(isEnabled: Boolean, offsetInMinutes: Int): Int =
    if (isEnabled) {
        offsetByNotifyOption.entries.find { it.value == offsetInMinutes }?.key ?: CUSTOM_OFFSET_OPTION
    } else {
        NO_NOTIFICATION_OPTION
    }
