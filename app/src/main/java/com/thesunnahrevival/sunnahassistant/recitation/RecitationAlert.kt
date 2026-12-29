package com.thesunnahrevival.sunnahassistant.recitation

/** How the user notices a word to check. The [code] is saved, so it may not change. */
enum class RecitationAlert(val code: Int) {
    VIBRATION(0),

    /** Like a teacher who taps on the table. */
    KNOCK(1),

    /** Only the mark on the page. */
    NONE(2);

    companion object {
        fun ofCode(code: Int?): RecitationAlert = entries.find { it.code == code } ?: VIBRATION
    }
}

interface RecitationAlerter {
    fun alert(alert: RecitationAlert)
}
