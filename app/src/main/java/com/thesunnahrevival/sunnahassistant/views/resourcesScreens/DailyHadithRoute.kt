package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.getSystemService
import androidx.core.text.HtmlCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.DailyHadith
import com.thesunnahrevival.sunnahassistant.data.repositories.DailyHadithRepository.DailyHadithFetchingStatus
import com.thesunnahrevival.sunnahassistant.utilities.READING_DAILY_HADITH_ID
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink
import com.thesunnahrevival.sunnahassistant.viewmodels.DailyHadithViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SettingsViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.shell.OverflowItem
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarAction
import com.thesunnahrevival.sunnahassistant.views.utilities.CancelNotificationEffect
import kotlinx.coroutines.launch

/** [notificationId] is the notification that opened the screen, if any. */
@Composable
fun DailyHadithRoute(
    mainViewModel: SunnahAssistantViewModel,
    settingsViewModel: SettingsViewModel,
    viewModel: DailyHadithViewModel,
    notificationId: Int?,
    onTopBarChange: (actions: List<TopBarAction>, overflowItems: List<OverflowItem>) -> Unit,
    onOpenToDoDetails: () -> Unit
) {
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val isFetching by viewModel.isFetching.collectAsState()
    val hadithItems = viewModel.dailyHadithFlow.collectAsLazyPagingItems()
    val pagerState = rememberPagerState(pageCount = { hadithItems.itemCount })
    var notice by remember { mutableStateOf<DailyHadithNotice?>(null) }
    var isFetched by remember { mutableStateOf(false) }

    CancelNotificationEffect(notificationId)
    DailyHadithTopBar(mainViewModel, hadithItems, pagerState, onTopBarChange, onOpenToDoDetails)

    LaunchedEffect(viewModel) {
        if (mainViewModel.isDeviceOffline) {
            notice = DailyHadithNotice.OFFLINE
        } else {
            viewModel.fetchDailyHadith()
        }
        viewModel.fetchResults.collect { result ->
            if (result == DailyHadithFetchingStatus.SUCCESSFUL) {
                notice = null
                isFetched = true
            } else if (!isFetched) {
                notice = DailyHadithNotice.FETCH_FAILED
            }
        }
    }
    if (!isFetched) {
        NetworkEffect(
            onAvailable = viewModel::fetchDailyHadith,
            onLost = { notice = DailyHadithNotice.OFFLINE }
        )
    }

    DailyHadithScreen(
        hadithItems = hadithItems,
        pagerState = pagerState,
        showHijriDate = settings?.isDisplayHijriDate ?: true,
        isLoading = isFetching,
        notice = notice,
        onNoticeAction = { shownNotice ->
            notice = null
            if (shownNotice == DailyHadithNotice.FETCH_FAILED) viewModel.fetchDailyHadith()
        }
    )
}

@Composable
private fun DailyHadithTopBar(
    mainViewModel: SunnahAssistantViewModel,
    hadithItems: LazyPagingItems<DailyHadith>,
    pagerState: PagerState,
    onTopBarChange: (actions: List<TopBarAction>, overflowItems: List<OverflowItem>) -> Unit,
    onOpenToDoDetails: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnTopBarChange by rememberUpdatedState(onTopBarChange)
    val currentOnOpenToDoDetails by rememberUpdatedState(onOpenToDoDetails)

    fun shareCurrentHadith() {
        val page = pagerState.currentPage
        if (page < hadithItems.itemCount) hadithItems.peek(page)?.let { shareHadith(context, it) }
    }

    fun openReminder() {
        scope.launch {
            if (mainViewModel.selectToDoFromTemplate(READING_DAILY_HADITH_ID)) {
                currentOnOpenToDoDetails()
            }
        }
    }

    LaunchedEffect(context, hadithItems, pagerState) {
        currentOnTopBarChange(
            listOf(TopBarAction(R.string.share, R.drawable.ic_share, ::shareCurrentHadith)),
            listOf(OverflowItem(R.string.set_reminder, ::openReminder))
        )
    }
}

/** Reports the current network too, not only changes. Does nothing before Android 7. */
@Composable
private fun NetworkEffect(onAvailable: () -> Unit, onLost: () -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return
    val context = LocalContext.current
    val currentOnAvailable by rememberUpdatedState(onAvailable)
    val currentOnLost by rememberUpdatedState(onLost)

    DisposableEffect(context) {
        val connectivityManager = context.getSystemService<ConnectivityManager>()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = currentOnAvailable()

            override fun onLost(network: Network) = currentOnLost()
        }
        connectivityManager?.registerDefaultNetworkCallback(callback)
        onDispose { connectivityManager?.unregisterNetworkCallback(callback) }
    }
}

private fun shareHadith(context: Context, hadith: DailyHadith) {
    val appLink = getSunnahAssistantAppLink(utmCampaign = "Daily-Hadith")
    val text = HtmlCompat.fromHtml(
        "${hadith.title} \n\n${hadith.content}\n\n$appLink",
        HtmlCompat.FROM_HTML_MODE_LEGACY
    ).toString()
    val intent = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_app)))
}
