package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.text.HtmlCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.paging.compose.collectAsLazyPagingItems
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.DailyHadith
import com.thesunnahrevival.sunnahassistant.data.repositories.DailyHadithRepository
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.NOTIFICATION_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_DAILY_HADITH_ID
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink
import com.thesunnahrevival.sunnahassistant.viewmodels.DailyHadithViewModel
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.ScreenBars
import com.thesunnahrevival.sunnahassistant.views.shell.TopBarAction
import com.thesunnahrevival.sunnahassistant.views.shell.OverflowItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DailyHadithFragment : SunnahAssistantFragment() {

    private lateinit var mViewModel: DailyHadithViewModel
    private var getCurrentHadith: (() -> DailyHadith?)? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var notice by mutableStateOf<DailyHadithNotice?>(null)

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)

        val notificationId = arguments?.getInt(NOTIFICATION_ID, -1) ?: -1
        if (notificationId != -1) {
            val notificationManager =
                requireContext().getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(notificationId)
        }

        mViewModel = ViewModelProvider(this)[DailyHadithViewModel::class.java]

        fetchDailyHadith()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    val hadithItems = mViewModel.dailyHadithFlow.collectAsLazyPagingItems()
                    val pagerState = rememberPagerState(pageCount = { hadithItems.itemCount })
                    val fetchingStatus by mViewModel.dailyHadithFetchingStatus.observeAsState(null)
                    val isLoading = fetchingStatus == DailyHadithRepository.DailyHadithFetchingStatus.LOADING
                    val showHijriDate = mainActivityViewModel.settingsValue?.isDisplayHijriDate ?: true

                    DisposableEffect(hadithItems, pagerState) {
                        getCurrentHadith = {
                            if (hadithItems.itemCount > 0 && pagerState.currentPage < hadithItems.itemCount) {
                                hadithItems.peek(pagerState.currentPage)
                            } else null
                        }
                        onDispose {
                            getCurrentHadith = null
                        }
                    }

                    LaunchedEffect(fetchingStatus) {
                        when (fetchingStatus) {
                            DailyHadithRepository.DailyHadithFetchingStatus.FAILED -> {
                                notice = DailyHadithNotice.FETCH_FAILED
                            }
                            DailyHadithRepository.DailyHadithFetchingStatus.SUCCESSFUL -> {
                                notice = null
                                unregisterNetworkCallback()
                            }
                            else -> Unit
                        }
                    }

                    DailyHadithScreen(
                        hadithItems = hadithItems,
                        pagerState = pagerState,
                        showHijriDate = showHijriDate,
                        isLoading = isLoading,
                        notice = notice,
                        onNoticeAction = ::onNoticeAction
                    )
                }
            }
        }
    }

    override fun createScreenBars(default: ScreenBars) = default.copy(
        actions = listOf(TopBarAction(R.string.share, R.drawable.ic_share, ::shareCurrentHadith)),
        overflowItems = listOf(OverflowItem(R.string.set_reminder, ::openDailyHadithReminder))
    )

    private fun fetchDailyHadith() {
        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                mViewModel.fetchDailyHadith()
            }

            override fun onLost(network: Network) {
                activity?.runOnUiThread { notice = DailyHadithNotice.OFFLINE }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val connectivityManager =
                requireActivity().getSystemService(ConnectivityManager::class.java)
            networkCallback?.let { connectivityManager.registerDefaultNetworkCallback(it) }
        }

        if (mainActivityViewModel.isDeviceOffline) {
            notice = DailyHadithNotice.OFFLINE
        } else {
            mViewModel.fetchDailyHadith()
        }
    }

    private fun unregisterNetworkCallback() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && networkCallback != null) {
            try {
                val connectivityManager =
                    context?.getSystemService(ConnectivityManager::class.java)
                networkCallback?.let { connectivityManager?.unregisterNetworkCallback(it) }
            } catch (_: Exception) {
            } finally {
                networkCallback = null
            }
        }
    }

    private fun onNoticeAction(shownNotice: DailyHadithNotice) {
        notice = null
        if (shownNotice == DailyHadithNotice.FETCH_FAILED) mViewModel.fetchDailyHadith()
    }

    private fun shareCurrentHadith() {
        val currentVisibleHadith = getCurrentHadith?.invoke() ?: return
        val title = currentVisibleHadith.title ?: ""
        val content = currentVisibleHadith.content ?: ""

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                HtmlCompat.fromHtml(
                    "$title \n\n$content\n\n${getSunnahAssistantAppLink(utmCampaign = "Daily-Hadith")}",
                    HtmlCompat.FROM_HTML_MODE_LEGACY
                ).toString()
            )
        }
        startActivity(
            Intent.createChooser(
                intent,
                getString(R.string.share_app)
            )
        )
    }

    private fun openDailyHadithReminder() {
        viewLifecycleOwner.lifecycleScope.launch {
            val (selected, isTemplate) = withContext(Dispatchers.IO) {
                val template = mainActivityViewModel.getTemplateToDos()[READING_DAILY_HADITH_ID]
                    ?: return@withContext null
                val existingToDo = mainActivityViewModel.getToDoById(template.second.id)
                val toDo = existingToDo?.takeUnless { it.isAutomaticToDo } ?: template.second
                toDo to (toDo === template.second)
            } ?: return@launch

            if (!isAdded) return@launch
            mainActivityViewModel.isToDoTemplate = isTemplate
            mainActivityViewModel.selectedToDo = selected
            val navController = findNavController()
            if (navController.currentDestination?.id != R.id.toDoDetailsFragment) {
                navController.navigate(R.id.toDoDetailsFragment)
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        unregisterNetworkCallback()
        notice = null
    }
}