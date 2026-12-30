package com.thesunnahrevival.sunnahassistant.recitation

import kotlinx.coroutines.flow.Flow

interface Microphone {

    /** Whether the user has allowed it. */
    val isAllowed: Boolean

    /**
     * Listens for as long as it is collected. Nothing is saved. Needs the permission of the user, and
     * throws [MicrophoneUnavailableException] when it cannot listen.
     */
    fun listen(): Flow<FloatArray>

    companion object {
        const val SAMPLE_RATE = 16_000
    }
}

class MicrophoneUnavailableException : Exception("The microphone cannot be used")
