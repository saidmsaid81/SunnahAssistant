package com.thesunnahrevival.sunnahassistant.views.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material.AlertDialog
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thesunnahrevival.sunnahassistant.data.model.entity.AppSettings
import com.thesunnahrevival.sunnahassistant.data.model.entity.withFirstPrayerTone
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.utilities.updatePrayerNotificationChannel
import com.thesunnahrevival.sunnahassistant.viewmodels.PrayerTimeSettingsViewModel
import com.thesunnahrevival.sunnahassistant.views.openLinkOutsideApp

private const val ADHAN_AUDIO_CREDIT_URL =
    "https://archive.org/details/azaan-of-world-mosques-english"

/**
 * Lets the user choose the sound of prayer alerts, and saves it. Must stay in the composition while
 * it is not [isOpen], because the phone's own sound picker answers after the dialog has closed.
 */
@Composable
fun PrayerTonePicker(
    isOpen: Boolean,
    viewModel: PrayerTimeSettingsViewModel,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val adhanPreview = rememberAdhanPreviewPlayer()

    fun setPrayerTone(tone: String) {
        viewModel.updateSettings { it.copy(prayerNotificationTone = tone) }
            ?.let { updatePrayerNotificationChannel(context, it) }
    }

    fun close() {
        adhanPreview.stop()
        onClose()
    }

    val ringtonePicker = rememberLauncherForActivityResult(PickRingtone()) { picked ->
        if (picked != null) setPrayerTone(picked.uri?.toString().orEmpty())
    }

    if (!isOpen) return
    PrayerNotificationToneDialog(
        initialSelectedIndex = settings?.withFirstPrayerTone()?.adhanTone?.ordinal ?: AdhanTone.entries.size,
        onPreviewBuiltInTone = { index -> adhanPreview.play(AdhanTone.entries[index].rawRes) },
        onConfirmBuiltInTone = { index ->
            close()
            setPrayerTone(AdhanTone.entries[index].key)
        },
        onPickPhoneRingtone = {
            close()
            ringtonePicker.launch(settings?.prayerRingtoneUri)
        },
        onOpenAdhanAudioCredit = {
            adhanPreview.stop()
            runCatching { openLinkOutsideApp(context, ADHAN_AUDIO_CREDIT_URL) }
        },
        onDismiss = ::close
    )
}

@Composable
internal fun getPrayerToneLabel(settings: AppSettings?): String {
    val adhanTone = settings?.adhanTone
    return when {
        settings == null -> ""
        adhanTone != null -> stringResource(adhanTone.label)
        settings.prayerNotificationTone == "" -> stringResource(R.string.silent)
        else -> rememberRingtoneTitle(settings.prayerRingtoneUri)
    }
}

@Composable
private fun PrayerNotificationToneDialog(
    initialSelectedIndex: Int,
    onPreviewBuiltInTone: (Int) -> Unit,
    onConfirmBuiltInTone: (Int) -> Unit,
    onPickPhoneRingtone: () -> Unit,
    onOpenAdhanAudioCredit: () -> Unit,
    onDismiss: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors
    var selectedIndex by rememberSaveable(initialSelectedIndex) { mutableIntStateOf(initialSelectedIndex) }
    val options = listOf(
        stringResource(R.string.adhan_makkah_short),
        stringResource(R.string.adhan_madinah_short),
        stringResource(R.string.phone_notification_sound)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        backgroundColor = extendedColors.cardBackground,
        contentColor = extendedColors.textPrimary,
        title = {
            Text(
                text = stringResource(R.string.alert_sound),
                color = extendedColors.textPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                options.forEachIndexed { index, label ->
                    SettingsRadioOptionRow(
                        label = label,
                        selected = selectedIndex == index,
                        onClick = {
                            selectedIndex = index
                            when (index) {
                                0, 1 -> onPreviewBuiltInTone(index)
                                else -> onPickPhoneRingtone()
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(R.string.adhan_audio_credit),
                    color = MaterialTheme.colors.primary,
                    fontSize = 12.sp,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onOpenAdhanAudioCredit)
                        .padding(vertical = 4.dp)
                )
            }
        },
        buttons = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) {
                    Text(
                        text = stringResource(R.string.cancel).uppercase(),
                        color = MaterialTheme.colors.primary
                    )
                }
                TextButton(
                    onClick = {
                        when (selectedIndex) {
                            0, 1 -> onConfirmBuiltInTone(selectedIndex)
                            else -> onPickPhoneRingtone()
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.ok).uppercase(),
                        color = MaterialTheme.colors.primary
                    )
                }
            }
        }
    )
}
