package com.thesunnahrevival.sunnahassistant.views.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.fragment.app.viewModels
import com.thesunnahrevival.sunnahassistant.viewmodels.BackupRestoreViewModel
import com.thesunnahrevival.sunnahassistant.views.MainActivity
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment

class BackupRestoreFragment : SunnahAssistantFragment() {

    private val viewModel by viewModels<BackupRestoreViewModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ) = createRouteView {
        BackupRestoreRoute(
            mainViewModel = mainActivityViewModel,
            viewModel = viewModel,
            onRestoreFinished = { (activity as? MainActivity)?.restartAfterRestore() }
        )
    }
}
