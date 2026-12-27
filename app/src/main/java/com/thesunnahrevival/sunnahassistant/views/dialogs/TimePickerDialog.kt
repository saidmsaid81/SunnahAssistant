package com.thesunnahrevival.sunnahassistant.views.dialogs

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.text.format.DateFormat
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.widget.TimePicker
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import kotlinx.datetime.LocalTime

private val PORTRAIT_WIDTH = 288.dp
private val LANDSCAPE_WIDTH = 440.dp

/** The platform clock, because Compose Material 2 has no time picker. */
@Composable
fun TimePickerDialog(
    initialTime: LocalTime,
    onConfirm: (LocalTime) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedTime by rememberSaveable { mutableStateOf(initialTime) }
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var timePicker by remember { mutableStateOf<TimePicker?>(null) }

    SunnahAssistantDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.width(if (isLandscape) LANDSCAPE_WIDTH else PORTRAIT_WIDTH),
            color = MaterialTheme.extendedColors.cardBackground,
            elevation = 16.dp
        ) {
            Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                AndroidView(
                    factory = { context ->
                        TimePicker(context.withTimePickerTheme()).apply {
                            setIs24HourView(DateFormat.is24HourFormat(context))
                            showTime(selectedTime)
                            setOnTimeChangedListener { _, hour, minute ->
                                selectedTime = LocalTime(hour, minute)
                            }
                            timePicker = this
                        }
                    }
                )
                // Beside the picker's own keyboard button, as in the platform dialog.
                Row(modifier = Modifier.align(Alignment.BottomEnd).padding(horizontal = 8.dp)) {
                    PickerButton(stringResource(R.string.cancel), onDismiss)
                    PickerButton(stringResource(R.string.ok)) {
                        // A typed time only reaches the listener once its field is valid.
                        if (timePicker?.hasValidTime() != false) onConfirm(selectedTime)
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerButton(text: String, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Text(text = text.uppercase(), color = MaterialTheme.colors.primary)
    }
}

private fun Context.withTimePickerTheme(): Context {
    val pickerTheme = TypedValue()
    theme.resolveAttribute(android.R.attr.timePickerDialogTheme, pickerTheme, true)
    return ContextThemeWrapper(this, pickerTheme.resourceId)
}

private fun TimePicker.showTime(time: LocalTime) {
    hour = time.hour
    minute = time.minute
}

private fun TimePicker.hasValidTime(): Boolean {
    clearFocus()
    return Build.VERSION.SDK_INT < Build.VERSION_CODES.O || validateInput()
}
