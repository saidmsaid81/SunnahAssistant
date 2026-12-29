package com.thesunnahrevival.sunnahassistant.audio

/** Plays one short recording, only while its screen is open. */
interface ClipPlayer {

    /**
     * Returns after the end of [source], a link or a file. It stops when the coroutine is cancelled. Call
     * it on the main thread.
     */
    suspend fun play(source: String): ClipResult
}

enum class ClipResult {
    PLAYED,

    /** By a call, or another app that plays sound. */
    INTERRUPTED,
    FAILED
}
