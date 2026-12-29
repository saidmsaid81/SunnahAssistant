package com.thesunnahrevival.sunnahassistant.recitation

import android.content.Context
import android.util.Log
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownload.Result
import com.thesunnahrevival.sunnahassistant.recitation.RecitationDownloadState.Problem
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

private const val LOG_TAG = "RecitationDownload"

/** Puts the files where Tilawa looks for them, so that it has nothing left to download. */
class TilawaDownload(
    private val applicationContext: Context,
    private val okHttpClient: OkHttpClient,
    private val isOffline: () -> Boolean,
    /** Makes sure that [run] is called. */
    private val startInBackground: () -> Unit,
    private val stopInBackground: () -> Unit,
    private val scope: CoroutineScope,
    private val ioDispatcher: CoroutineDispatcher
) : RecitationDownload {

    /** [path] is on the server, and [savedPath] on the phone. */
    private class RemoteFile(val path: String, val savedPath: String, val bytes: Long, val sha256: String)

    private class DamagedFileException(path: String) : IOException("$path is damaged")

    /** Trying again gives the same result. */
    private class DownloadException(val problem: Problem, message: String) : IOException(message)

    private val directory by lazy { File(applicationContext.noBackupFilesDir, "tilawa") }
    private val RemoteFile.saved get() = File(directory, savedPath)
    private val RemoteFile.unfinished get() = File(directory, "$savedPath.part")

    /** Tilawa and this class both only give a file its real name when it is complete and correct. */
    private val RemoteFile.isSaved get() = saved.length() == bytes

    private val savedBytes get() = FILES.sumOf { if (it.isSaved) it.bytes else it.unfinished.length() }

    private val _state = MutableStateFlow<RecitationDownloadState>(RecitationDownloadState.NotStarted)
    override val state: StateFlow<RecitationDownloadState> = _state.asStateFlow()

    /** Files are never written and deleted at the same time. */
    private val mutex = Mutex()
    private var cancelling: Job? = null

    @Volatile
    private var isCancelled = false

    override suspend fun isDone(): Boolean = withContext(ioDispatcher) { FILES.all { it.isSaved } }

    override suspend fun isStarted(): Boolean {
        cancelling?.join()
        // It may still wait for its first bytes.
        if (_state.value is RecitationDownloadState.Running) return true
        return withContext(ioDispatcher) { savedBytes > 0 }
    }

    override fun start() {
        if (_state.value is RecitationDownloadState.Running) return
        isCancelled = false
        val previous = cancelling
        scope.launch {
            previous?.join()
            showProgress(savedBytes, isWaitingForInternet = isOffline())
            startInBackground()
        }
    }

    override fun cancel() {
        // The notification may still be there for a moment.
        if (_state.value == RecitationDownloadState.Done) return
        isCancelled = true
        stopInBackground()
        _state.value = RecitationDownloadState.NotStarted
        cancelling = scope.launch {
            mutex.withLock {
                withContext(ioDispatcher) {
                    FILES.forEach {
                        it.saved.delete()
                        it.unfinished.delete()
                    }
                }
                _state.value = RecitationDownloadState.NotStarted
            }
        }
    }

    override suspend fun run(): Result = mutex.withLock {
        if (isCancelled) return Result.NOTHING_TO_DO
        try {
            val wasDone = isDone()
            withContext(ioDispatcher) { downloadAll() }
            _state.value = RecitationDownloadState.Done
            if (wasDone) Result.NOTHING_TO_DO else Result.DONE
        } catch (exception: CancellationException) {
            // Android stops the work when the internet is gone, and starts it again later.
            showWaiting()
            throw exception
        } catch (exception: IOException) {
            Log.e(LOG_TAG, "Could not download the files", exception)
            when {
                exception is DownloadException -> fail(exception.problem)
                exception is DamagedFileException -> fail(Problem.OTHER)
                isOffline() -> {
                    showWaiting()
                    Result.WAITING
                }
                else -> fail(Problem.CONNECTION)
            }
        }
    }

    private fun fail(problem: Problem): Result {
        _state.value = RecitationDownloadState.Failed(problem)
        return Result.FAILED
    }

    private fun showWaiting() = _state.update { state ->
        if (state is RecitationDownloadState.Running) state.copy(isWaitingForInternet = true) else state
    }

    private fun showProgress(bytes: Long, isWaitingForInternet: Boolean = false) {
        _state.value = RecitationDownloadState.Running(bytes, TOTAL_BYTES, isWaitingForInternet)
    }

    /** Throws an [IOException] when it cannot go on. */
    private suspend fun downloadAll() {
        showProgress(savedBytes)
        FILES.filterNot { it.isSaved }.forEach { file ->
            var failures = 0
            while (!file.isSaved) {
                val bytesBefore = file.unfinished.length()
                try {
                    runInterruptible { download(file) }
                } catch (exception: IOException) {
                    currentCoroutineContext().ensureActive()
                    // The connection can break many times, as long as it gets further.
                    failures = if (file.unfinished.length() > bytesBefore) 1 else failures + 1
                    if (exception is DownloadException || failures >= MAX_FAILURES || isOffline()) throw exception
                    Log.w(LOG_TAG, "Trying again", exception)
                    delay(failures * RETRY_DELAY_MS)
                }
            }
        }
    }

    /** Goes on where it stopped before. */
    private fun download(file: RemoteFile) {
        val unfinished = file.unfinished
        unfinished.parentFile?.mkdirs()
        val bytesLeft = file.bytes - unfinished.length()
        if (directory.usableSpace < bytesLeft) {
            throw DownloadException(Problem.NO_SPACE, "$bytesLeft bytes do not fit")
        }
        if (bytesLeft > 0) {
            val request = Request.Builder().url(BASE_URL + file.path)
                .header("Range", "bytes=${unfinished.length()}-")
                // The bytes must be those of the file itself, to go on in the middle.
                .header("Accept-Encoding", "identity")
                .build()
            okHttpClient.newCall(request).execute().use { save(it, unfinished) }
        }
        finish(file)
    }

    private fun save(response: Response, unfinished: File) {
        val body = response.body
        if (!response.isSuccessful || body == null) {
            // A server that is busy may answer a moment later.
            val message = "Response ${response.code}"
            val isFinal = response.code in 400..499 && response.code !in BUSY_CODES
            throw if (isFinal) DownloadException(Problem.OTHER, message) else IOException(message)
        }
        val isRestOfFile = response.code == HTTP_PARTIAL
        FileOutputStream(unfinished, isRestOfFile).use { output ->
            val bytesBefore = savedBytes
            var savedNow = 0L
            val buffer = ByteArray(BUFFER_BYTES)
            val input = body.byteStream()
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                output.write(buffer, 0, count)
                savedNow += count
                showProgress(bytesBefore + savedNow)
            }
        }
    }

    /** Tilawa does not check a file that is already there. */
    private fun finish(file: RemoteFile) {
        val unfinished = file.unfinished
        if (unfinished.length() < file.bytes) throw IOException("The connection ended early")
        if (unfinished.length() != file.bytes || getSha256(unfinished) != file.sha256) {
            unfinished.delete()
            throw DamagedFileException(file.path)
        }
        if (!unfinished.renameTo(file.saved)) {
            throw DownloadException(Problem.OTHER, "${file.savedPath} could not be saved")
        }
    }

    private fun getSha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(BUFFER_BYTES)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val MEGABYTES = 42

        /** Our own copy, because the server of Tilawa is slow. */
        const val BASE_URL =
            "https://raw.githubusercontent.com/saidmsaid81/Sunnah-Assistant-Resources/main/tilawa/v6/"

        private const val HTTP_PARTIAL = 206

        /** The request took too long, or there were too many. */
        private val BUSY_CODES = setOf(408, 429)

        private const val BUFFER_BYTES = 64 * 1024
        private const val MAX_FAILURES = 4
        private const val RETRY_DELAY_MS = 2_000L

        private val FILES = listOf(
            RemoteFile(
                path = "reference/ref-v6-45.json",
                savedPath = "reference/ref-v6-45.json",
                bytes = 2_274_422,
                sha256 = "09d628ac59dde4dd5f2c6cb159a3019f1ac95761c012d2eea347991aadc8ee08"
            ),
            RemoteFile(
                path = "models/tilawa-v6-verifier-int8/2/verifier.onnx",
                savedPath = "tilawa-v6-verifier-int8@2/verifier.onnx",
                bytes = 13_692_713,
                sha256 = "292b3eb01361e3d6c43b4ab07f68770026708e74abd0f9b0a91fc95057299a2a"
            ),
            RemoteFile(
                path = "models/tilawa-v6-lite-int8/2/model.onnx",
                savedPath = "tilawa-v6-lite-int8@2/model.onnx",
                bytes = 25_730_001,
                sha256 = "fa3afec750979740f4477cee9837f9fbe07290eea239e11743baddb06f19d8a0"
            )
        )
        private val TOTAL_BYTES = FILES.sumOf { it.bytes }
    }
}
