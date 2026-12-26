package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.viewmodels.SunnahAssistantViewModel
import com.thesunnahrevival.sunnahassistant.views.dialogs.AddCategoryDialog
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberSettingsState
import java.util.TreeSet

@Composable
fun CustomizeCategoriesRoute(mainViewModel: SunnahAssistantViewModel) {
    val context = LocalContext.current
    val settings = rememberSettingsState(mainViewModel)
    val defaultCategories = stringArrayResource(R.array.categories)
    val deletedCategories = remember { mutableSetOf<String>() }
    var snackbarEvent by remember { mutableStateOf<CategorySnackbarEvent?>(null) }
    var nextSnackbarId by remember { mutableLongStateOf(1L) }
    var isAddingCategory by rememberSaveable { mutableStateOf(false) }

    // Until then Undo can bring a category back, so its to-dos are only moved when leaving.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        mainViewModel.updateDeletedCategories(deletedCategories.toList())
        deletedCategories.clear()
    }

    fun deleteCategory(category: String) {
        val isRequired = category == defaultCategories[0] || category == defaultCategories[2]
        snackbarEvent = if (isRequired) {
            CategorySnackbarEvent(
                id = nextSnackbarId++,
                message = context.getString(R.string.category_cannot_be_deleted, category)
            )
        } else {
            settings.update { it.copy(categories = TreeSet(it.categories.orEmpty()).apply { remove(category) }) }
                ?: return
            deletedCategories.add(category)
            CategorySnackbarEvent(
                id = nextSnackbarId++,
                message = context.getString(R.string.confirm_delete_category, category),
                undoLabel = context.getString(R.string.undo_delete),
                deletedCategory = category
            )
        }
    }

    CustomizeCategoriesScreen(
        uiState = CustomizeCategoriesUiState(
            categories = settings.value?.categories?.toList().orEmpty(),
            snackbarEvent = snackbarEvent
        ),
        onAddCategoryClick = { isAddingCategory = true },
        onDeleteCategoryClick = ::deleteCategory,
        onUndoDeleteCategory = { category ->
            deletedCategories.remove(category)
            mainViewModel.addCategory(category)
        },
        onSnackbarConsumed = { consumedId ->
            if (snackbarEvent?.id == consumedId) snackbarEvent = null
        }
    )
    if (isAddingCategory) {
        AddCategoryDialog(
            onSave = { name ->
                isAddingCategory = false
                deletedCategories.remove(name)
                mainViewModel.addCategory(name)
            },
            onDismiss = { isAddingCategory = false }
        )
    }
}
