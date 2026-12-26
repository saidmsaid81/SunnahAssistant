package com.thesunnahrevival.sunnahassistant.views.toDoDetails

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.fragment.findNavController
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AppDestination
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoDetailsViewModel
import com.thesunnahrevival.sunnahassistant.views.MainActivity
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.shell.open
import com.thesunnahrevival.sunnahassistant.views.shell.openWebView

class ToDoDetailsFragment : SunnahAssistantFragment() {

    private val viewModel by viewModels<ToDoDetailsViewModel> {
        viewModelFactory {
            initializer {
                ToDoDetailsViewModel(
                    savedState = createSavedStateHandle(),
                    selectedToDo = mainActivityViewModel.selectedToDo,
                    isTemplate = mainActivityViewModel.isToDoTemplate,
                    selectedDate = mainActivityViewModel.selectedToDoDate
                )
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        val detailsViewModel = viewModel // Created now, while the selection is still for this screen.
        return createRouteView {
            ToDoDetailsRoute(
                mainViewModel = mainActivityViewModel,
                viewModel = detailsViewModel,
                onTopBarChange = ::updateTopBar,
                onOpenPrayerTimeSettings = {
                    findNavController().open(AppDestination.PRAYER_TIME_SETTINGS)
                },
                onOpenWebView = { link, toDoId -> findNavController().openWebView(link, toDoId) },
                onRequestNotificationPermission = {
                    (activity as? MainActivity)?.requestNotificationPermission()
                },
                onPrayerAlertsDisabled = {
                    findNavController().popBackStack(R.id.todayFragment, false)
                },
                onClose = { findNavController().navigateUp() }
            )
        }
    }
}
