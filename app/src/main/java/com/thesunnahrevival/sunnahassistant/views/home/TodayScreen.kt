package com.thesunnahrevival.sunnahassistant.views.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.FloatingActionButton
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Snackbar
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.dto.AdhanTimes
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.theme.extendedColors
import com.thesunnahrevival.sunnahassistant.views.customviews.SunnahCalendar
import java.time.LocalDate
import kotlin.math.abs

@Immutable
data class CategoryChipItem(
    val label: String,
    val filterValue: String
)

@Immutable
data class TodayUiState(
    val showCalendar: Boolean = false,
    val dateHeaderHtml: String = "",
    val isHijriDateShown: Boolean = true,
    val selectedDateText: String = "",
    val categories: List<CategoryChipItem> = emptyList(),
    val selectedCategory: String = "",
    val nudgeText: String? = null,
    val banner: AppBannerState? = null,
    val sunriseTimeText: String? = null,
    val adhanTimes: AdhanTimes? = null,
    val currentTimeMillis: Long = 0L,
    val showOnboardingCoach: Boolean = false,
    val calendarSelectedDate: LocalDate = LocalDate.now(),
    val calendarToday: LocalDate = LocalDate.now(),
    val includeHijriDateInCalendar: Boolean = true,
    val calendarEventDates: Set<LocalDate> = emptySet()
)

@Composable
fun TodayScreen(
    uiState: TodayUiState,
    incompleteToDos: LazyPagingItems<ToDo>,
    completeToDos: LazyPagingItems<ToDo>,
    snackbarHostState: SnackbarHostState,
    formatTime: (Long) -> String,
    isReminderDisabled: (ToDo) -> Boolean,
    formatAdhanCountdown: (Int) -> String,
    onCategorySelected: (String) -> Unit,
    onNudgeClick: () -> Unit,
    onNudgeDismiss: () -> Unit,
    onToDoClick: (ToDo) -> Unit,
    onToDoToggleComplete: (ToDo, Boolean) -> Unit,
    onToDoSwipeComplete: (ToDo) -> Unit,
    onToDoSwipeDelete: (ToDo) -> Unit,
    onAddToDoClick: () -> Unit,
    onOnboardingFinish: () -> Unit,
    modifier: Modifier = Modifier,
    onCalendarDateSelected: (LocalDate) -> Unit = {},
    onCalendarVisibleMonthChanged: (Int, Int) -> Unit = { _, _ -> }
) {
    val extendedColors = MaterialTheme.extendedColors
    val isInitialLoading =
        (incompleteToDos.loadState.refresh is LoadState.Loading ||
            completeToDos.loadState.refresh is LoadState.Loading) &&
            incompleteToDos.itemCount == 0 &&
            completeToDos.itemCount == 0
    val isEmpty = !isInitialLoading &&
        incompleteToDos.itemCount == 0 &&
        completeToDos.itemCount == 0

    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var fabBounds by remember { mutableStateOf<Rect?>(null) }
    var firstCardBounds by remember { mutableStateOf<Rect?>(null) }

    val rootBoundsModifier = if (uiState.showOnboardingCoach) {
        Modifier.onGloballyPositioned { coords ->
            if (coords.isAttached) {
                rootCoords = coords
            }
        }
    } else {
        Modifier
    }

    val fabBoundsModifier = if (uiState.showOnboardingCoach) {
        Modifier.onGloballyPositioned { coords ->
            val root = rootCoords
            if (root != null && root.isAttached && coords.isAttached) {
                fabBounds = root.localBoundingBoxOf(coords, clipBounds = false)
            }
        }
    } else {
        Modifier
    }

    var snackbarHeightPx by remember { mutableIntStateOf(0) }
    val isSnackbarVisible = snackbarHostState.currentSnackbarData != null
    val fabLiftPx by animateIntAsState(
        targetValue = if (isSnackbarVisible) snackbarHeightPx else 0,
        animationSpec = tween(durationMillis = 200),
        label = "fab_snackbar_lift"
    )

    Surface(
        modifier = modifier.fillMaxSize(),
        color = extendedColors.screenBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(rootBoundsModifier)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = uiState.banner != null) {
                    uiState.banner?.let { bannerState ->
                        AppBanner(state = bannerState)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (uiState.showCalendar) {
                        item(key = "calendar_card") {
                            Card(
                                shape = RectangleShape,
                                backgroundColor = extendedColors.calendarBackground,
                                elevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp)
                            ) {
                                SunnahCalendar(
                                    selectedDate = uiState.calendarSelectedDate,
                                    today = uiState.calendarToday,
                                    showHijriDate = uiState.includeHijriDateInCalendar,
                                    eventDates = uiState.calendarEventDates,
                                    onDateSelected = onCalendarDateSelected,
                                    onVisibleMonthChanged = onCalendarVisibleMonthChanged
                                )
                            }
                        }

                        if (uiState.selectedDateText.isNotBlank()) {
                            item(key = "selected_date") {
                                Text(
                                    text = uiState.selectedDateText,
                                    style = MaterialTheme.typography.body2,
                                    fontWeight = FontWeight.Bold,
                                    color = extendedColors.textSecondary,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                )
                            }
                        }
                    } else if (uiState.dateHeaderHtml.isNotBlank()) {
                        item(key = "today_date") {
                            Text(
                                text = remember(uiState.dateHeaderHtml) {
                                    parseBoldTaggedText(uiState.dateHeaderHtml)
                                },
                                fontSize = if (uiState.isHijriDateShown) 12.sp else 14.sp,
                                color = extendedColors.textSecondary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, top = 4.dp)
                            )
                        }
                    }

                    if (uiState.categories.isNotEmpty()) {
                        item(key = "category_chips") {
                            CategoryChipRow(
                                categories = uiState.categories,
                                selectedCategory = uiState.selectedCategory,
                                onCategorySelected = onCategorySelected
                            )
                        }
                    }

                    if (!uiState.showCalendar && uiState.nudgeText != null) {
                        item(key = "nudge_bar") {
                            NudgeBanner(
                                text = uiState.nudgeText,
                                onClick = onNudgeClick,
                                onDismiss = onNudgeDismiss
                            )
                        }
                    }

                    if (isInitialLoading) {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = extendedColors.brand)
                            }
                        }
                    } else if (isEmpty) {
                        item(key = "empty_state") {
                            NoTasksView()
                        }
                    } else {
                        items(
                            count = incompleteToDos.itemCount,
                            key = incompleteToDos.itemKey { "inc_${it.id}" }
                        ) { index ->
                            val toDo = incompleteToDos[index] ?: return@items
                            val cardModel = buildToDoCardModel(
                                toDo = toDo,
                                isComplete = false,
                                sunriseTimeText = uiState.sunriseTimeText,
                                adhanTimes = uiState.adhanTimes,
                                currentTimeMillis = uiState.currentTimeMillis,
                                formatTime = formatTime,
                                isReminderDisabled = isReminderDisabled,
                                formatAdhanCountdown = formatAdhanCountdown
                            )
                            val boundsModifier = if (uiState.showOnboardingCoach && index == 0) {
                                Modifier.onGloballyPositioned { coords ->
                                    val root = rootCoords
                                    if (root != null && root.isAttached && coords.isAttached) {
                                        firstCardBounds = root.localBoundingBoxOf(coords, clipBounds = false)
                                    }
                                }
                            } else {
                                Modifier
                            }

                            ToDoSwipeCard(
                                item = cardModel,
                                onClick = { onToDoClick(toDo) },
                                onToggleComplete = { checked -> onToDoToggleComplete(toDo, checked) },
                                onSwipeComplete = { onToDoSwipeComplete(toDo) },
                                onSwipeDelete = { onToDoSwipeDelete(toDo) },
                                modifier = boundsModifier
                            )
                        }

                        items(
                            count = completeToDos.itemCount,
                            key = completeToDos.itemKey { "comp_${it.id}" }
                        ) { index ->
                            val toDo = completeToDos[index] ?: return@items
                            val cardModel = buildToDoCardModel(
                                toDo = toDo,
                                isComplete = true,
                                sunriseTimeText = uiState.sunriseTimeText,
                                adhanTimes = null,
                                currentTimeMillis = uiState.currentTimeMillis,
                                formatTime = formatTime,
                                isReminderDisabled = isReminderDisabled,
                                formatAdhanCountdown = formatAdhanCountdown
                            )

                            ToDoSwipeCard(
                                item = cardModel,
                                onClick = { onToDoClick(toDo) },
                                onToggleComplete = { checked -> onToDoToggleComplete(toDo, checked) },
                                onSwipeComplete = { onToDoSwipeComplete(toDo) },
                                onSwipeDelete = { onToDoSwipeDelete(toDo) }
                            )
                        }
                    }
                }
            }

            PulsingAddToDoFab(
                shouldPulse = isEmpty,
                onClick = onAddToDoClick,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset { IntOffset(x = 0, y = -fabLiftPx) }
                    .padding(16.dp)
                    .then(fabBoundsModifier)
            )

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .onSizeChanged { size ->
                        if (size.height > 0) {
                            snackbarHeightPx = size.height
                        }
                    },
                snackbar = { data ->
                    Snackbar(
                        snackbarData = data,
                        backgroundColor = extendedColors.snackbarBackground,
                        contentColor = extendedColors.snackbarContent,
                        actionColor = extendedColors.snackbarAction
                    )
                }
            )

            if (uiState.showOnboardingCoach) {
                OnboardingCoachOverlay(
                    fabBounds = fabBounds,
                    firstCardBounds = firstCardBounds,
                    onFinish = onOnboardingFinish
                )
            }
        }
    }
}

private fun buildToDoCardModel(
    toDo: ToDo,
    isComplete: Boolean,
    sunriseTimeText: String?,
    adhanTimes: AdhanTimes?,
    currentTimeMillis: Long,
    formatTime: (Long) -> String,
    isReminderDisabled: (ToDo) -> Boolean,
    formatAdhanCountdown: (Int) -> String
): ToDoCardUiModel {
    val isFajr = toDo.isAutomaticPrayerTime() && toDo.id.toString().endsWith("0")
    val adhanColumnModel = if (toDo.isAutomaticPrayerTime() && !isComplete) {
        val prayerIndex = abs(toDo.id) % 10
        adhanTimes?.columnFor(prayerIndex, currentTimeMillis)?.let { column ->
            AdhanColumnUiModel(
                adhanTimeText = formatTime(column.adhanAtMillis),
                isSetBeforeAdhan = column.isSetBeforeAdhan,
                countdownText = column.minutesUntilAdhan?.let(formatAdhanCountdown)
            )
        }
    } else {
        null
    }

    return ToDoCardUiModel(
        id = toDo.id,
        title = toDo.name.orEmpty(),
        category = toDo.category.orEmpty(),
        timeText = formatTime(toDo.timeInMilliseconds),
        isComplete = isComplete,
        isReminderEnabled = toDo.isReminderEnabled,
        isReminderDisabled = isReminderDisabled(toDo),
        hasAdditionalInfo = !toDo.additionalInfo.isNullOrEmpty(),
        isRepeating = (toDo.frequency?.ordinal ?: 0) > 0,
        sunriseTimeText = if (isFajr) sunriseTimeText else null,
        adhanColumn = adhanColumnModel
    )
}

@Composable
private fun CategoryChipRow(
    categories: List<CategoryChipItem>,
    selectedCategory: String,
    onCategorySelected: (String) -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors

    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(categories, key = { it.filterValue }) { chip ->
            val isSelected = selectedCategory == chip.filterValue
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isSelected) extendedColors.brand else extendedColors.chipBackground,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.RadioButton) {
                        if (!isSelected) {
                            onCategorySelected(chip.filterValue)
                        }
                    }
            ) {
                Text(
                    text = chip.label,
                    style = MaterialTheme.typography.body2,
                    color = if (isSelected) {
                        MaterialTheme.colors.onPrimary
                    } else {
                        extendedColors.chipUncheckedText
                    },
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun NudgeBanner(
    text: String,
    onClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val extendedColors = MaterialTheme.extendedColors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(8.dp))
            .border(width = 2.dp, color = extendedColors.brand, shape = RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            color = extendedColors.brand,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .weight(1f)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 8.dp)
        )

        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_close),
                contentDescription = stringResource(R.string.dismiss),
                tint = extendedColors.brand,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun NoTasksView() {
    val extendedColors = MaterialTheme.extendedColors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.no_task),
            contentDescription = stringResource(R.string.done_for_the_day),
            modifier = Modifier.size(100.dp)
        )
        Text(
            text = stringResource(R.string.done_for_the_day),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = extendedColors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = stringResource(R.string.tap_the_icon_at_the_bottom_corner_to_add_a_new_to_do),
            style = MaterialTheme.typography.body2,
            fontWeight = FontWeight.Bold,
            color = extendedColors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 16.dp)
        )
    }
}

@Composable
private fun PulsingAddToDoFab(
    shouldPulse: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale = if (shouldPulse) {
        val transition = rememberInfiniteTransition(label = "fab_pulse")
        val animatedScale by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 310),
                repeatMode = RepeatMode.Reverse
            ),
            label = "fab_scale"
        )
        animatedScale
    } else {
        1f
    }

    FloatingActionButton(
        onClick = onClick,
        backgroundColor = MaterialTheme.extendedColors.brand,
        contentColor = MaterialTheme.colors.onPrimary,
        modifier = modifier.scale(scale)
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_add_to_do),
            contentDescription = stringResource(R.string.add_new_to_do)
        )
    }
}

private fun parseBoldTaggedText(raw: String): AnnotatedString = buildAnnotatedString {
    val openTag = "<b>"
    val closeTag = "</b>"
    var cursor = 0
    while (cursor < raw.length) {
        val start = raw.indexOf(openTag, cursor)
        if (start == -1) {
            append(raw.substring(cursor))
            break
        }
        if (start > cursor) {
            append(raw.substring(cursor, start))
        }
        val contentStart = start + openTag.length
        val end = raw.indexOf(closeTag, contentStart)
        if (end == -1) {
            append(raw.substring(contentStart))
            break
        }
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(raw.substring(contentStart, end))
        }
        cursor = end + closeTag.length
    }
}
