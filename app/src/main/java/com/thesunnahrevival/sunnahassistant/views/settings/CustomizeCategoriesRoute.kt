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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.viewmodels.CategoriesViewModel
import com.thesunnahrevival.sunnahassistant.views.dialogs.AddCategoryDialog

@Composable
fun CustomizeCategoriesRoute(viewModel: CategoriesViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val defaultCategories = stringArrayResource(R.array.categories)
    var snackbarEvent by remember { mutableStateOf<CategorySnackbarEvent?>(null) }
    var nextSnackbarId by remember { mutableLongStateOf(1L) }
    var isAddingCategory by rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { viewModel.moveToDosOfDeletedCategories() }

    fun deleteCategory(category: String) {
        val isRequired = category == defaultCategories[0] || category == defaultCategories[2]
        snackbarEvent = if (isRequired) {
            CategorySnackbarEvent(
                id = nextSnackbarId++,
                message = context.getString(R.string.category_cannot_be_deleted, category)
            )
        } else {
            if (!viewModel.delete(category)) return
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
            categories = settings?.categories?.toList().orEmpty(),
            snackbarEvent = snackbarEvent
        ),
        onAddCategoryClick = { isAddingCategory = true },
        onDeleteCategoryClick = ::deleteCategory,
        onUndoDeleteCategory = viewModel::add,
        onSnackbarConsumed = { consumedId ->
            if (snackbarEvent?.id == consumedId) snackbarEvent = null
        }
    )
    if (isAddingCategory) {
        AddCategoryDialog(
            onSave = { name ->
                isAddingCategory = false
                viewModel.add(name)
            },
            onDismiss = { isAddingCategory = false }
        )
    }
}
