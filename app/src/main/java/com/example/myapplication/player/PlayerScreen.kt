package com.example.myapplication.player

import android.annotation.SuppressLint
import android.view.WindowManager
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import com.example.myapplication.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.ui.PlayerView
import com.example.myapplication.data.ReleaseSource
import com.example.myapplication.data.ui_data.Release
import com.example.myapplication.player.pip.PlayerHolder
import com.example.myapplication.ui.findActivity
import com.example.myapplication.ui.setFullscreen
import com.example.myapplication.ui.theme.PlayerColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

private const val CONTROLS_AUTO_HIDE_DELAY_MS = 5_000L

@SuppressLint("ResourceAsColor")
@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(
    episodeCount: Int,
    viewModel: PlayerViewModel,
    releaseBase: Release,
    doubers: String,
    isInPipMode: Boolean,
    onBackClick: () -> Unit,
    PipCallback: () -> Boolean,
    onPipQuickSeekChanged: (Boolean) -> Unit,
    ConnectController: (onReady: (MediaController) -> Unit) -> Unit
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val scope = rememberCoroutineScope()
    var duration by remember { mutableLongStateOf(0L) }
    var draggingPosition by remember { mutableLongStateOf(0L) }
    var showSeriesList by remember { mutableStateOf(false) }
    var showChangeQuality by remember { mutableStateOf(false) }
    var secondsSeek by remember { mutableLongStateOf(0L) }
    val release by viewModel.uiStateRelease.collectAsState()
    val episodeNumber by viewModel.uiStateEpisode.collectAsState()
    val currentEpisode = release?.episodes?.getOrNull(episodeNumber)
    val showQuickSeek = currentEpisode != null && !currentEpisode.opening.isValid && !currentEpisode.ending.isValid
    SideEffect { onPipQuickSeekChanged(showQuickSeek) }
    val isShowCurrentTime by viewModel.uiStateShowCurrentTime.collectAsState()
    val showSupportView by viewModel.uiStateSpeedX2.collectAsState()
    val seekTo by viewModel.uiStatePlayerSeek.collectAsState()
    val position by viewModel.uiStatePosition.collectAsState()
    val controlsVisible by viewModel.controlsVisible.collectAsStateWithLifecycle()
    val dragging by viewModel.draggingState.collectAsState()
    val isFavorite by viewModel.favoriteUiState.collectAsState()
    val autoSkipOpeningAndEnding by viewModel.autoSkipOpeningAndEnding.collectAsStateWithLifecycle()
    val uiStateHistory by viewModel.uiStateHistoryPosition.collectAsState()
    var started by rememberSaveable { mutableStateOf(false) }
    var control by remember { mutableStateOf<MediaController?>(null) }
    var isPlaybackActive by remember(control) { mutableStateOf(control?.isPlaying == true) }
    var isPlaybackRequested by remember(control) { mutableStateOf(control?.playWhenReady == true) }
    var controlsInteraction by remember { mutableLongStateOf(0L) }
    val windowInfo = LocalWindowInfo.current
    val showCastDevicePicker = rememberCastDevicePicker()

    val showStatusBar = controlsVisible && control != null && !isInPipMode
    LaunchedEffect(activity, showStatusBar) {
        activity?.setFullscreen(true, showStatusBar = showStatusBar)
    }
    DisposableEffect(activity) {
        val insetsController = activity?.window?.let { window ->
            WindowCompat.getInsetsController(window, window.decorView)
        }
        val wasLightStatusBar = insetsController?.isAppearanceLightStatusBars
        insetsController?.isAppearanceLightStatusBars = false
        onDispose {
            if (wasLightStatusBar != null) {
                insetsController.isAppearanceLightStatusBars = wasLightStatusBar
            }
            if (activity?.isInPictureInPictureMode != true) {
                activity?.setFullscreen(false)
            }
        }
    }

    val canAutoHideControls = controlsVisible && isPlaybackActive && !isInPipMode &&
        !dragging && !showSeriesList && !showChangeQuality && windowInfo.isWindowFocused
    LaunchedEffect(canAutoHideControls, controlsInteraction, episodeNumber) {
        if (canAutoHideControls) {
            delay(CONTROLS_AUTO_HIDE_DELAY_MS)
            viewModel.hideControls()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.initViewModel(episodeCount, releaseBase, doubers)
        ConnectController { controller ->
            control = controller
        }
    }

    val player = control
    val videoQuality = remember(player) { player?.let(::EpisodeVideoQuality) }
    LaunchedEffect(videoQuality, uiStateHistory) {
        val history = uiStateHistory ?: return@LaunchedEffect
        if (videoQuality == null) return@LaunchedEffect
        if (started) return@LaunchedEffect
        started = true
        videoQuality.startEpisode(
            viewModel.uiStateEpisode.value,
            viewModel.getCurrentEpisodeParam().sources,
            viewModel.preferredVideoQuality.value,
            viewModel.episodeStartPosition(history)
        )
    }

    if (player != null && videoQuality != null) {
        // The in-process player retains the original HTTP exception and request details.
        val errorPlayer = PlayerHolder.player ?: player
        var playbackError by remember(errorPlayer) {
            mutableStateOf(errorPlayer.errorDetails(errorPlayer.playerError))
        }
        DisposableEffect(errorPlayer) {
            val listener = object : Player.Listener {
                override fun onPlayerErrorChanged(error: PlaybackException?) {
                    playbackError = errorPlayer.errorDetails(error)
                    if (error != null) viewModel.showControls()
                }
            }
            errorPlayer.addListener(listener)
            listener.onPlayerErrorChanged(errorPlayer.playerError)
            onDispose { errorPlayer.removeListener(listener) }
        }

        var activeSkipSegment by remember(player) { mutableStateOf<SkipSegment?>(null) }
        var dismissedSkipSegment by remember(player) { mutableStateOf<SkipSegment?>(null) }
        fun clampSeekPosition(positionMs: Long): Long {
            val mediaDuration = player.duration
            return if (mediaDuration == C.TIME_UNSET) positionMs else minOf(positionMs, mediaDuration)
        }

        LaunchedEffect(player, autoSkipOpeningAndEnding, isPlaybackActive, episodeNumber) {
            val autoSkipDelay = AutoSkipDelay()
            while (isActive) {
                val currentPosition = player.currentPosition
                viewModel.changePosition(currentPosition)
                duration = player.duration
                val segment = viewModel.skipSegmentAt(currentPosition)
                val availableSegment = if (player.isCurrentMediaItemSeekable &&
                    player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)
                ) {
                    segment?.takeIf { clampSeekPosition(it.endMs) > currentPosition }
                } else {
                    null
                }
                activeSkipSegment = availableSegment
                if (dismissedSkipSegment != segment) dismissedSkipSegment = null
                val target = availableSegment
                    ?.takeIf {
                        viewModel.autoSkipOpeningAndEnding.value && player.isPlaying && it != dismissedSkipSegment
                    }
                    ?.let { clampSeekPosition(it.endMs) }
                autoSkipDelay.targetWhenReady(viewModel.uiStateEpisode.value, target)?.let(player::seekTo)
                delay(500.milliseconds)
            }
        }
        fun changeEpisode(episodeNum: Int, startFromBeginning: Boolean = false): Boolean {
            val episodes = viewModel.uiStateRelease.value?.episodes ?: return false
            if (!episodes.isValidEpisodeIndex(episodeNum)) return false

            viewModel.onChangeEpisode(episodeNum, player.currentPosition)
            val episode = viewModel.getCurrentEpisodeParam()
            val position = if (startFromBeginning) 0L else episode.timeStart
            showChangeQuality = false
            videoQuality.startEpisode(
                episodeNum, episode.sources, viewModel.preferredVideoQuality.value,
                viewModel.episodeStartPosition(position)
            )
            showSeriesList = false
            return true
        }

        DisposableEffect(control, episodeNumber, release?.episodes?.size) {
            val nextEpisode: () -> Unit = { changeEpisode(episodeNumber + 1) }
            val previousEpisode: () -> Unit = { changeEpisode(episodeNumber - 1) }
            PlayerHolder.onNext = nextEpisode
            PlayerHolder.onPrev = previousEpisode

            onDispose {
                if (PlayerHolder.onNext === nextEpisode) PlayerHolder.onNext = null
                if (PlayerHolder.onPrev === previousEpisode) PlayerHolder.onPrev = null
            }
        }

        AndroidView(
            modifier = Modifier
                .fillMaxSize(),
            factory = {
                PlayerView(it).apply {
                    useController = false
                    setBackgroundColor(context.getColor(R.color.black))
                }
            },
            update = { view ->
                if (control !== null) {
                    view.player = control
                }
                view.useController = false
            }
        )

        DisposableEffect(player) {
            val playerListener = object : Player.Listener {
                override fun onPositionDiscontinuity(
                    oldPosition: Player.PositionInfo,
                    newPosition: Player.PositionInfo,
                    reason: Int
                ) {
                    if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                        viewModel.updateHistory(player.currentPosition)
                    }
                }

                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    isPlaybackActive = isPlaying
                    viewModel.updateHistory(player.currentPosition)
                }

                override fun onEvents(player: Player, events: Player.Events) {
                    if (events.containsAny(Player.EVENT_TRACKS_CHANGED, Player.EVENT_AVAILABLE_COMMANDS_CHANGED)) {
                        videoQuality.updateTracks()
                    }
                    if (events.containsAny(Player.EVENT_PLAY_WHEN_READY_CHANGED, Player.EVENT_PLAYBACK_STATE_CHANGED)) {
                        isPlaybackRequested = player.playWhenReady && player.playbackState != Player.STATE_ENDED
                    }
                    if (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) &&
                        player.playbackState == Player.STATE_ENDED
                    ) {
                        val currentEpisode = viewModel.uiStateEpisode.value
                        if (player.playWhenReady && currentEpisode >= 0 && viewModel.autoPlayNextEpisode.value &&
                            changeEpisode(currentEpisode + 1, startFromBeginning = true)
                        ) return

                        player.pause()
                        viewModel.showControls()
                    }
                }
            }
            player.addListener(playerListener)
            videoQuality.updateTracks()
            val window = activity?.window
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            onDispose {
                viewModel.updateHistory(player.currentPosition)
                player.removeListener(playerListener)
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                if (activity?.isInPictureInPictureMode != true) {
                    player.run {
                        pause()
                        stop()
                        clearMediaItems()
                    }
                }
            }
        }

        if (!isInPipMode) {
            var jobMoving: Job? = null
            Box(
            Modifier
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { offset ->
                            if (offset.x > size.width / 2f) {
                                jobMoving?.cancel()
                                jobMoving = scope.launch {
                                    viewModel.showForward()
                                    secondsSeek += 10
                                    delay(500.milliseconds)
                                    viewModel.onSeekForward()
                                    viewModel.endShowSupportView()
                                }
                            } else {
                                jobMoving?.cancel()
                                jobMoving = scope.launch {
                                    viewModel.showBackward()
                                    secondsSeek -= 10
                                    delay(500)
                                    viewModel.onSeekBackward()
                                    viewModel.endShowSupportView()
                                }
                            }
                        },
                        onTap = {
                            viewModel.toggleControls()
                        },
                        onPress = {
                            var weStart = false
                            val job = scope.launch {
                                delay(500) // 1 секунда удержания
                                weStart = true
                                viewModel.fastSpeed()
                            }
                            val released = try {
                                tryAwaitRelease()
                                true
                            } catch (_: Exception) {
                                false
                            }
                            if (released) {
                                job.cancel() // Если отпустили раньше 1 сек — отменяем
                                if (weStart) {
                                    viewModel.normalSpeed()
                                }
                            }
                        }
                    )
                }
                .fillMaxSize(),
            ) {
            when (showSupportView) {
                is SupportView.OnShowEnd -> {
                    control?.setPlaybackSpeed(1f)
                }

                is SupportView.OnSkepBackWard ->
                    SupportPlayerView(Modifier.align(Alignment.TopCenter), "$secondsSeek sec")

                is SupportView.OnSkepForward ->
                    SupportPlayerView(Modifier.align(Alignment.TopCenter), "$secondsSeek sec")

                is SupportView.OnSpeedX2 -> {
                    control?.setPlaybackSpeed(2f)
                    SupportPlayerView(Modifier.align(Alignment.TopCenter), "x2")
                }
            }
            val releaseSource = ReleaseSource.fromValue(doubers)
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                playbackError?.let { PlayerErrorOverlay(it, releaseSource) }
                AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(animationSpec = tween(600)),
                    exit = fadeOut(animationSpec = tween(600))
                ) {
                    PlayerControls(
                        isPlaybackRequested,
                        seekBack = {
                            changeEpisode(episodeNumber - 1)
                        }, playerPause = {
                            player.pause()
                        }, playerPlay = {
                            controlsInteraction++
                            if (player.playbackState == Player.STATE_ENDED) {
                                val startPosition = viewModel.episodeStartPosition(0L)
                                if (startPosition > 0) player.seekTo(startPosition) else player.seekToDefaultPosition()
                            }
                            player.play()
                        }, seekForward = {
                            changeEpisode(episodeNumber + 1)
                        })
                }
            }
            AnimatedVisibility(
                visible = controlsVisible,
                enter = fadeIn(animationSpec = tween(600)),
                exit = fadeOut(animationSpec = tween(600))
            ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val topInsets = WindowInsets.statusBarsIgnoringVisibility
                    .union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Top)
                Box(
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .windowInsetsTopHeight(topInsets)
                        .background(Color.Black.copy(alpha = 0.65f))
                )
                //Верхний бар плеера
                TopBarPlayer(
                    Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(topInsets)
                        .padding(end = 16.dp, bottom = 16.dp),
                    release,
                    releaseSource,
                    episodeNumber,
                    onBackClick, {
                        controlsInteraction++
                        showCastDevicePicker()
                    }, {
                        showSeriesList = true
                    }
                )
            }
            }
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                val segment = activeSkipSegment
                if (segment != null && segment.episodeIndex == episodeNumber && segment != dismissedSkipSegment) {
                    SkipButtons(
                        label = if (segment.isOpening) R.string.skip_opening else R.string.skep_ending,
                        onSkip = {
                            controlsInteraction++
                            dismissedSkipSegment = segment
                            if (viewModel.skipSegmentAt(player.currentPosition) == segment) {
                                player.seekTo(clampSeekPosition(segment.endMs))
                            }
                        },
                        onCancel = { dismissedSkipSegment = segment }
                    )
                }
                AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(animationSpec = tween(600)),
                    exit = fadeOut(animationSpec = tween(600))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PlayerControlsBackgroundColor)
                            .padding(bottom = 16.dp)
                    ) {
                        control?.bufferedPercentage?.let { bufferedPercentage ->
                            PlayerSlider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                playerPositionMs = position,
                                playerDurationMs = duration,
                                bufferedFraction = bufferedPercentage / 100f,
                                onSeekMs = { control?.seekTo(it) },
                                onPositionChangeFinished = {
                                    viewModel.draggingEnd()
                                    controlsInteraction++
                                },
                                onChangePositionStart = { dragPosition ->
                                    draggingPosition = dragPosition
                                    viewModel.dragging()
                                }
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.weight(1f).padding(start = 16.dp)) {
                                Text(
                                    modifier = Modifier.clickable {
                                        controlsInteraction++
                                        viewModel.showCurrentTime()
                                    },
                                    text = calculateTimeString(
                                        position,
                                        duration,
                                        dragging,
                                        draggingPosition,
                                        isShowCurrentTime
                                    ),
                                    color = PlayerColor
                                )
                            }
                            BottomButtons(
                                favorite = isFavorite,
                                showQuickSeek = showQuickSeek,
                                onQuickSeek = {
                                    if (player.seekForward90Seconds()) controlsInteraction++
                                },
                                onFavoriteClick = {
                                    controlsInteraction++
                                    viewModel.onFavoriteClick()
                                },
                                onPictureInPicture = {
                                    if (PipCallback()) viewModel.hideControls()
                                },
                                onSettingsClick = { showChangeQuality = true }
                            )
                        }
                    }
                }
            }
            }
        }
        when (seekTo) {
            is SeekToState.OnNext -> {
                control?.currentPosition?.let { control?.seekTo(it + 1000 * secondsSeek) }
                viewModel.seekEnd()
                secondsSeek = 0
            }

            is SeekToState.OnPrevious -> {
                control?.let {
                    it.seekTo(it.currentPosition + 1000 * secondsSeek)
                }
                viewModel.seekEnd()
                secondsSeek = 0
            }

            is SeekToState.OnSeekEnd -> {

            }
        }

        if (!isInPipMode && showSeriesList) {
            release?.episodes?.let {
                ChooseEpisodeDialog(it, {
                    showSeriesList = false
                }, {
                    changeEpisode(it)
                })
            }
        }

        if (!isInPipMode && showChangeQuality) {
            ChangeQualityDialog(
                heights = videoQuality.availableHeights,
                selectedHeight = videoQuality.selectedHeight,
                dismissDialog = { showChangeQuality = false },
                changeQuality = {
                    videoQuality.selectHeight(it)
                    showChangeQuality = false
                }
            )
        }
    }
}

@Composable
private fun SkipButtons(
    @StringRes label: Int,
    onSkip: () -> Unit,
    onCancel: () -> Unit
) {
    Row(
        Modifier
            .padding(16.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
    ) {
        FilledTonalButton(onClick = onSkip) {
            Text(stringResource(label))
        }
        OutlinedButton(
            modifier = Modifier.padding(start = 16.dp),
            colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface),
            onClick = onCancel
        ) {
            Text(stringResource(R.string.cancel))
        }
    }
}

@Composable
private fun BottomButtons(
    favorite: Boolean,
    showQuickSeek: Boolean,
    onQuickSeek: () -> Unit,
    onFavoriteClick: () -> Unit,
    onPictureInPicture: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row {
        if (showQuickSeek) {
            IconButton(onClick = onQuickSeek) {
                Icon(
                    painter = painterResource(R.drawable.player_fast_forward_24),
                    contentDescription = stringResource(R.string.seek_forward_90_seconds),
                    tint = PlayerColor,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
        IconButton(
            onClick = {
                onFavoriteClick()
            }) {
            Icon(
                painter = painterResource(
                    if (!favorite) R.drawable.baseline_star_outline_24 else
                        R.drawable.baseline_star_24
                ),
                contentDescription = "",
                tint = PlayerColor,
                modifier = Modifier.size(32.dp)
            )
        }
        IconButton(
            onClick = {
                //todo поделиться???
            }) {
            Icon(
                painter = painterResource(R.drawable.baseline_share_24),
                contentDescription = "",
                tint = PlayerColor,
                modifier = Modifier.size(32.dp)
            )
        }
        IconButton(
            onClick = {
                onPictureInPicture()
            }) {
            Icon(
                painter = painterResource(R.drawable.baseline_picture_in_picture_24),
                contentDescription = "",
                tint = PlayerColor,
                modifier = Modifier.size(32.dp)
            )
        }
        IconButton(
            onClick = {
                onSettingsClick()
            }) {
            Icon(
                painter = painterResource(R.drawable.baseline_settings_24),
                contentDescription = "",
                tint = PlayerColor,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

private fun calculateTimeString(
    currentTime: Long,
    allTime: Long,
    dragging: Boolean,
    draggingPosition: Long,
    isShowCurrentTime: Boolean
): String {
    if (allTime <= 0L) return "00:00/00:00"
    var timeInSec: Int = ((if (dragging) draggingPosition else currentTime) / 1000).toInt()
    val allTimeInSec: Int = (allTime / 1000).toInt()
    timeInSec = if (!isShowCurrentTime) timeInSec else allTimeInSec - timeInSec
    return (if (!isShowCurrentTime) "" else "-") + calculateTimeFromLongToString(timeInSec) + "/" + calculateTimeFromLongToString(
        allTimeInSec
    )
}

fun calculateTimeFromLongToString(timeInSec: Int): String {
    val minute: Int = timeInSec / 60
    val second: Int = timeInSec % 60
    val minuteStr =
        if (minute < 10 && minute != 0) "0$minute" else if (minute == 0) "00" else minute.toString()
    val secondStr =
        if (second < 10 && second != 0) "0$second" else if (second == 0) "00" else second.toString()
    return "$minuteStr:$secondStr"
}
