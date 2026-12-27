package com.thesunnahrevival.sunnahassistant.views.resourcesScreens

import android.content.res.Configuration
import android.util.Patterns
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.repositories.ResourcesNextActionRepository
import com.thesunnahrevival.sunnahassistant.theme.SunnahAssistantTheme
import com.thesunnahrevival.sunnahassistant.utilities.today
import com.thesunnahrevival.sunnahassistant.viewmodels.QuranSession
import com.thesunnahrevival.sunnahassistant.viewmodels.ResourcesNextActionViewModel
import com.thesunnahrevival.sunnahassistant.viewmodels.ToDoSession
import com.thesunnahrevival.sunnahassistant.views.dialogs.SunnahAssistantBottomSheet
import com.thesunnahrevival.sunnahassistant.views.home.resourcesSection.ResourceCard
import com.thesunnahrevival.sunnahassistant.views.home.resourcesSection.ResourceTitle
import com.thesunnahrevival.sunnahassistant.views.home.resourcesSection.ShimmerResourceCard
import com.thesunnahrevival.sunnahassistant.views.utilities.GrayLine
import com.thesunnahrevival.sunnahassistant.views.utilities.rememberToDoLinkOpener

/**
 * Shows the sheet that [viewModel] has open, if any. Runs the action at once, without waiting for a
 * tap, when there is only one.
 */
@Composable
fun ResourcesNextActionSheetHost(
    viewModel: ResourcesNextActionViewModel,
    toDoSession: ToDoSession,
    quranSession: QuranSession,
    navigation: NextActionNavigation
) {
    val context = LocalContext.current
    // Before the return, because the sheet can be closed by then.
    LaunchedEffect(viewModel, context) {
        viewModel.markedAsComplete.collect { date ->
            val message =
                if (date < today()) R.string.marked_as_complete_last_night else R.string.marked_as_complete
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    if (!viewModel.isSheetOpen) return
    val openLink = rememberToDoLinkOpener(navigation.onOpenWebView)
    val handler =
        ResourcesNextActionHandler(context, viewModel, toDoSession, quranSession, navigation)
    val nextActionsData by viewModel.nextActionsData.collectAsState()

    LaunchedEffect(nextActionsData) {
        val singleAction = nextActionsData?.nextActions?.singleOrNull()
        if (singleAction != null && !viewModel.hasUsedAction) {
            viewModel.onActionUsed()
            handler.onActionClick(singleAction)
            viewModel.closeSheet()
        }
    }

    ResourcesNextActionSheet(
        nextActionsData = nextActionsData,
        onInfoClick = openLink,
        onActionClick = { action ->
            viewModel.onActionUsed()
            handler.onActionClick(action)
        },
        onDismiss = viewModel::closeSheet
    )
}

@Composable
private fun ResourcesNextActionSheet(
    nextActionsData: ResourcesNextActionRepository.NextActionsData?,
    onInfoClick: (link: String, toDoId: Int?) -> Unit,
    onActionClick: (ResourcesNextActionRepository.NextAction) -> Unit,
    onDismiss: () -> Unit
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    SunnahAssistantBottomSheet(onDismissRequest = onDismiss, isDimmed = !isLandscape) {
        Box(modifier = if (isLandscape) Modifier.fillMaxHeight() else Modifier) {
            NextActionContent(nextActionsData, onInfoClick, onActionClick)
        }
    }
}

@Composable
private fun NextActionContent(
    nextActionsData: ResourcesNextActionRepository.NextActionsData? = null,
    onInfoClick: (String, Int?) -> Unit = { _, _ -> },
    onClick: (action: ResourcesNextActionRepository.NextAction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 32.dp)
    ) {
        GrayLine(modifier = Modifier.align(Alignment.CenterHorizontally))

        ResourceTitle(
            title = stringResource(R.string.suggested_actions)
        )

        if (nextActionsData == null) {
            repeat(2) {
                ShimmerResourceCard()
            }
        } else {
            for (action in nextActionsData.nextActions) {
                ResourceCard(
                    title = stringResource(action.titleResId),
                    subtitle = stringResource(action.subtitleResId)
                ) {
                    onClick(action)
                }
            }

            if (nextActionsData.predefinedReminderInfo.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 24.dp)
                        .clickable(
                            enabled = Patterns.WEB_URL.matcher(nextActionsData.predefinedReminderLink)
                                .matches()
                        ) {
                            onInfoClick(
                                nextActionsData.predefinedReminderLink,
                                nextActionsData.predefinedReminderToDoId
                            )
                        },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_info),
                        contentDescription = stringResource(R.string.info),
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp)
                    )

                    Text(
                        text = nextActionsData.predefinedReminderInfo,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Light,
                        fontFamily = FontFamily.SansSerif,
                        style = MaterialTheme.typography.caption
                    )
                }
            }
        }
    }
}

@Composable
@Preview
private fun NextActionPreview() {
    SunnahAssistantTheme {
        Surface { NextActionContent(onClick = {}) }
    }
}

@Composable
@Preview(
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    locale = "en"
)
private fun NextActionDarkPreview() {
    NextActionPreview()
}
