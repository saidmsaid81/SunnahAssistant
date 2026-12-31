package com.thesunnahrevival.sunnahassistant.audio

import android.content.Context
import android.util.Log
import com.thesunnahrevival.sunnahassistant.BuildConfig
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException

private const val LOG_TAG = "QuranAudioFiles"
private const val FILE_EXTENSION = "mp3"

/** Not part of the backup that Android makes, because the user can download the files again. */
class FileQuranAudioFiles(
    private val applicationContext: Context,
    private val okHttpClient: OkHttpClient,
    private val ioDispatcher: CoroutineDispatcher
) : QuranAudioFiles {

    private val directory by lazy { File(applicationContext.noBackupFilesDir, "quran_audio") }
    private val pendingDownloadsFile get() = File(directory, "pending_downloads.txt")

    override fun getSavedFile(source: AudioSource, fileNumber: Int): String? =
        getFile(source, fileNumber).takeIf { it.exists() }?.path

    override suspend fun getSavedFileNumbers(source: AudioSource): Set<Int> = withContext(ioDispatcher) {
        File(directory, source.folder).listFiles().orEmpty()
            .filter { it.extension == FILE_EXTENSION }
            .mapNotNullTo(mutableSetOf()) { it.nameWithoutExtension.toIntOrNull() }
    }

    override suspend fun download(source: AudioSource, fileNumber: Int, url: String): Boolean =
        withContext(ioDispatcher) {
            val file = getFile(source, fileNumber)
            val unfinishedFile = File(file.path + ".part")
            try {
                file.parentFile?.mkdirs()
                runInterruptible { save(url, unfinishedFile) }
                // Only a file that is complete gets its real name.
                unfinishedFile.renameTo(file)
            } catch (exception: IOException) {
                if (BuildConfig.DEBUG) Log.e(LOG_TAG, "Could not download $url", exception)
                false
            } finally {
                unfinishedFile.delete()
            }
        }

    private fun save(url: String, file: File) {
        okHttpClient.newCall(Request.Builder().url(url).build()).execute().use { response ->
            val body = response.body
            if (!response.isSuccessful || body == null) throw IOException("Response ${response.code}")
            file.outputStream().use { output -> body.byteStream().copyTo(output) }
        }
    }

    override suspend fun delete(source: AudioSource, fileNumbers: Iterable<Int>) = withContext(ioDispatcher) {
        fileNumbers.forEach { getFile(source, it).delete() }
    }

    override suspend fun getSizes(source: AudioSource): List<Int> = withContext(ioDispatcher) {
        applicationContext.assets.open("quran_audio_sizes/${source.folder}.txt").bufferedReader()
            .use { it.readText() }
            .trim()
            .split(',')
            .map { it.toInt() }
    }

    override suspend fun readPendingDownloads(): List<AudioDownload> = withContext(ioDispatcher) {
        try {
            if (pendingDownloadsFile.exists()) {
                pendingDownloadsFile.readLines().mapNotNull(::parseDownload)
            } else {
                emptyList()
            }
        } catch (exception: IOException) {
            Log.e(LOG_TAG, "Could not read the pending downloads", exception)
            emptyList()
        }
    }

    override suspend fun savePendingDownloads(downloads: List<AudioDownload>) = withContext(ioDispatcher) {
        try {
            directory.mkdirs()
            pendingDownloadsFile.writeText(
                downloads.joinToString("\n") {
                    "${it.source.code} ${it.surahId} ${it.ayahIds.first} ${it.ayahIds.last} ${it.status}"
                }
            )
        } catch (exception: IOException) {
            Log.e(LOG_TAG, "Could not save the pending downloads", exception)
            Unit
        }
    }

    private fun parseDownload(line: String): AudioDownload? {
        val parts = line.split(' ')
        val numbers = parts.take(NUMBERS_IN_LINE).mapNotNull { it.toIntOrNull() }
        if (numbers.size < NUMBERS_IN_LINE) return null
        val (code, surahId, first, last) = numbers
        return AudioDownload(
            source = AudioSource.entries.find { it.code == code } ?: return null,
            surahId = surahId,
            ayahIds = first..last,
            status = AudioDownload.Status.entries.find { it.name == parts.last() } ?: AudioDownload.Status.WAITING
        )
    }

    private fun getFile(source: AudioSource, fileNumber: Int) =
        File(File(directory, source.folder), "$fileNumber.$FILE_EXTENSION")

    private companion object {
        const val NUMBERS_IN_LINE = 4
    }
}
