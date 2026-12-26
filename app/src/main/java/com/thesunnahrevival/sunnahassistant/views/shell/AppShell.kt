package com.thesunnahrevival.sunnahassistant.views.shell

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
import androidx.compose.material.Snackbar
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.utilities.annotatedStringResource

/** The frame shared by every screen: top bar, bottom tabs, snackbar and system bar padding. */
@Composable
fun AppShell(
    bars: ScreenBars,
    snackbarHostState: SnackbarHostState,
    onNavigateUp: () -> Unit,
    onTabClick: (AppTab) -> Unit,
    content: @Composable (Modifier) -> Unit
) {
    val colors = MaterialTheme.extendedColors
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
                    AppTopBar(bars = bars, onNavigateUp = onNavigateUp)
                }
            },
            bottomBar = {
                bars.selectedTab?.let { selectedTab ->
                    AppBottomBar(selectedTab = selectedTab, onTabClick = onTabClick)
                }
            },
            snackbarHost = { hostState ->
                SnackbarHost(hostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        backgroundColor = colors.snackbarBackground,
                        contentColor = colors.snackbarContent,
                        actionColor = colors.snackbarAction
                    )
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
