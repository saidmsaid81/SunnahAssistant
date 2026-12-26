package com.thesunnahrevival.sunnahassistant.views.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.views.SunnahAssistantFragment
import com.thesunnahrevival.sunnahassistant.views.dialogs.AddCategoryDialog
import java.util.TreeSet

class CustomizeCategoriesFragment : SunnahAssistantFragment() {

    private val deletedCategories = arrayListOf<String>()
    private var snackbarEvent by mutableStateOf<CategorySnackbarEvent?>(null)
    private var nextSnackbarId = 1L

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        super.onCreateView(inflater, container, savedInstanceState)

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings by mainActivityViewModel.getSettings().observeAsState()
                var isAddingCategory by rememberSaveable { mutableStateOf(false) }
                LaunchedEffect(settings) {
                    if (settings != null) {
                        mainActivityViewModel.settingsValue = settings
                    }
                }

                SunnahAssistantTheme {
                    CustomizeCategoriesScreen(
                        uiState = CustomizeCategoriesUiState(
                            categories = settings?.categories?.toList().orEmpty(),
                            snackbarEvent = snackbarEvent
                        ),
                        onAddCategoryClick = { isAddingCategory = true },
                        onDeleteCategoryClick = { category ->
                            deleteToDoCategory(category)
                        },
                        onUndoDeleteCategory = { category ->
                            undoDeleteCategory(category)
                        },
                        onSnackbarConsumed = { consumedId ->
                            if (snackbarEvent?.id == consumedId) {
                                snackbarEvent = null
                            }
                        }
                    )
                    if (isAddingCategory) {
                        AddCategoryDialog(
                            onSave = { name ->
                                isAddingCategory = false
                                mainActivityViewModel.addCategory(name)
                            },
                            onDismiss = { isAddingCategory = false }
                        )
                    }
                }
            }
        }
    }

    private fun deleteToDoCategory(category: String) {
        val defaultCategories = resources.getStringArray(R.array.categories)
        val uncategorized = defaultCategories[0]
        val prayer = defaultCategories[2]
        val canDelete = category != uncategorized && category != prayer

        if (canDelete) {
            val currentSettings = mainActivityViewModel.settingsValue ?: return
            val updatedCategories = TreeSet(currentSettings.categories ?: emptySet())
            updatedCategories.remove(category)
            deletedCategories.add(category)

            val updatedSettings = currentSettings.copy(categories = updatedCategories)
            mainActivityViewModel.settingsValue = updatedSettings
            mainActivityViewModel.updateSettings(updatedSettings)

            snackbarEvent = CategorySnackbarEvent(
                id = nextSnackbarId++,
                message = getString(R.string.confirm_delete_category, category),
                undoLabel = getString(R.string.undo_delete),
                deletedCategory = category
            )
        } else {
            snackbarEvent = CategorySnackbarEvent(
                id = nextSnackbarId++,
                message = getString(R.string.category_cannot_be_deleted, category)
            )
        }
    }

    private fun undoDeleteCategory(category: String) {
        val currentSettings = mainActivityViewModel.settingsValue ?: return
        val updatedCategories = TreeSet(currentSettings.categories ?: emptySet())
        updatedCategories.add(category)
        deletedCategories.remove(category)

        val updatedSettings = currentSettings.copy(categories = updatedCategories)
        mainActivityViewModel.settingsValue = updatedSettings
        mainActivityViewModel.updateSettings(updatedSettings)
    }

    override fun onPause() {
        super.onPause()
        mainActivityViewModel.updatedDeletedCategories(deletedCategories)
    }
}