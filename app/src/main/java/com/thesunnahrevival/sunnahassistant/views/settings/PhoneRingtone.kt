package com.thesunnahrevival.sunnahassistant.views.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.IntentCompat
import com.thesunnahrevival.sunnahassistant.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What was chosen in the phone's sound picker. A null [uri] means silent. */
data class PickedRingtone(val uri: Uri?)

/** Shows the phone's sound picker with the current sound selected. The result is null if cancelled. */
class PickRingtone : ActivityResultContract<Uri?, PickedRingtone?>() {

    override fun createIntent(context: Context, input: Uri?): Intent =
        Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
            .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, input)

    override fun parseResult(resultCode: Int, intent: Intent?): PickedRingtone? {
        if (resultCode != Activity.RESULT_OK) return null
        val uri = intent?.let {
            IntentCompat.getParcelableExtra(
                it,
                RingtoneManager.EXTRA_RINGTONE_PICKED_URI,
                Uri::class.java
            )
        }
        return PickedRingtone(uri)
    }
}

/** The name of a phone sound. Empty for a moment at first, because reading it can be slow. */
@Composable
fun rememberRingtoneTitle(uri: Uri?): String {
    val context = LocalContext.current
    val unavailableLabel = stringResource(R.string.unavialable)
    val title by produceState("", uri, unavailableLabel) {
        value = withContext(Dispatchers.IO) { getRingtoneTitle(context, uri) } ?: unavailableLabel
    }
    return title
}

private fun getRingtoneTitle(context: Context, uri: Uri?): String? {
    if (uri == null || uri.toString().isBlank()) return null
    return runCatching { RingtoneManager.getRingtone(context, uri)?.getTitle(context) }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
}
