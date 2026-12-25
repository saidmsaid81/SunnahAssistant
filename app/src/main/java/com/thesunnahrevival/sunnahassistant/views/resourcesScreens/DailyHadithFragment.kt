package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.core.text.HtmlCompat
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.paging.compose.collectAsLazyPagingItems
import com.google.android.material.snackbar.Snackbar
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.DailyHadith
import com.thesunnahrevival.sunnahassistant.data.repositories.DailyHadithRepository
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.NOTIFICATION_ID
import com.thesunnahrevival.sunnahassistant.utilities.READING_DAILY_HADITH_ID
import com.thesunnahrevival.sunnahassistant.utilities.getSunnahAssistantAppLink
import com.thesunnahrevival.sunnahassistant.viewmodels.DailyHadithViewModel
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DailyHadithFragment : SunnahAssistantFragment(), MenuProvider {

    private lateinit var mViewModel: DailyHadithViewModel
    private var getCurrentHadith: (() -> DailyHadith?)? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var networkUnavailableSnackbar: Snackbar? = null
    private var composeRootView: View? = null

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

        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(this, viewLifecycleOwner, Lifecycle.State.STARTED)

        mViewModel = ViewModelProvider(this)[DailyHadithViewModel::class.java]

        fetchDailyHadith()

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            composeRootView = this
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
                                showAnErrorOccurredSnackbar()
                            }
                            DailyHadithRepository.DailyHadithFetchingStatus.SUCCESSFUL -> {
                                networkUnavailableSnackbar?.dismiss()
                                unregisterNetworkCallback()
                            }
                            else -> Unit
                        }
                    }

                    DailyHadithScreen(
                        hadithItems = hadithItems,
                        pagerState = pagerState,
                        showHijriDate = showHijriDate,
                        isLoading = isLoading
                    )
                }
            }
        }
    }

    override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
        menuInflater.inflate(R.menu.daily_hadith_menu, menu)
    }

    private fun fetchDailyHadith() {
        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                mViewModel.fetchDailyHadith()
            }

            override fun onLost(network: Network) {
                activity?.runOnUiThread {
                    showNetworkUnavailableSnackbar()
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val connectivityManager =
                requireActivity().getSystemService(ConnectivityManager::class.java)
            networkCallback?.let { connectivityManager.registerDefaultNetworkCallback(it) }
        }

        if (mainActivityViewModel.isDeviceOffline) {
            showNetworkUnavailableSnackbar()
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

    private fun showNetworkUnavailableSnackbar() {
        val root = composeRootView ?: return
        if (networkUnavailableSnackbar == null) {
            networkUnavailableSnackbar = Snackbar.make(
                root,
                getString(R.string.showing_cached_data_because_device_is_offline),
                Snackbar.LENGTH_INDEFINITE
            ).apply {
                view.setBackgroundColor(
                    ContextCompat.getColor(
                        requireContext(),
                        R.color.fabColor
                    )
                )
                setAction(R.string.ok) {
                    dismiss()
                }
                setActionTextColor(
                    ContextCompat.getColor(
                        requireContext(),
                        android.R.color.black
                    )
                )
            }
        }
        networkUnavailableSnackbar?.show()
    }

    private fun showAnErrorOccurredSnackbar() {
        val root = composeRootView ?: return
        Snackbar.make(
            root,
            getString(R.string.an_error_occurred_while_fetching_hadith),
            Snackbar.LENGTH_INDEFINITE
        ).apply {
            view.setBackgroundColor(
                ContextCompat.getColor(
                    requireContext(),
                    R.color.fabColor
                )
            )
            setAction(getString(R.string.try_again)) {
                mViewModel.fetchDailyHadith()
                dismiss()
            }
            setActionTextColor(
                ContextCompat.getColor(
                    requireContext(),
                    android.R.color.black
                )
            )
            show()
        }
    }

    override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
        when (menuItem.itemId) {
            R.id.set_reminder -> {
                openDailyHadithReminder()
                return true
            }
            R.id.share_hadith -> {
                shareCurrentHadith()
                return true
            }
        }
        return false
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
        networkUnavailableSnackbar?.dismiss()
        networkUnavailableSnackbar = null
        composeRootView = null
    }
}