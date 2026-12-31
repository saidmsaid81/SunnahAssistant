package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import android.database.DatabaseUtils
import android.database.sqlite.SQLiteDatabase
import android.media.RingtoneManager
import android.net.Uri
import android.util.Log
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.repositories.RestoreResult.Failure
import com.thesunnahrevival.sunnahassistant.utilities.DB_NAME
import com.thesunnahrevival.sunnahassistant.utilities.DB_NAME_TEMP
import com.thesunnahrevival.sunnahassistant.utilities.Encryption
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.io.InputStream
import java.io.InvalidClassException
import java.io.ObjectInputStream
import java.io.ObjectStreamClass
import javax.crypto.BadPaddingException

private const val LOG_TAG = "BackupRepository"
private const val SQLITE_HEADER = "SQLite format 3\u0000"

/**
 * Backs up the database to a file that the user picks, and restores it. Call it on an IO thread and
 * do not cancel it: a restore must not stop halfway.
 */
interface BackupRepository {

    /** True from a successful restore until [onAppRestarted]. The app has to restart in between. */
    val isDataRestored: StateFlow<Boolean>

    /** The backup is encrypted if there is a [password]. Returns whether it worked. */
    suspend fun backUp(uri: Uri, password: String?): Boolean

    /** If it does not work, the data of the app stays as it was. */
    suspend fun restore(uri: Uri): RestoreResult

    suspend fun restoreEncrypted(uri: Uri, password: String): RestoreResult

    suspend fun onAppRestarted()

    /** Runs [action] when no backup or restore is running. The next one waits until it is done. */
    suspend fun <T> withRestoresPaused(action: suspend () -> T): T

    companion object {
        @Volatile
        private var instance: BackupRepository? = null

        fun getInstance(context: Context): BackupRepository =
            instance ?: synchronized(this) {
                instance ?: DefaultBackupRepository(context.applicationContext).also { instance = it }
            }
    }
}

sealed interface RestoreResult {
    data object Restored : RestoreResult

    /** The file is not a database, so it may be encrypted. */
    data object PasswordNeeded : RestoreResult

    enum class Failure : RestoreResult { INCORRECT_PASSWORD, INVALID_FILE, OTHER }
}

private class DefaultBackupRepository(
    private val applicationContext: Context
) : BackupRepository {

    private val settingsControl = SettingsRepository.getRestoreControl(applicationContext)
    private val quranTranslationRepository = QuranTranslationRepository.getInstance(applicationContext)

    // Asked for every time, because a restore closes the database.
    private val database: SunnahAssistantDatabase
        get() = SunnahAssistantDatabase.getInstance(applicationContext)

    private val databaseFile: File
        get() = applicationContext.getDatabasePath(DB_NAME)

    /** Always taken before the settings are paused, never the other way round. */
    private val restoreLock = Mutex()

    override val isDataRestored: StateFlow<Boolean> = settingsControl.isDataRestored

    override suspend fun <T> withRestoresPaused(action: suspend () -> T): T =
        restoreLock.withLock { action() }

    override suspend fun backUp(uri: Uri, password: String?): Boolean =
        try {
            val data = restoreLock.withLock {
                // The database may have to be closed, which would stop a save that is running.
                settingsControl.withSavesPaused { readDatabaseFile() }
            }
            writeBackup(uri, data, password)
            true
        } catch (exception: Exception) {
            Log.e(LOG_TAG, "Backup failed", exception)
            false
        }

    /** Closes the database only if it has to, because open screens stop updating after that. */
    private fun readDatabaseFile(): ByteArray {
        if (!database.flushToFile()) database.closeDB()
        return databaseFile.readBytes()
    }

    private fun writeBackup(uri: Uri, data: ByteArray, password: String?) {
        val outputBytes = password?.let { Encryption().encrypt(data, it) } ?: data
        val outputStream = applicationContext.contentResolver.openOutputStream(uri)
            ?: throw FileNotFoundException("Cannot write to the picked file")
        outputStream.use { it.write(outputBytes) }
    }

    override suspend fun restore(uri: Uri): RestoreResult = restoreFrom(uri) { inputStream ->
        val backup = inputStream.readBytes()
        // Checked before the database is replaced, because open screens still read it.
        if (backup.isSQLiteDatabase()) replaceDatabase(backup) else RestoreResult.PasswordNeeded
    }

    override suspend fun restoreEncrypted(uri: Uri, password: String): RestoreResult =
        restoreFrom(uri) { inputStream ->
            val backup = try {
                decryptBackup(inputStream, password)
            } catch (exception: Exception) {
                Log.e(LOG_TAG, "Decryption failed", exception)
                return@restoreFrom if (exception is BadPaddingException) {
                    Failure.INCORRECT_PASSWORD
                } else {
                    Failure.INVALID_FILE
                }
            }
            when {
                backup == null -> Failure.INVALID_FILE
                // A few wrong passwords decrypt to garbage without an error.
                !backup.isSQLiteDatabase() -> Failure.INCORRECT_PASSWORD
                else -> replaceDatabase(backup)
            }
        }

    private suspend fun restoreFrom(
        uri: Uri,
        restore: suspend (InputStream) -> RestoreResult
    ): RestoreResult =
        try {
            val inputStream = applicationContext.contentResolver.openInputStream(uri)
                ?: throw FileNotFoundException("Cannot read the picked file")
            inputStream.use {
                restoreLock.withLock { restore(it) }
            }
        } catch (exception: Exception) {
            Log.e(LOG_TAG, "Restore failed", exception)
            Failure.OTHER
        }

    /** Returns null if the file does not have the parts of an encrypted backup. */
    private fun decryptBackup(inputStream: InputStream, password: String): ByteArray? {
        val raw = inputStream.readBytes()
        val encryption = Encryption()
        if (encryption.isVersionedFormat(raw)) {
            return encryption.decrypt(raw, password)
        }
        val parts = LegacyBackupObjectInputStream(ByteArrayInputStream(raw)).use {
            it.readObject()
        } as? Map<*, *> ?: return null
        val encryptedData = listOf("iv", "salt", "encrypted").associateWith { key ->
            parts[key] as? ByteArray ?: return null
        }
        return encryption.decryptLegacy(encryptedData, password)
    }

    /** Restricts legacy Java deserialization to the exact types v2.x backups wrote. */
    private class LegacyBackupObjectInputStream(input: InputStream) : ObjectInputStream(input) {
        override fun resolveClass(desc: ObjectStreamClass): Class<*> {
            if (desc.name !in ALLOWED_CLASSES) {
                throw InvalidClassException("Disallowed class in backup", desc.name)
            }
            return super.resolveClass(desc)
        }

        private companion object {
            val ALLOWED_CLASSES = setOf(
                "java.util.LinkedHashMap",
                "java.util.HashMap",
                "java.lang.String",
                "[B"
            )
        }
    }

    private suspend fun replaceDatabase(backup: ByteArray): RestoreResult {
        // Checked first: open screens stop updating once the database is closed.
        if (!isAppBackup(backup)) return Failure.INVALID_FILE

        return settingsControl.withSavesPaused {
            val safetyCopy = applicationContext.getDatabasePath(DB_NAME_TEMP)
            when {
                !copyDatabaseTo(safetyCopy) -> Failure.OTHER
                !tryToReplaceDatabase(backup) -> {
                    database.runWhileClosed { safetyCopy.copyTo(databaseFile, overwrite = true) }
                    safetyCopy.delete()
                    Failure.INVALID_FILE
                }
                else -> {
                    safetyCopy.delete()
                    settingsControl.onDataRestored()
                    RestoreResult.Restored
                }
            }
        }
    }

    private fun copyDatabaseTo(copy: File): Boolean =
        try {
            database.runWhileClosed { databaseFile.copyTo(copy, overwrite = true) }
            true
        } catch (exception: IOException) {
            Log.e(LOG_TAG, "Could not make a safety copy", exception)
            copy.delete()
            false
        }

    /** Opening the new file also upgrades a backup from an older version, which can fail. */
    private suspend fun tryToReplaceDatabase(backup: ByteArray): Boolean =
        try {
            val currentSettings = database.appSettingsDao().getSettingsValue()
            database.runWhileClosed { databaseFile.writeBytes(backup) }
            val restoredSettings = database.appSettingsDao().getSettingsValue()
            if (restoredSettings != null) adaptToThisPhone(restoredSettings, currentSettings)
            restoredSettings != null
        } catch (exception: Exception) {
            Log.e(LOG_TAG, "Could not use the restored database", exception)
            false
        }

    /**
     * The tone in the backup may not exist here, and other translations may be installed. A backup
     * must not turn on sharing usage data for someone who has it off now.
     */
    private suspend fun adaptToThisPhone(restoredSettings: AppSettings, currentSettings: AppSettings?) {
        val defaultTone = RingtoneManager.getActualDefaultRingtoneUri(
            applicationContext, RingtoneManager.TYPE_NOTIFICATION
        )
        database.appSettingsDao().updateSettings(
            restoredSettings.copy(
                notificationToneUri = defaultTone,
                shareAnonymousUsageData = restoredSettings.shareAnonymousUsageData &&
                    currentSettings?.shareAnonymousUsageData == true
            )
        )
        quranTranslationRepository.resetUpdateCheckCache()
    }

    /** False for another app's database, a damaged file and a backup from a newer app version. */
    private fun isAppBackup(data: ByteArray): Boolean {
        val copy = File(applicationContext.cacheDir, "backup_to_check.db")
        return try {
            copy.writeBytes(data)
            SQLiteDatabase.openDatabase(copy.path, null, SQLiteDatabase.OPEN_READWRITE).use {
                it.version <= database.openHelper.readableDatabase.version &&
                    DatabaseUtils.queryNumEntries(it, "app_settings") > 0
            }
        } catch (exception: Exception) {
            Log.e(LOG_TAG, "Could not open the backup", exception)
            false
        } finally {
            SQLiteDatabase.deleteDatabase(copy)
        }
    }

    private fun ByteArray.isSQLiteDatabase(): Boolean {
        val header = SQLITE_HEADER.toByteArray()
        return size > header.size && copyOf(header.size).contentEquals(header)
    }

    override suspend fun onAppRestarted() = settingsControl.onAppRestarted()
}
