package com.thesunnahrevival.sunnahassistant.recitation

import android.util.Log
import java.io.File
import java.io.IOException
import kotlin.math.abs
import kotlin.time.Clock
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Writes down everything that the engine reports, to find out why it heard something wrong. Only for debug builds:
 * the files say what was recited. They hold no sound, stay on the phone and are not part of its backup.
 */
class RecitationLogs(
    private val folder: File,
    private val scope: CoroutineScope,
    ioDispatcher: CoroutineDispatcher
) {
    /** One line after the other, in the right order. */
    private val dispatcher = ioDispatcher.limitedParallelism(1)

    /** Starts a new file. [title] says what is recited. */
    fun start(title: String): RecitationLog {
        val file = File(folder, "${Clock.System.now().toString().replace(':', '-')}.txt")
        val log = RecitationLog { line -> scope.launch(dispatcher) { write(file, line) } }
        scope.launch(dispatcher) { deleteOldFiles() }
        log.add(title)
        return log
    }

    private fun write(file: File, line: String) = try {
        folder.mkdirs()
        file.appendText("$line\n")
    } catch (exception: IOException) {
        Log.w(LOG_TAG, "Could not write the log", exception)
    }

    private fun deleteOldFiles() {
        folder.listFiles()?.sortedByDescending { it.name }?.drop(KEPT_FILES)?.forEach { it.delete() }
    }

    private companion object {
        const val LOG_TAG = "RecitationLogs"
        const val KEPT_FILES = 50
    }
}

/** The log of one recitation. Each line starts with the time since the start, and how much sound went in. */
class RecitationLog(private val writeLine: (String) -> Unit) {

    private val startedAt = TimeSource.Monotonic.markNow()
    private var sampleCount = 0L
    private var loudest = 0f

    fun add(text: String) {
        val soundMs = sampleCount * 1000 / Microphone.SAMPLE_RATE
        writeLine("${startedAt.elapsedNow().inWholeMilliseconds} ms, sound $soundMs ms: $text")
    }

    /** Writes how loud it was, once a second. */
    fun addSound(samples: FloatArray) {
        val secondsBefore = sampleCount / Microphone.SAMPLE_RATE
        sampleCount += samples.size
        loudest = maxOf(loudest, samples.maxOfOrNull(::abs) ?: 0f)
        if (sampleCount / Microphone.SAMPLE_RATE == secondsBefore) return
        add("loudest $loudest")
        loudest = 0f
    }
}
