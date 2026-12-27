package com.thesunnahrevival.sunnahassistant.data.repositories

import android.content.Context
import com.thesunnahrevival.sunnahassistant.data.local.AppSettingsDao
import com.thesunnahrevival.sunnahassistant.data.local.SunnahAssistantDatabase
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The settings of the app. Everything that reads or changes them shares this one instance. */
interface SettingsRepository {

    /**
     * Null until they have been read. A change is seen here at once, before it is saved. It only
     * follows the database while somebody collects it; use [getSettings] outside of screens.
     */
    val settings: StateFlow<AppSettings?>

    /** Reads what is saved, after waiting for the changes that are still being saved. */
    suspend fun getSettings(): AppSettings?

    /**
     * Saves what [change] returns, also if the caller is gone by then. [change] is called twice:
     * at once for [settings], and later on another thread for the saved ones. So it must return a
     * copy, have no other effects, and not read anything that can change, such as screen state.
     * Returns the changed settings, or null if they have not been read yet; it is saved even then.
     */
    fun update(change: (AppSettings) -> AppSettings): AppSettings?

    companion object {
        @Volatile
        private var instance: DefaultSettingsRepository? = null

        fun getInstance(context: Context): SettingsRepository = getDefaultInstance(context)

        /** Belongs to the same instance as [getInstance]. */
        fun getRestoreControl(context: Context): SettingsRestoreControl = getDefaultInstance(context)

        private fun getDefaultInstance(context: Context): DefaultSettingsRepository =
            instance ?: synchronized(this) {
                instance ?: createInstance(context.applicationContext).also { instance = it }
            }

        // The DAO is asked for every time, because a restore closes the database.
        private fun createInstance(applicationContext: Context) = DefaultSettingsRepository(
            getDao = { SunnahAssistantDatabase.getInstance(applicationContext).appSettingsDao() },
            ioDispatcher = Dispatchers.IO
        )
    }
}

/** For [BackupRepository], which replaces the database together with the settings in it. */
interface SettingsRestoreControl {

    /** True from [onDataRestored] until [onAppRestarted]. Changes made in between are not saved. */
    val isDataRestored: StateFlow<Boolean>

    /**
     * Waits for a save that is running. The next ones wait until [action] is done, so [action] must
     * not wait for one, and not use [SettingsRepository.getSettings], which does.
     */
    suspend fun <T> withSavesPaused(action: suspend () -> T): T

    /** Screens that are still open must not put the old settings back over the restored ones. */
    fun onDataRestored()

    suspend fun onAppRestarted()
}

private class DefaultSettingsRepository(
    private val getDao: () -> AppSettingsDao,
    private val ioDispatcher: CoroutineDispatcher
) : SettingsRepository, SettingsRestoreControl {

    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    private val _settings = MutableStateFlow<AppSettings?>(null)
    override val settings: StateFlow<AppSettings?> = _settings.asStateFlow()

    private val _isDataRestored = MutableStateFlow(false)
    override val isDataRestored: StateFlow<Boolean> = _isDataRestored.asStateFlow()

    /** Counts how often the database can have been closed, which ends everything that follows it. */
    private val databaseVersion = MutableStateFlow(0)

    /** Held while the settings are saved, read or restored. */
    private val databaseLock = Mutex()

    // Both are guarded by this object's monitor, together with every change of _settings.
    private var lastSave: Job? = null
    private var pendingSaves = 0

    init {
        scope.launch { followDatabase() }
    }

    /** Widgets and the download screen change settings too. */
    private suspend fun followDatabase() {
        val isUsed = _settings.subscriptionCount.map { it > 0 }.distinctUntilChanged()
        combine(isUsed, databaseVersion) { used, _ -> used }.collectLatest { used ->
            // Read again under the lock, because a row can be older than the last save by now.
            if (used) getDao().getSettings().collect { readSettings() }
        }
    }

    private suspend fun readSettings(): AppSettings? = databaseLock.withLock {
        getDao().getSettingsValue().also(::showSaved)
    }

    /** Newer changes that are not saved yet stay, and after a restore the app has to restart first. */
    @Synchronized
    private fun showSaved(savedSettings: AppSettings?) {
        if (savedSettings == null || isDataRestored.value) return
        if (pendingSaves == 0 || _settings.value == null) _settings.value = savedSettings
    }

    override suspend fun getSettings(): AppSettings? = withContext(ioDispatcher) {
        awaitSaves()
        readSettings()
    }

    @Synchronized
    override fun update(change: (AppSettings) -> AppSettings): AppSettings? {
        val changedSettings = _settings.value?.let(change)
        if (changedSettings != null) _settings.value = changedSettings

        val previousSave = lastSave
        pendingSaves++
        lastSave = scope.launch {
            // One at a time, so that the last change is also the one that stays.
            previousSave?.join()
            save(change)
        }
        return changedSettings
    }

    private suspend fun save(change: (AppSettings) -> AppSettings) = databaseLock.withLock {
        var savedSettings: AppSettings? = null
        try {
            if (!isDataRestored.value) savedSettings = getDao().changeSettings(change)
        } finally {
            synchronized(this) {
                pendingSaves--
                showSaved(savedSettings)
            }
        }
    }

    /** Also waits for the ones that are added in the meantime. */
    private suspend fun awaitSaves() {
        while (true) {
            val save = synchronized(this) { lastSave }
            if (save == null || save.isCompleted) return
            save.join()
        }
    }

    override suspend fun <T> withSavesPaused(action: suspend () -> T): T = databaseLock.withLock {
        try {
            action()
        } finally {
            databaseVersion.update { it + 1 }
        }
    }

    @Synchronized
    override fun onDataRestored() {
        _isDataRestored.value = true
        _settings.value = null
    }

    override suspend fun onAppRestarted() {
        // One that was waiting for the restore to finish must still see that it is too late.
        awaitSaves()
        _isDataRestored.value = false
        databaseVersion.update { it + 1 }
    }
}
