package com.thesunnahrevival.sunnahassistant.data.model.dto

data class AdhanTimes(
    val adhanAtMillis: List<Long>,
    val customMinusAdhanMinutes: List<Int?>
) {
    /** Null when the prayer has no custom time, or one that is the same as the adhan. */
    fun columnFor(prayerIndex: Int): AdhanColumn? {
        val adhanAt = adhanAtMillis.getOrNull(prayerIndex) ?: return null
        val difference = customMinusAdhanMinutes.getOrNull(prayerIndex) ?: return null
        if (difference == 0) return null
        return AdhanColumn(adhanAtMillis = adhanAt, isSetBeforeAdhan = difference < 0)
    }
}

data class AdhanColumn(
    val adhanAtMillis: Long,
    val isSetBeforeAdhan: Boolean
)
