package com.thesunnahrevival.sunnahassistant.views.utilities

import android.app.NotificationManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.getSystemService

/** Removes the notification that opened the screen, if any. */
@Composable
fun CancelNotificationEffect(notificationId: Int?) {
    val context = LocalContext.current
    LaunchedEffect(notificationId) {
        if (notificationId != null) context.getSystemService<NotificationManager>()?.cancel(notificationId)
    }
}
