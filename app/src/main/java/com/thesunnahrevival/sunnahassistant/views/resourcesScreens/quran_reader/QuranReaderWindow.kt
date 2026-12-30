package com.thesunnahrevival.sunnahassistant.views.resourcesScreens.quran_reader

import android.app.Activity
import android.os.Build
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.thesunnahrevival.sunnahassistant.viewmodels.SystemBarHeights
import kotlinx.coroutines.flow.StateFlow

/** A view of its own, because a screen that replaces this one opens before this one is gone. */
@Composable
internal fun KeepScreenOn() = AndroidView(
    factory = { context -> View(context).apply { keepScreenOn = true } },
    onRelease = { it.keepScreenOn = false }
)

/**
 * Keeps the screen on, and hides the system bars in immersive mode. [immersiveRequests] hides them
 * again when the user has pulled them in.
 */
@Composable
internal fun ReaderWindowEffect(isImmersive: Boolean, immersiveRequests: Int) {
    val view = LocalView.current
    val systemBars = remember(view) {
        WindowCompat.getInsetsController((view.context as Activity).window, view)
    }

    KeepScreenOn()
    DisposableEffect(systemBars) {
        onDispose { systemBars.show(WindowInsetsCompat.Type.systemBars()) }
    }
    LaunchedEffect(systemBars, isImmersive, immersiveRequests) {
        if (isImmersive) systemBars.hideForReading() else systemBars.show(WindowInsetsCompat.Type.systemBars())
    }
}

private fun WindowInsetsControllerCompat.hideForReading() {
    // Older versions would otherwise leave the bars on the page after a swipe.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }
    hide(WindowInsetsCompat.Type.systemBars())
}

@Immutable
data class ReaderInsets(val topPx: Int = 0, val bottomPx: Int = 0)

/** The room for the system bars, which stays the same while they are hidden so that the page never moves. */
@Composable
internal fun rememberReaderInsets(
    systemBarHeights: StateFlow<SystemBarHeights>,
    isImmersive: Boolean
): State<ReaderInsets> {
    val view = LocalView.current
    val insets = remember(view) { mutableStateOf(readInsets(view, systemBarHeights.value)) }
    val currentIsImmersive = rememberUpdatedState(isImmersive)

    fun refresh() {
        val measured = readInsets(view, systemBarHeights.value)
        val previous = insets.value
        insets.value = if (currentIsImmersive.value) {
            ReaderInsets(
                topPx = measured.topPx.takeIf { it > 0 } ?: previous.topPx,
                bottomPx = measured.bottomPx.takeIf { it > 0 } ?: previous.bottomPx
            )
        } else {
            measured
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh() }
    LaunchedEffect(view, systemBarHeights) {
        systemBarHeights.collect { refresh() }
    }
    return insets
}

private fun readInsets(view: View, systemBarHeights: SystemBarHeights): ReaderInsets {
    val windowInsets = ViewCompat.getRootWindowInsets(view)
    val top = windowInsets?.getInsetsIgnoringVisibility(
        WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.displayCutout()
    )?.top ?: 0
    val bottom = windowInsets?.getInsetsIgnoringVisibility(
        WindowInsetsCompat.Type.navigationBars()
    )?.bottom ?: 0

    return ReaderInsets(
        topPx = top.takeIf { it > 0 } ?: systemBarHeights.top,
        bottomPx = bottom.takeIf { it > 0 } ?: systemBarHeights.bottom
    )
}
