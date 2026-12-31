package com.thesunnahrevival.sunnahassistant.views

import android.Manifest
import android.app.ActivityManager
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.material.SnackbarDuration
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import androidx.navigation.compose.rememberNavController
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.review.ReviewManagerFactory
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.di.injectedViewModels
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.EXTRA_IS_DATA_RESTORED
import com.thesunnahrevival.sunnahassistant.utilities.InAppBrowser
import com.thesunnahrevival.sunnahassistant.utilities.LINK
import com.thesunnahrevival.sunnahassistant.utilities.NotificationTarget
import com.thesunnahrevival.sunnahassistant.utilities.PREDEFINED_TO_DO_ID
import com.thesunnahrevival.sunnahassistant.utilities.REQUESTCODEFORUPDATE
import com.thesunnahrevival.sunnahassistant.utilities.SHARE
import com.thesunnahrevival.sunnahassistant.utilities.SUPPORTED_LOCALES
import com.thesunnahrevival.sunnahassistant.utilities.TO_DO_ID
import com.thesunnahrevival.sunnahassistant.utilities.areNotificationsAllowed
import com.thesunnahrevival.sunnahassistant.utilities.format
import com.thesunnahrevival.sunnahassistant.utilities.formatTimeInMilliseconds
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink
import com.thesunnahrevival.sunnahassistant.utilities.today
import com.thesunnahrevival.sunnahassistant.utilities.withArabicDigits
import com.thesunnahrevival.sunnahassistant.viewmodels.AppBannerType
import com.thesunnahrevival.sunnahassistant.viewmodels.AppViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoListViewModel
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantAlertDialog
import com.thesunnahrevival.sunnahassistant.views.navigation.AppActions
import com.thesunnahrevival.sunnahassistant.views.navigation.AppNavHost
import com.thesunnahrevival.sunnahassistant.views.navigation.AppState
import com.thesunnahrevival.sunnahassistant.views.navigation.LogScreenViews
import com.thesunnahrevival.sunnahassistant.views.navigation.Screen
import com.thesunnahrevival.sunnahassistant.views.navigation.currentScreen
import com.thesunnahrevival.sunnahassistant.views.navigation.openFromNotification
import com.thesunnahrevival.sunnahassistant.views.navigation.openRestoredBackup
import com.thesunnahrevival.sunnahassistant.views.navigation.openWebView
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.core.parameter.parametersOf
import java.util.Locale
import kotlin.random.Random

class MainActivity : AppCompatActivity(), AppActions {

    private val appViewModel by injectedViewModels<AppViewModel>()
    private val toDoListViewModel by injectedViewModels<ToDoListViewModel> {
        parametersOf(appViewModel.toDoSession)
    }
    private val snackbarHostState = SnackbarHostState()
    private var showAlarmPermissionDialog by mutableStateOf(false)

    /** What the app was opened with, until it has been handled. */
    private var pendingIntent by mutableStateOf<Intent?>(null)
    private var isSupportRequestDue by mutableStateOf(false)
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            if (isGranted) {
                appViewModel.dismissBanner()
                showAlarmPermissionDialogIfNeeded()
            }
        }

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.withArabicDigits())

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null && isSecondCopy()) {
            finish()
            return
        }
        restoreState(savedInstanceState)
        setContentView(createShellView())

        getSettings(isNewLaunch = savedInstanceState == null)
        appViewModel.refreshReminders()
        restartOnceDataIsRestored()
        confirmSnoozedNotifications()
    }

    /**
     * The icon, a widget or a reminder opened the app while a browser tab was above it. Android can
     * then put a new copy on top; closing it shows what was open.
     */
    private fun isSecondCopy(): Boolean {
        if (isTaskRoot || !intent.hasCategory(Intent.CATEGORY_LAUNCHER)) return false
        val activityManager = getSystemService(ACTIVITY_SERVICE) as ActivityManager
        // The browser tab can also be all that is left of the task.
        return activityManager.appTasks.map { it.taskInfo }
            .any { it.id == taskId && it.baseActivity == componentName }
    }

    /** Opening the app from the recent apps list repeats its intent, which must not count again. */
    private fun restoreState(savedInstanceState: Bundle?) {
        val isIntentHandled = savedInstanceState?.getBoolean(STATE_IS_INTENT_HANDLED)
            ?: (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0)
        if (!isIntentHandled) pendingIntent = intent
        showAlarmPermissionDialog =
            savedInstanceState?.getBoolean(STATE_SHOW_ALARM_PERMISSION_DIALOG) == true
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_IS_INTENT_HANDLED, pendingIntent == null)
        outState.putBoolean(STATE_SHOW_ALARM_PERMISSION_DIALOG, showAlarmPermissionDialog)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingIntent = intent
    }

    private fun createShellView() = ComposeView(this).apply {
        ViewCompat.setOnApplyWindowInsetsListener(this) { _, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            appViewModel.setSystemBarHeights(insets.top, insets.bottom)
            windowInsets
        }
        setContent {
            val navController = rememberNavController()
            SunnahAssistantTheme {
                androidx.compose.runtime.CompositionLocalProvider(
                    com.thesunnahrevival.sunnahassistant.views.utilities.LocalScreenTracker provides
                        appViewModel::onScreenOpened
                ) {
                    // Before the screens, so that Today does not count as seen when another one opens.
                    LaunchRequests(navController)
                    val app = remember(navController) {
                        AppState(
                            navController = navController,
                            appViewModel = appViewModel,
                            toDoListViewModel = toDoListViewModel,
                            snackbarHostState = snackbarHostState,
                            actions = this@MainActivity
                        )
                    }
                    AppNavHost(app)
                    LogScreenViews(app)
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
    }

    /** Does what the activity was asked for before its screens existed. */
    @Composable
    private fun LaunchRequests(navController: NavController) {
        LaunchedEffect(pendingIntent) {
            val intent = pendingIntent ?: return@LaunchedEffect
            handleIntent(intent, navController)
            // Another one can have come in while this one was reading from the database.
            if (pendingIntent === intent) pendingIntent = null
        }
        LaunchedEffect(isSupportRequestDue) {
            if (isSupportRequestDue && navController.currentScreen == Screen.TODAY) askForSupport()
            isSupportRequestDue = false
        }
    }

    private suspend fun handleIntent(intent: Intent, navController: NavController) {
        val target = NotificationTarget.of(intent)
        val link = intent.getStringExtra(LINK)
        val predefinedToDoId = intent.getIntExtra(PREDEFINED_TO_DO_ID, 0).takeIf { it != 0 }
        when {
            target != null -> navController.openFromNotification(target, intent)
            intent.action == SHARE -> shareToDo(intent.getIntExtra(TO_DO_ID, 0))
            link != null -> launchInAppBrowser(link, predefinedToDoId, navController)
            predefinedToDoId != null -> openTemplateToDo(predefinedToDoId, navController)
            intent.getBooleanExtra(EXTRA_IS_DATA_RESTORED, false) -> {
                navController.openRestoredBackup()
                // The backup can come from another phone, where the permissions were given.
                if (appViewModel.hasReminders()) requestNotificationPermission()
            }
        }
    }

    override fun exit() = finish()

    private suspend fun shareToDo(toDoId: Int) {
        Toast.makeText(this, R.string.launching_share_menu_please_wait, Toast.LENGTH_SHORT).show()
        val toDo = appViewModel.getToDo(toDoId) ?: return
        val now = today()
        val time = formatTimeInMilliseconds(applicationContext, toDo.timeInMilliseconds)
        val appLink = getSunnahAssistantAppLink(utmCampaign = "Share-To-Do")
        val text = "${getString(R.string.to_do)}: ${toDo.name}\n" +
            "${getString(R.string.to_do_category)}: ${toDo.category}\n" +
            "${getString(R.string.date)}: ${now.format("d MMMM, yyyy")}\n" +
            "${getString(R.string.time_label)}: $time\n\n" +
            getString(R.string.app_promotional_message, appLink)
        val shareIntent = Intent(Intent.ACTION_SEND)
            .setType("text/plain")
            .putExtra(Intent.EXTRA_TEXT, text)
        startActivity(Intent.createChooser(shareIntent, getString(R.string.share_to_do)))
    }

    private fun launchInAppBrowser(
        link: String,
        predefinedToDoId: Int?,
        navController: NavController
    ) {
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
                navController::openWebView,
                predefinedToDoId = predefinedToDoId
            )
    }

    private suspend fun openTemplateToDo(toDoId: Int, navController: NavController) {
        if (navController.currentScreen == Screen.TO_DO_DETAILS) return
        if (appViewModel.toDoSession.selectToDoFromTemplate(toDoId)) {
            navController.navigate(Screen.TO_DO_DETAILS.route())
        }
    }

    /** Rotation and a theme or language change also create the activity, but are not a launch. */
    private fun getSettings(isNewLaunch: Boolean) {
        val isDataRestored = pendingIntent?.getBooleanExtra(EXTRA_IS_DATA_RESTORED, false) == true
        lifecycleScope.launch {
            val settings = appViewModel.onAppOpened(isNewLaunch, isDataRestored) ?: return@launch
            applyThemeMode(settings.themeMode)
            if (isNewLaunch) askOccasionally(settings.numberOfLaunches)
        }
    }

    /** Here, because the snooze options have closed by then. */
    private fun confirmSnoozedNotifications() {
        lifecycleScope.launch {
            appViewModel.snoozedNotifications.collect {
                Toast.makeText(
                    this@MainActivity,
                    R.string.notification_successfully_snoozed,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun restartOnceDataIsRestored() {
        lifecycleScope.launch {
            // Android does not let the app start an activity from the background.
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                appViewModel.isDataRestored.first { isRestored -> isRestored }
                restartAfterRestore()
            }
        }
    }

    /** Offers an app update or asks for support, on some launches. */
    private fun askOccasionally(numberOfLaunches: Int) {
        if (numberOfLaunches > 0 && numberOfLaunches % 3 == 0) {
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

        } else if (numberOfLaunches > 0 && numberOfLaunches % 5 == 0) {
            isSupportRequestDue = true
        }
    }

    private suspend fun askForSupport() {
        if (appViewModel.isFeedbackQuestionDue()) return
        when (Random.nextInt(1, 4)) {
            1 -> appViewModel.showBanner(
                if (Locale.getDefault().language in SUPPORTED_LOCALES) {
                    AppBannerType.SHARE_APP
                } else {
                    AppBannerType.HELP_TRANSLATE
                }
            )
            2 -> appViewModel.showBanner(AppBannerType.SHARE_APP)
            3 -> requestReview()
        }
    }

    private fun requestReview() {
        val manager = ReviewManagerFactory.create(this)
        manager.requestReviewFlow().addOnCompleteListener { task ->
            if (task.isSuccessful) manager.launchReviewFlow(this, task.result)
        }
    }

    override fun requestNotificationPermission() {
        if (areNotificationsAllowed(this)) {
            showAlarmPermissionDialogIfNeeded()
            return
        }
        appViewModel.onNotificationPermissionRequested()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /** Starts over, because open screens keep reading the old database after a restore. */
    private suspend fun restartAfterRestore() {
        appViewModel.onRestartedAfterRestore()
        startActivity(
            Intent(this, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra(EXTRA_IS_DATA_RESTORED, true)
        )
    }

    override fun showAlarmPermissionDialogIfNeeded() {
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
        appViewModel.refreshReminders()
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) appViewModel.onAppLeft()
    }

    override fun showSnackbar(message: String, actionLabel: String, onAction: () -> Unit) {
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

    private companion object {
        const val STATE_IS_INTENT_HANDLED = "is_intent_handled"
        const val STATE_SHOW_ALARM_PERMISSION_DIALOG = "show_alarm_permission_dialog"
    }
}
