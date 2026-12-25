package com.thesunnahrevival.sunnahassistant.views.dialogs

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModelProvider
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import java.util.TreeSet

class AddCategoryDialogFragment : DialogFragment() {
    private lateinit var mViewModel: SunnahAssistantViewModel

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        dialog?.window?.apply {
            setBackgroundDrawableResource(android.R.color.transparent)
            requestFeature(Window.FEATURE_NO_TITLE)
        }

        mViewModel = ViewModelProvider(requireActivity())[SunnahAssistantViewModel::class.java]

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                SunnahAssistantTheme {
                    var categoryName by rememberSaveable { mutableStateOf("") }
                    var errorMessage by rememberSaveable { mutableStateOf<String?>(null) }

                    AddCategoryDialog(
                        categoryName = categoryName,
                        errorMessage = errorMessage,
                        onCategoryNameChange = {
                            categoryName = it
                            if (!errorMessage.isNullOrBlank()) {
                                errorMessage = null
                            }
                        },
                        onSave = {
                            if (categoryName.isBlank()) {
                                errorMessage = getString(R.string.category_cannot_be_blank)
                                return@AddCategoryDialog
                            }
                            val settingsValue = mViewModel.settingsValue
                            if (settingsValue != null) {
                                val trimmed = categoryName.trim()
                                val updatedCategories = TreeSet(settingsValue.categories ?: emptySet()).apply {
                                    add(trimmed)
                                }
                                val updatedSettings = settingsValue.copy(categories = updatedCategories)
                                mViewModel.settingsValue = updatedSettings
                                mViewModel.updateSettings(updatedSettings)
                                category.value = trimmed
                                dismiss()
                            }
                        },
                        onCancel = { dismiss() }
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    companion object {
        var category = MutableLiveData<String>()
    }
}