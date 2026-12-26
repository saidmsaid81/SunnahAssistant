package com.thesunnahrevival.sunnahassistant.views.shell

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.thesunnahrevival.sunnahassistant.R

/** What a screen asks [AppShell] to show around it. Each screen publishes its own. */
@Immutable
data class ScreenBars(
    /** Identifies the screen, so that search never carries over from one screen to the next. */
    val screenKey: String = "",
    val title: String = "",
    val showUpArrow: Boolean = true,
    val actions: List<TopBarAction> = emptyList(),
    val overflowItems: List<OverflowItem> = emptyList(),
    val search: TopBarSearch? = null,
    /** The tab this screen belongs to; the bottom bar is hidden when null. */
    val selectedTab: AppTab? = null,
    /** No top bar and no system bar padding: the screen draws edge to edge. */
    val isFullScreen: Boolean = false,
    /** Back leaves the app instead of going to the previous screen. */
    val backExitsApp: Boolean = false
)

/** An action that is always visible in the top bar, as an icon or, without one, as text. */
@Immutable
data class TopBarAction(
    @StringRes val label: Int,
    @DrawableRes val icon: Int? = null,
    val onClick: () -> Unit
)

@Immutable
data class OverflowItem(
    @StringRes val label: Int,
    val onClick: () -> Unit
)

/** [onQueryChange] receives an empty query when search is closed or the screen is left. */
@Immutable
data class TopBarSearch(
    @StringRes val hint: Int,
    val onQueryChange: (String) -> Unit
)

enum class AppTab(@StringRes val label: Int, @DrawableRes val icon: Int) {
    TODAY(R.string.today, R.drawable.ic_today),
    CALENDAR(R.string.calendar, R.drawable.ic_calendar),
    TIPS(R.string.tips, R.drawable.ic_tips),
    RESOURCES(R.string.resources_menu_beta, R.drawable.ic_resources)
}
