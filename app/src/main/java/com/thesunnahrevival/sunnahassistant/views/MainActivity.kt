package com.thesunnahrevival.sunnahassistant.views

import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material.SnackbarDuration
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.SnackbarResult
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentContainerView
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.review.ReviewManagerFactory
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.ktx.analytics
import com.google.firebase.ktx.Firebase
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.InAppBrowser
import com.thesunnahrevival.sunnahassistant.utilities.PREDEFINED_TO_DO_ID
import com.thesunnahrevival.sunnahassistant.utilities.REQUESTCODEFORUPDATE
import com.thesunnahrevival.sunnahassistant.utilities.EXTRA_IS_DATA_RESTORED
import com.thesunnahrevival.sunnahassistant.utilities.REQUEST_NOTIFICATION_PERMISSION_CODE
import com.thesunnahrevival.sunnahassistant.utilities.SHARE
import com.thesunnahrevival.sunnahassistant.utilities.SUPPORTED_LOCALES
import com.thesunnahrevival.sunnahassistant.utilities.TO_DO_ID
import com.thesunnahrevival.sunnahassistant.utilities.formatTimeInMilliseconds
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantAlertDialog
import com.thesunnahrevival.sunnahassistant.views.home.CalendarFragment
import com.thesunnahrevival.sunnahassistant.views.home.TodayFragment
import com.thesunnahrevival.sunnahassistant.views.settings.BackupRestoreFragment
import com.thesunnahrevival.sunnahassistant.views.shell.AppShell
import com.thesunnahrevival.sunnahassistant.views.shell.AppTab
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars
import com.thesunnahrevival.sunnahassistant.views.toDoDetails.ToDoDetailsFragment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale
import kotlin.random.Random

open class MainActivity : AppCompatActivity() {

    private lateinit var activity: MainActivity
    lateinit var firebaseAnalytics: FirebaseAnalytics
    private lateinit var mViewModel: SunnahAssistantViewModel
    private lateinit var navController: NavController

    private var screenBars by mutableStateOf(ScreenBars())
    private val snackbarHostState = SnackbarHostState()
    private var showAlarmPermissionDialog by mutableStateOf(false)
    private val navHostContainer by lazy {
        FragmentContainerView(this).apply { id = R.id.myNavHostFragment }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        mViewModel = ViewModelProvider(this)[SunnahAssistantViewModel::class.java]
        navController = getOrAddNavHost().navController
        setContentView(createShellView())

        activity = this
        firebaseAnalytics = Firebase.analytics
        getSettings()

        mViewModel.refreshScheduledReminders()

        handleIntents(intent)
        if (savedInstanceState == null) showRestoredDataIfNeeded()

        registerBackPressCallback()
    }

    private fun handleIntents(intent: Intent?) {
        val predefinedToDoId = if (intent?.extras?.containsKey(PREDEFINED_TO_DO_ID) == true) {
            intent.extras?.getInt(PREDEFINED_TO_DO_ID)
        } else {
            null
        }
        val link = intent?.extras?.getString("link")
        if (link != null) {
            launchInAppBrowser(link, predefinedToDoId)
        }

        if (intent?.action == SHARE) {
            showShareToDo()
        }

        if (link == null && predefinedToDoId != null) {
            openTemplateToDo(predefinedToDoId)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntents(intent)
    }

    /**
     * Deliberately not the primary navigation fragment: that would let its own Back handling run
     * before [registerBackPressCallback], and Back on a tab would open the previous tab. Dialogs
     * must therefore use `requireActivity().findNavController(R.id.myNavHostFragment)`.
     */
    private fun getOrAddNavHost(): NavHostFragment {
        val existing = supportFragmentManager.findFragmentById(R.id.myNavHostFragment)
        if (existing is NavHostFragment) return existing
        return NavHostFragment.create(R.navigation.navigation).also { navHost ->
            supportFragmentManager.beginTransaction()
                .add(R.id.myNavHostFragment, navHost)
                .commitNow()
        }
    }

    /**
     * Fragments look their container up when the activity starts, before Compose has placed
     * [navHostContainer] in the window. Not needed once the NavHostFragment is gone (Slice 9f).
     */
    @Suppress("UNCHECKED_CAST")
    override fun <T : View?> findViewById(id: Int): T =
        if (id == R.id.myNavHostFragment) navHostContainer as T else super.findViewById(id)

    private fun createShellView() = ComposeView(this).apply {
        ViewCompat.setOnApplyWindowInsetsListener(this) { _, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            mViewModel.statusBarHeight.value = insets.top
            mViewModel.navBarHeight.value = insets.bottom
            windowInsets
        }
        setContent {
            SunnahAssistantTheme {
                AppShell(
                    bars = screenBars,
                    snackbarHostState = snackbarHostState,
                    onNavigateUp = ::navigateUp,
                    onTabClick = ::openTab
                ) { modifier ->
                    AndroidView(factory = { navHostContainer }, modifier = modifier)
                }
                if (showAlarmPermissionDialog) {
                    SunnahAssistantAlertDialog(
                        title = stringResource(R.string.enable_alarms_and_reminders_title),
                        message = stringResource(R.string.enable_alarms_and_reminders_message),
                        confirmText = stringResource(R.string.ok),
                        onConfirm = ::openAlarmPermissionSettings,
                        onDismiss = { showAlarmPermissionDialog = false }
                    )
                }
            }
        }
    }

    /** Called by the current screen to set what [AppShell] shows around it. */
    fun showScreenBars(bars: ScreenBars) {
        screenBars = bars
    }

    private fun openTab(tab: AppTab) {
        navController.navigate(
            when (tab) {
                AppTab.TODAY -> R.id.todayFragment
                AppTab.CALENDAR -> R.id.calendarFragment
                AppTab.TIPS -> R.id.tipsFragment
                AppTab.RESOURCES -> R.id.resourcesFragment
            }
        )
    }

    private fun registerBackPressCallback() {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (screenBars.backExitsApp || !navigateUp()) {
                    finish()
                }
            }
        }
        // No lifecycle owner: screens that handle Back themselves must always come first.
        onBackPressedDispatcher.addCallback(callback)
    }

    private fun showShareToDo() {
        val toDoId = intent.extras?.getInt(TO_DO_ID) ?: 0
        Toast.makeText(
            this,
            getString(R.string.launching_share_menu_please_wait),
            Toast.LENGTH_SHORT
        ).show()

        lifecycleScope.launch(Dispatchers.IO) {
            val toDo = mViewModel.getToDoById(toDoId)
            if (toDo != null) {
                withContext(Dispatchers.Main) {
                    val now = LocalDate.now()
                    val date = "${now.dayOfMonth} ${
                        now.month.name.lowercase().replaceFirstChar { it.titlecase() }
                    }, ${now.year}"

                    val shareIntent = Intent(Intent.ACTION_SEND)
                    shareIntent.type = "text/plain"
                    shareIntent.putExtra(
                        Intent.EXTRA_TEXT,
                        "${getString(R.string.to_do)}: ${toDo.name}\n" +
                                "${getString(R.string.to_do_category)}: ${toDo.category}\n" +
                                "${getString(R.string.date)}: $date\n" +
                                "${getString(R.string.time_label)}: ${
                                    formatTimeInMilliseconds(
                                        applicationContext,
                                        toDo.timeInMilliseconds
                                    )
                                }\n\n" +
                                getString(R.string.app_promotional_message, getSunnahAssistantAppLink(utmCampaign = "Share-To-Do"))
                    )
                    val chooserIntent = Intent.createChooser(
                        shareIntent,
                        getString(R.string.share_to_do)
                    )
                    startActivity(chooserIntent)
                }
            }
        }
    }

    private fun launchInAppBrowser(link: String, predefinedToDoId: Int? = null) {
        if (link.contains("market://details")) {
            val sendIntent = Intent()
            sendIntent.action = Intent.ACTION_VIEW
            sendIntent.data = Uri.parse(link)
            if (sendIntent.resolveActivity(packageManager) != null) {
                startActivity(sendIntent)
            }
        } else
            InAppBrowser(this, lifecycleScope).launchInAppBrowser(
                link,
                navController,
                predefinedToDoId = predefinedToDoId
            )
    }

    private fun openTemplateToDo(toDoId: Int) {

        lifecycleScope.launch(Dispatchers.IO) {
            val templateToDos = mViewModel.getTemplateToDos()
            val template = templateToDos[toDoId] ?: return@launch

            val toDo = mViewModel.getToDoById(template.second.id)

            val selected = toDo?.takeUnless { it.isAutomaticToDo } ?: template.second
            val isTemplate = (selected === template.second)

            withContext(Dispatchers.Main) {
                mViewModel.isToDoTemplate = isTemplate
                mViewModel.selectedToDo = selected

                if (navController.currentDestination?.id != R.id.toDoDetailsFragment) {
                    navController.navigate(R.id.toDoDetailsFragment)
                }
            }
        }

    }

    private fun getSettings() {
        CoroutineScope(Dispatchers.IO).launch {
            val settings = mViewModel.getAppSettingsValue()
            var numberOfLaunches = settings?.numberOfLaunches
            if (numberOfLaunches != null) {
                numberOfLaunches++
                settings?.numberOfLaunches = numberOfLaunches
                settings?.let { mViewModel.updateSettings(it) }

            }

            withContext(Dispatchers.Main) {
                if (settings != null) {
                    if (!settings.language.matches(Locale.getDefault().language.toRegex())) {
                        mViewModel.localeUpdate()
                    }
                    applySettings(settings)
                }
            }
        }
    }

    private fun applySettings(settings: AppSettings) {
        if (!settings.isFirstLaunch) {
            // A restored backup brings its own choice, which Firebase does not know about yet
            firebaseAnalytics.setAnalyticsCollectionEnabled(settings.shareAnonymousUsageData)
        }

        when (settings.themeMode) {
            AppSettings.THEME_MODE_LIGHT -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }

            AppSettings.THEME_MODE_DARK -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            }

            AppSettings.THEME_MODE_FOLLOW_SYSTEM -> {
                if (Build.VERSION.SDK_INT > Build.VERSION_CODES.P) {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
                } else {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
                }
            }

            else -> {
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            }
        }

        if (settings.numberOfLaunches > 0 && settings.numberOfLaunches % 3 == 0) {
            val appUpdateManager = AppUpdateManagerFactory.create(this)

            // Returns an intent object that you use to check for an update.
            val appUpdateInfoTask = appUpdateManager.appUpdateInfo

            // Checks that the platform will allow the specified type of update.
            appUpdateInfoTask.addOnSuccessListener { appUpdateInfo ->
                if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE
                    && appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
                ) {
                    // Request the update.
                    appUpdateManager.startUpdateFlowForResult(
                        appUpdateInfo,
                        AppUpdateType.FLEXIBLE,
                        this,
                        REQUESTCODEFORUPDATE
                    )

                }
            }

            appUpdateManager.registerListener { state ->
                if (state.installStatus() == InstallStatus.DOWNLOADED) {
                    // After the update is downloaded, show a notification
                    // and request user confirmation to restart the app.
                    showUpdateDownloadedSnackbar { appUpdateManager.completeUpdate() }
                }
            }

        } else if (settings.numberOfLaunches > 0 && settings.numberOfLaunches % 5 == 0) {
            val random = Random(System.currentTimeMillis()).nextInt(1, 5)
            val fragment = getActiveFragment()

            if (fragment is TodayFragment && fragment !is CalendarFragment) {
                when (random) {
                    1 -> {
                        if (!SUPPORTED_LOCALES.contains(Locale.getDefault().language))
                            showHelpTranslateBanner(fragment)
                        else
                            showShareAppBanner(fragment)
                    }
                    2 -> {
                        showSendFeedbackBanner(fragment)
                    }
                    3 -> {
                        showShareAppBanner(fragment)
                    }
                    4 -> {
                        val manager = ReviewManagerFactory.create(this)
                        val request = manager.requestReviewFlow()
                        request.addOnCompleteListener { task ->
                            if (task.isSuccessful) {
                                // We got the ReviewInfo object
                                val reviewInfo = task.result
                                manager.launchReviewFlow(activity, reviewInfo)

                            }
                        }
                    }
                }
            }
        }
    }

    private fun getActiveFragment(): Fragment? {
        //Work-around to get the active fragment
        val navHostFragment: Fragment? = supportFragmentManager
            .findFragmentById(R.id.myNavHostFragment)
        return navHostFragment?.childFragmentManager?.fragments?.firstOrNull()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            REQUEST_NOTIFICATION_PERMISSION_CODE -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    val activeFragment = getActiveFragment()
                    if (activeFragment is TodayFragment) {
                        activeFragment.dismissAppBanner()
                    }
                    showAlarmPermissionDialogIfNeeded()
                }
            }
        }
    }

    /** Starts over, because open screens keep reading the old database after a restore. */
    fun restartAfterRestore() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra(EXTRA_IS_DATA_RESTORED, true)
        )
    }

    /** Opening the app from the recent apps list later repeats the same intent, so that is ignored. */
    private fun showRestoredDataIfNeeded() {
        val isFromHistory = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (isFromHistory || !intent.getBooleanExtra(EXTRA_IS_DATA_RESTORED, false)) return
        navController.navigate(
            R.id.backupRestoreFragment,
            bundleOf(BackupRestoreFragment.ARG_IS_DATA_RESTORED to true)
        )
    }

    private fun showAlarmPermissionDialogIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = getSystemService(ALARM_SERVICE) as AlarmManager
            if (!alarmManager.canScheduleExactAlarms()) {
                showAlarmPermissionDialog = true
            }
        }
    }

    private fun openAlarmPermissionSettings() {
        showAlarmPermissionDialog = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            startActivity(
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, "package:$packageName".toUri())
            )
        }
    }

    private fun navigateUp(): Boolean {
        if (getActiveFragment() is ToDoDetailsFragment) {
            mViewModel.isToDoTemplate = false
        }
        return navController.navigateUp()
    }

    // Checks that the in app update is not stalled during 'onResume()'.
    override fun onResume() {
        super.onResume()
        // Creates instance of the manager.
        val appUpdateManager = AppUpdateManagerFactory.create(this)
        appUpdateManager
            .appUpdateInfo
            .addOnSuccessListener { appUpdateInfo ->
                // If the update is downloaded but not installed,
                // notify the user to complete the update.
                if (appUpdateInfo.installStatus() == InstallStatus.DOWNLOADED) {
                    showUpdateDownloadedSnackbar { appUpdateManager.completeUpdate() }
                }
            }
    }

    override fun onPause() {
        super.onPause()

        //Start service to apply any changes done on scheduling notifications
        mViewModel.refreshScheduledReminders()
    }

    /** For a message that must stay when the screen that shows it closes. */
    fun showSnackbar(message: String, actionLabel: String, onAction: () -> Unit) {
        lifecycleScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(message, actionLabel, SnackbarDuration.Long)
            if (result == SnackbarResult.ActionPerformed) onAction()
        }
    }

    private fun showUpdateDownloadedSnackbar(onRestart: () -> Unit) {
        // onResume() asks again every time; one snackbar is enough.
        if (snackbarHostState.currentSnackbarData != null) return
        lifecycleScope.launch {
            val result = snackbarHostState.showSnackbar(
                message = getString(R.string.update_downloaded),
                actionLabel = getString(R.string.restart),
                duration = SnackbarDuration.Indefinite
            )
            if (result == SnackbarResult.ActionPerformed) onRestart()
        }
    }
}
