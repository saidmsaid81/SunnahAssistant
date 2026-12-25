package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.Divider
import androidx.compose.material.FloatingActionButton
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.SnackbarDuration
import androidx.compose.material.SnackbarResult
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

data class CategorySnackbarEvent(
    val id: Long,
    val message: String,
    val undoLabel: String? = null,
    val deletedCategory: String? = null
)

data class CustomizeCategoriesUiState(
    val categories: List<String> = emptyList(),
    val snackbarEvent: CategorySnackbarEvent? = null
)

@Composable
fun CustomizeCategoriesScreen(
    uiState: CustomizeCategoriesUiState,
    onAddCategoryClick: () -> Unit,
    onDeleteCategoryClick: (String) -> Unit,
    onUndoDeleteCategory: (String) -> Unit,
    onSnackbarConsumed: (Long) -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    val scaffoldState = rememberScaffoldState()

    val snackbarEvent = uiState.snackbarEvent
    LaunchedEffect(snackbarEvent?.id) {
        if (snackbarEvent != null) {
            scaffoldState.snackbarHostState.currentSnackbarData?.dismiss()
            val result = scaffoldState.snackbarHostState.showSnackbar(
                message = snackbarEvent.message,
                actionLabel = snackbarEvent.undoLabel,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed && snackbarEvent.deletedCategory != null) {
                onUndoDeleteCategory(snackbarEvent.deletedCategory)
            }
            onSnackbarConsumed(snackbarEvent.id)
        }
    }

    Scaffold(
        scaffoldState = scaffoldState,
        backgroundColor = extendedColors.screenBackground,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddCategoryClick,
                backgroundColor = MaterialTheme.colors.primary,
                contentColor = Color.White
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.add_new_category)
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            SettingsSectionHeader(
                title = stringResource(R.string.add_or_delete_categories),
                modifier = Modifier.padding(top = 16.dp)
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 88.dp)
            ) {
                itemsIndexed(
                    items = uiState.categories,
                    key = { _, category -> category }
                ) { index, category ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = category,
                            color = extendedColors.textPrimary,
                            fontSize = 15.sp,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        )

                        IconButton(onClick = { onDeleteCategoryClick(category) }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(R.string.delete_category),
                                tint = extendedColors.danger
                            )
                        }
                    }

                    if (index < uiState.categories.lastIndex) {
                        Divider(color = extendedColors.divider)
                    }
                }
            }
        }
    }
}
