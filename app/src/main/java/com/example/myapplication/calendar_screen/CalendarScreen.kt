package com.example.myapplication.calendar_screen

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import com.example.myapplication.withoutBottom
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.request.CachePolicy
import com.example.myapplication.R
import com.example.myapplication.data.network.NetworkError
import com.example.myapplication.data.ui_data.CalendarEntry
import com.example.myapplication.ui.CenterScreenProgressIndicator
import com.example.myapplication.ui.EmptyState
import com.example.myapplication.ui.ShimmerImage
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(innerPadding: PaddingValues, viewModel: CalendarViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val zone = ZoneId.systemDefault()
    val locale = LocalConfiguration.current.locales[0]
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale)
    }
    val timeFormat = remember(locale, zone) {
        DateTimeFormatter.ofPattern("HH:mm", locale).withZone(zone)
    }
    val days = remember(state.entries, zone) { groupCalendarByDay(state.entries, zone) }
    val uriHandler = LocalUriHandler.current
    val snackbarHostState = remember { SnackbarHostState() }
    val openFailedMessage = stringResource(R.string.calendar_open_failed)
    val blockFailedMessage = stringResource(R.string.calendar_block_failed)
    val scope = rememberCoroutineScope()

    LaunchedEffect(viewModel, blockFailedMessage) {
        viewModel.blockFailures.collect {
            snackbarHostState.showSnackbar(blockFailedMessage)
        }
    }

    Scaffold(
        modifier = Modifier.padding(innerPadding.withoutBottom()).consumeWindowInsets(innerPadding),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.calendar_title)) },
                actions = {
                    IconButton(onClick = viewModel::refresh, enabled = !state.isLoading) {
                        Icon(Icons.Default.Refresh, stringResource(R.string.calendar_refresh))
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { contentPadding ->
        PullToRefreshBox(
            isRefreshing = state.isLoading && state.entries.isNotEmpty(),
            onRefresh = viewModel::refresh,
            modifier = Modifier.padding(contentPadding).fillMaxSize()
        ) {
            val error = when {
                state.isBlocklistUnavailable -> R.string.calendar_blocklist_unavailable
                else -> state.error?.messageRes()
            }
            when {
                state.entries.isEmpty() && state.isLoading -> {
                    CenterScreenProgressIndicator()
                }

                state.entries.isEmpty() && error != null -> {
                    EmptyState(
                        title = stringResource(error),
                        icon = painterResource(R.drawable.baseline_calendar_month_24),
                        actionText = stringResource(R.string.calendar_retry),
                        onActionClick = viewModel::refresh
                    )
                }

                state.entries.isEmpty() -> {
                    EmptyState(
                        title = stringResource(R.string.calendar_empty),
                        icon = painterResource(R.drawable.baseline_calendar_month_24)
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                    ) {
                        if (error != null) {
                            item {
                                Text(
                                    text = stringResource(
                                        if (state.isBlocklistUnavailable) error else R.string.calendar_refresh_failed
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.errorContainer)
                                        .padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        }
                        days.forEach { (date, entries) ->
                            item(key = "day:$date") {
                                Text(
                                    text = dateFormat.format(date),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                        .semantics { heading() }
                                )
                            }
                            items(entries, key = { "${it.animeId}:${it.episode}" }) { entry ->
                                SwipeableCalendarRow(
                                    entry = entry,
                                    time = timeFormat.format(entry.airsAt),
                                    onBlock = { viewModel.blockTitle(entry.animeId) }
                                ) {
                                    try {
                                        uriHandler.openUri(entry.detailsUrl)
                                    } catch (_: IllegalArgumentException) {
                                        scope.launch {
                                            snackbarHostState.showSnackbar(openFailedMessage)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class CalendarRowPosition { Closed, Revealed }

@Composable
private fun SwipeableCalendarRow(
    entry: CalendarEntry,
    time: String,
    onBlock: () -> Unit,
    onClick: () -> Unit
) {
    val actionWidth = 72.dp
    val actionWidthPx = with(LocalDensity.current) { actionWidth.toPx() }
    val swipeState = remember(actionWidthPx) {
        AnchoredDraggableState(CalendarRowPosition.Closed, DraggableAnchors {
            CalendarRowPosition.Closed at 0f
            CalendarRowPosition.Revealed at -actionWidthPx
        })
    }
    val scope = rememberCoroutineScope()
    val revealLabel = stringResource(R.string.calendar_show_title_actions)
    val isActionVisible by remember(swipeState) {
        derivedStateOf { swipeState.requireOffset() < 0f }
    }
    Box(
        modifier = Modifier.fillMaxWidth()
            .clipToBounds()
            .anchoredDraggable(swipeState, Orientation.Horizontal)
    ) {
        if (isActionVisible) {
            Box(Modifier.matchParentSize(), contentAlignment = Alignment.CenterEnd) {
                Box(
                    modifier = Modifier.width(actionWidth).fillMaxHeight()
                        .background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(onClick = onBlock) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.calendar_block_title),
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }
        CalendarRow(
            entry = entry,
            time = time,
            modifier = Modifier
                .offset { IntOffset(swipeState.requireOffset().roundToInt(), 0) }
                .background(MaterialTheme.colorScheme.background)
                .semantics {
                    customActions = listOf(CustomAccessibilityAction(revealLabel) {
                        scope.launch { swipeState.animateTo(CalendarRowPosition.Revealed) }
                        true
                    })
                }
        ) {
            if (swipeState.settledValue == CalendarRowPosition.Revealed) {
                scope.launch { swipeState.animateTo(CalendarRowPosition.Closed) }
            } else {
                onClick()
            }
        }
    }
}

@Composable
private fun CalendarRow(entry: CalendarEntry, time: String, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier.fillMaxWidth().clickable(
            onClickLabel = stringResource(R.string.calendar_open_shikimori),
            onClick = onClick
        ).padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val posterModifier = Modifier.width(100.dp)
        val posterCornerRadius = 8
        if (entry.posterUrl != null) {
            ShimmerImage(
                url = entry.posterUrl,
                modifier = posterModifier,
                scale = ContentScale.FillWidth,
                rounded = posterCornerRadius,
                diskCachePolicy = CachePolicy.DISABLED
            )
        } else {
            Box(
                modifier = posterModifier
                    .aspectRatio(0.7f)
                    .clip(RoundedCornerShape(posterCornerRadius.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.baseline_calendar_month_24),
                    contentDescription = null
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            val episode = entry.episode
            val totalEpisodes = entry.totalEpisodes
            Text(
                text = when {
                    episode == null -> time
                    totalEpisodes == null -> stringResource(R.string.calendar_episode_at, episode, time)
                    else -> stringResource(R.string.calendar_episode_of_total_at, episode, totalEpisodes, time)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (entry.isPremiere) {
                Text(
                    text = stringResource(R.string.calendar_premiere),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

internal fun groupCalendarByDay(
    entries: List<CalendarEntry>,
    zone: ZoneId
): Map<LocalDate, List<CalendarEntry>> =
    entries.sortedBy { it.airsAt }.groupBy { it.airsAt.atZone(zone).toLocalDate() }

private fun NetworkError.messageRes(): Int = when (this) {
    NetworkError.NoInternet -> R.string.calendar_connection_failed
    NetworkError.ApiUnavailable, is NetworkError.Other -> R.string.calendar_load_failed
}
