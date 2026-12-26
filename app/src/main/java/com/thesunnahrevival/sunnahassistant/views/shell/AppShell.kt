package com.thesunnahrevival.sunnahassistant.views.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.material.BottomNavigation
import androidx.compose.material.BottomNavigationItem
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Scaffold
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.utilities.SunnahAssistantSnackbar
import com.thesunnahrevival.sunnahassistant.views.utilities.annotatedStringResource

/**
 * The frame around every screen: top bar, bottom tabs, snackbar and system bar padding. It also
 * handles Back for the frame itself.
 */
@Composable
fun AppShell(
    bars: ScreenBars,
    snackbarHostState: SnackbarHostState,
    onNavigateUp: () -> Unit,
    onTabClick: (AppTab) -> Unit,
    onExit: () -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    val colors = MaterialTheme.extendedColors
    var isSearching by rememberSaveable { mutableStateOf(false) }

    // Not left to the NavHost: its back gesture pauses the screen even if the gesture is cancelled.
    BackHandler(onBack = if (bars.backExitsApp) onExit else onNavigateUp)
    Surface(color = colors.screenBackground, contentColor = colors.textPrimary) {
        Scaffold(
            modifier = if (bars.isFullScreen) {
                Modifier
            } else {
                Modifier.windowInsetsPadding(WindowInsets.systemBars)
            },
            scaffoldState = rememberScaffoldState(snackbarHostState = snackbarHostState),
            topBar = {
                if (!bars.isFullScreen) {
                    AppTopBar(
                        bars = bars,
                        isSearching = isSearching,
                        onSearchingChange = { isSearching = it },
                        onNavigateUp = onNavigateUp
                    )
                }
            },
            bottomBar = {
                bars.selectedTab?.let { selectedTab ->
                    AppBottomBar(selectedTab = selectedTab, onTabClick = onTabClick)
                }
            },
            snackbarHost = { hostState ->
                SnackbarHost(hostState) { data ->
                    SunnahAssistantSnackbar(data)
                }
            },
            backgroundColor = colors.screenBackground,
            contentColor = colors.textPrimary
        ) { padding ->
            content(
                Modifier
                    .padding(padding)
                    .fillMaxSize()
            )
            // After the content, so that Back closes the search before the screen handles it.
            if (isSearching) BackHandler { isSearching = false }
        }
    }
}

@Composable
private fun AppBottomBar(selectedTab: AppTab, onTabClick: (AppTab) -> Unit) {
    val colors = MaterialTheme.extendedColors
    BottomNavigation(backgroundColor = colors.screenBackground, elevation = 0.dp) {
        AppTab.entries.forEach { tab ->
            val isSelected = tab == selectedTab
            BottomNavigationItem(
                selected = isSelected,
                onClick = { onTabClick(tab) },
                icon = { Icon(painter = painterResource(tab.icon), contentDescription = null) },
                label = {
                    Text(
                        text = annotatedStringResource(tab.label),
                        fontSize = if (isSelected) 14.sp else 12.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        // Long labels may use the item's side padding instead of being cut off.
                        modifier = Modifier.wrapContentWidth(unbounded = true)
                    )
                },
                selectedContentColor = colors.brand,
                unselectedContentColor = colors.textSecondary
            )
        }
    }
}
