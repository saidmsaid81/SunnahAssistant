package com.thesunnahrevival.sunnahassistant.views.dialogs

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.Gravity
import android.view.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.google.android.material.R as MaterialR
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

/** Lets a [SunnahAssistantDialogContent] set its own width and side margins. */
val sunnahAssistantDialogProperties = DialogProperties(usePlatformDefaultWidth = false)

@Composable
fun SunnahAssistantDialog(onDismissRequest: () -> Unit, content: @Composable () -> Unit) = Dialog(
    onDismissRequest = onDismissRequest,
    properties = sunnahAssistantDialogProperties
) {
    SunnahAssistantDialogWindow(content)
}

/** Keeps the [content] of a dialog between the system bars. */
@Composable
fun SunnahAssistantDialogWindow(content: @Composable () -> Unit) {
    val maxSize = hostWindow()?.sizeBetweenBars ?: DpSize.Unspecified
    Box(modifier = Modifier.sizeIn(maxWidth = maxSize.width, maxHeight = maxSize.height)) { content() }
}

/** A question or notice with one action. */
@Composable
fun SunnahAssistantAlertDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String = stringResource(R.string.cancel)
) {
    SunnahAssistantDialog(onDismissRequest = onDismiss) {
        SunnahAssistantDialogContent(
            title = title,
            positiveButtonText = confirmText,
            onPositiveClick = onConfirm,
            negativeButtonText = dismissText,
            onNegativeClick = onDismiss
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.body1,
                color = MaterialTheme.extendedColors.textSecondary
            )
        }
    }
}

/**
 * A sheet in its own window at the bottom of the screen, above the app bars. It closes when it is dragged
 * down. With [isCancelable] false, dragging, Back and taps outside do nothing.
 */
@Composable
fun SunnahAssistantBottomSheet(
    onDismissRequest: () -> Unit,
    isCancelable: Boolean = true,
    isDimmed: Boolean = true,
    backgroundColor: Color = MaterialTheme.colors.surface,
    analyticsSheet: com.thesunnahrevival.sunnahassistant.views.utilities.AnalyticsSheet? = null,
    content: @Composable () -> Unit
) {
    analyticsSheet?.let {
        com.thesunnahrevival.sunnahassistant.views.utilities.TrackScreenView(it.analyticsName)
    }
    // From Android 11 the sheet is drawn behind the navigation bar and pads its content instead.
    val hostWindow = hostWindow()

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = isCancelable,
            dismissOnClickOutside = isCancelable,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = hostWindow == null
        )
    ) {
        BottomSheetWindow(isDimmed, hostWindow != null, backgroundColor)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = hostWindow?.heightBelowStatusBar ?: Dp.Unspecified)
                .then(if (isCancelable) Modifier.dragDownToDismiss(onDismissRequest) else Modifier)
                .drawBehind {
                    // A dialog is as wide as the screen in whole dp, so this covers what is left.
                    val overhang = 1.dp.toPx()
                    drawRect(
                        color = backgroundColor,
                        topLeft = Offset(-overhang, 0f),
                        size = Size(size.width + 2 * overhang, size.height)
                    )
                },
            color = backgroundColor
        ) {
            Box(modifier = Modifier.padding(hostWindow?.navigationBarPadding ?: PaddingValues())) {
                content()
            }
        }
    }
}

/**
 * What a dialog must know of the screen below: its own window does not get the insets, and Compose
 * lets it grow behind the system bars, which would hide its title or its buttons.
 */
private class HostWindow(
    val sizeBetweenBars: DpSize,
    val heightBelowStatusBar: Dp,
    val navigationBarPadding: PaddingValues
)

/** Null before Android 11, where dialogs stay between the system bars by themselves. */
@Composable
private fun hostWindow(): HostWindow? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null

    val activity = LocalContext.current.findActivity() ?: return null
    val density = LocalDensity.current
    return remember(activity, density, LocalConfiguration.current) {
        // The metrics are right even before the view is laid out, as when a dialog is restored.
        val metrics = activity.windowManager.currentWindowMetrics
        val insets = activity.window.decorView.rootWindowInsets ?: metrics.windowInsets
        val bars = insets.getInsetsIgnoringVisibility(WindowInsets.Type.systemBars())
        val navigationBar = insets.getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars())
        with(density) {
            HostWindow(
                sizeBetweenBars = DpSize(
                    width = (metrics.bounds.width() - bars.left - bars.right).toDp(),
                    height = (metrics.bounds.height() - bars.top - bars.bottom).toDp()
                ),
                heightBelowStatusBar = (metrics.bounds.height() - bars.top).toDp(),
                navigationBarPadding = PaddingValues.Absolute(
                    left = navigationBar.left.toDp(),
                    right = navigationBar.right.toDp(),
                    bottom = navigationBar.bottom.toDp()
                )
            )
        }
    }
}

/** Also from inside a dialog, which wraps the context of the activity. */
private fun Context.findActivity(): Activity? =
    generateSequence(this) { (it as? ContextWrapper)?.baseContext }.firstNotNullOfOrNull { it as? Activity }

@Composable
private fun BottomSheetWindow(
    isDimmed: Boolean,
    drawsBehindNavigationBar: Boolean,
    backgroundColor: Color
) {
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return

    SideEffect {
        window.setGravity(Gravity.BOTTOM)
        window.setWindowAnimations(MaterialR.style.Animation_Design_BottomSheetDialog)
        if (!isDimmed) window.setDimAmount(0f)
        if (drawsBehindNavigationBar && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes = window.attributes.apply {
                fitInsetsTypes = WindowInsets.Type.ime()
            }
            // The navigation buttons must stand out against the sheet.
            WindowCompat.getInsetsController(window, window.decorView)
                .isAppearanceLightNavigationBars = backgroundColor.luminance() > 0.5f
        }
    }
}

/**
 * Reusable Material 2 dialog container for SunnahAssistant dialogs.
 * Ensures consistent surface elevation, typography, color scheme, and button alignments.
 */
@Composable
fun SunnahAssistantDialogContent(
    title: String,
    modifier: Modifier = Modifier,
    negativeButtonText: String? = stringResource(R.string.cancel),
    onNegativeClick: (() -> Unit)? = null,
    positiveButtonText: String? = null,
    onPositiveClick: (() -> Unit)? = null,
    positiveButtonEnabled: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = extendedColors.cardBackground,
        elevation = 16.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.Bold,
                color = extendedColors.textPrimary
            )
            Spacer(modifier = Modifier.height(16.dp))
            // Scrolls when it does not fit, so that the buttons always stay visible.
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                content = content
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (negativeButtonText != null && onNegativeClick != null) {
                    TextButton(onClick = onNegativeClick) {
                        Text(
                            text = negativeButtonText,
                            color = MaterialTheme.colors.primary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
                if (positiveButtonText != null && onPositiveClick != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = onPositiveClick,
                        enabled = positiveButtonEnabled
                    ) {
                        Text(
                            text = positiveButtonText,
                            color = if (positiveButtonEnabled) MaterialTheme.colors.primary else extendedColors.textTertiary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}
