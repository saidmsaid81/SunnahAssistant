package com.thesunnahrevival.sunnahassistant.viewmodels

/** What the user does before the app can listen: the download, and the microphone. */
interface RecitationSetupHandler {

    /** Downloads what is missing, and then loads it. */
    fun prepare()

    fun cancelDownload()

    fun closeSheet()

    fun onMicrophoneAnswer(isBlocked: Boolean)

    /** The user may have allowed it in the settings of Android. */
    fun checkMicrophone()

    /** The microphone is never on when the screen is not visible. */
    fun setVisible(isVisible: Boolean)
}
