package com.thesunnahrevival.sunnahassistant.views.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.DropdownMenu
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.utilities.annotatedStringResource

@Composable
fun AppTopBar(bars: ScreenBars, onNavigateUp: () -> Unit) {
    val colors = MaterialTheme.extendedColors
    key(bars.screenKey) {
        var isSearching by rememberSaveable { mutableStateOf(false) }
        val search = bars.search.takeIf { isSearching }

        BackHandler(enabled = search != null) { isSearching = false }

        TopAppBar(
            title = {
                if (search != null) {
                    SearchField(search)
                } else {
                    Text(
                        text = bars.title,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            navigationIcon = when {
                search != null -> {
                    {
                        BarIcon(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            label = R.string.close_search,
                            onClick = { isSearching = false }
                        )
                    }
                }
                bars.showUpArrow -> {
                    {
                        BarIcon(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            label = R.string.navigate_up,
                            onClick = onNavigateUp
                        )
                    }
                }
                else -> null
            },
            actions = {
                bars.actions.forEach { ActionButton(it) }
                if (bars.search != null && !isSearching) {
                    BarIcon(
                        icon = Icons.Default.Search,
                        label = R.string.search,
                        tint = colors.textPrimary,
                        onClick = { isSearching = true }
                    )
                }
                if (bars.overflowItems.isNotEmpty()) {
                    OverflowMenu(bars.overflowItems)
                }
            },
            backgroundColor = colors.screenBackground,
            contentColor = colors.textPrimary,
            elevation = 0.dp
        )
    }
}

@Composable
private fun BarIcon(
    icon: ImageVector,
    label: Int,
    tint: Color = MaterialTheme.extendedColors.textSecondary,
    onClick: () -> Unit
) {
    IconButton(onClick = onClick) {
        Icon(imageVector = icon, contentDescription = stringResource(label), tint = tint)
    }
}

@Composable
private fun ActionButton(action: TopBarAction) {
    val color = MaterialTheme.extendedColors.textPrimary
    val label = stringResource(action.label)
    if (action.icon != null) {
        IconButton(onClick = action.onClick) {
            Icon(
                painter = painterResource(action.icon),
                contentDescription = label,
                tint = color
            )
        }
    } else {
        TextButton(onClick = action.onClick) {
            Text(text = label.uppercase(), color = color)
        }
    }
}

@Composable
private fun OverflowMenu(items: List<OverflowItem>) {
    val colors = MaterialTheme.extendedColors
    var isExpanded by remember { mutableStateOf(false) }
    Box {
        BarIcon(
            icon = Icons.Default.MoreVert,
            label = R.string.more_options,
            onClick = { isExpanded = true }
        )
        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
            modifier = Modifier.background(colors.cardBackground)
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    onClick = {
                        isExpanded = false
                        item.onClick()
                    }
                ) {
                    Text(text = annotatedStringResource(item.label), color = colors.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun SearchField(search: TopBarSearch) {
    val colors = MaterialTheme.extendedColors
    val textStyle = MaterialTheme.typography.subtitle1
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val onQueryChange by rememberUpdatedState(search.onQueryChange)
    var query by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    LaunchedEffect(query) { onQueryChange(query) }
    DisposableEffect(Unit) {
        onDispose { onQueryChange("") }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            textStyle = textStyle.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.brand),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            decorationBox = { innerTextField ->
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(search.hint),
                            style = textStyle,
                            color = colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    innerTextField()
                }
            }
        )
        if (query.isNotEmpty()) {
            BarIcon(
                icon = Icons.Default.Close,
                label = R.string.clear_search,
                onClick = { query = "" }
            )
        }
    }
}
