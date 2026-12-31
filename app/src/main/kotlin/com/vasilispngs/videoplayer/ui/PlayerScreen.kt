@file:OptIn(UnstableApi::class, ExperimentalApi::class)

package com.vasilispngs.videoplayer.ui

import android.content.Context
import android.hardware.display.DisplayManager
import android.net.Uri
import android.os.SystemClock
import android.view.accessibility.CaptioningManager
import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindow
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.text.Cue
import androidx.media3.common.text.SubtitleStyle
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.session.MediaSession
import androidx.media3.ui.DefaultTrackNameProvider
import androidx.media3.ui.PlayerControlView
import androidx.media3.ui.SubtitleView
import androidx.media3.ui.compose.SURFACE_TYPE_SURFACE_VIEW
import androidx.media3.ui.compose.indicators.ProgressIndicator
import androidx.media3.ui.compose.material3.Player as MediaPlayer
import androidx.media3.ui.compose.material3.PlayerDefaults
import androidx.media3.ui.compose.material3.buttons.PlayPauseButton
import androidx.media3.ui.compose.material3.indicator.BufferingIndicator
import androidx.media3.ui.compose.material3.indicator.PositionText
import androidx.media3.ui.compose.material3.indicator.ProgressSlider
import androidx.media3.ui.compose.state.SHOW_REPLAY_ON_ENDED
import androidx.media3.ui.compose.state.SHOW_RETRY_ON_ERROR
import androidx.media3.ui.compose.state.rememberCuesState
import androidx.media3.ui.compose.state.rememberErrorState
import androidx.media3.ui.compose.state.rememberPlayPauseButtonState
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.data.fileName
import com.vasilispngs.videoplayer.player.SurfaceFrameRateController
import com.vasilispngs.videoplayer.player.SurfaceInterceptingPlayer
import com.vasilispngs.videoplayer.player.audio
import com.vasilispngs.videoplayer.player.buildPlayer
import com.vasilispngs.videoplayer.player.detectFrameRate
import com.vasilispngs.videoplayer.player.matchFrameRate
import com.vasilispngs.videoplayer.player.text
import com.vasilispngs.videoplayer.ui.theme.VideoPlayerTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

private const val NEXT_COUNTDOWN_SECONDS = 10
private const val CHECKPOINT_INTERVAL_MS = 15_000L
private const val SEEK_STREAK_WINDOW_MS = 1_000L
internal const val STEP_SEEK_SETTLE_MS = 400L
private const val BASE_SEEK_STEP_MS = 10_000L
private const val MAX_SUBTITLE_BOTTOM_PADDING_FRACTION = 0.5f

internal fun seekStepMs(streak: Int): Long = when {
    streak <= 3 -> BASE_SEEK_STEP_MS
    streak <= 7 -> 30_000L
    streak <= 12 -> 60_000L
    else -> 300_000L
}

internal fun seekParametersForStep(originPositionMs: Long?, targetPositionMs: Long): SeekParameters = when {
    originPositionMs != null && targetPositionMs < originPositionMs -> SeekParameters.PREVIOUS_SYNC
    originPositionMs != null && targetPositionMs > originPositionMs -> SeekParameters.NEXT_SYNC
    else -> SeekParameters.CLOSEST_SYNC
}

internal fun stepSeekTarget(
    currentPositionMs: Long,
    pendingTargetMs: Long?,
    deltaMs: Long,
    durationMs: Long
): Long {
    val raw = (pendingTargetMs ?: currentPositionMs) + deltaMs
    return if (durationMs != C.TIME_UNSET && durationMs > 0L) raw.coerceIn(0L, durationMs) else raw.coerceAtLeast(0L)
}

private enum class Menu { Audio, Subtitles }

@Composable
fun PlayerScreen(viewModel: PlayerViewModel, onExit: () -> Unit, onNext: (Uri) -> Unit) {
    val context = LocalContext.current
    val window = LocalWindow.current
    val displayManager = remember(context) { context.getSystemService(DisplayManager::class.java) }
    val scope = rememberCoroutineScope()
    var player by remember { mutableStateOf<Player?>(null) }
    var surfaceFrameRate by remember { mutableStateOf<SurfaceFrameRateController?>(null) }
    var starting by remember { mutableStateOf(false) }
    var frameRateNotice by remember { mutableStateOf<CompletableDeferred<Unit>?>(null) }
    var pausedOnResume by remember { mutableStateOf(false) }
    var attempt by remember(viewModel) { mutableIntStateOf(0) }
    val failure by viewModel.failure.collectAsStateWithLifecycle()
    val subtitleDelay by viewModel.subtitleDelayMs.collectAsStateWithLifecycle()
    val onRetry: () -> Unit = { attempt++ }

    DisposableEffect(window) {
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    LifecycleStartEffect(viewModel, attempt) {
        if (attempt > 0) viewModel.prepareRetry()
        val exo = buildPlayer(context, viewModel.delay)
        val frameRateController = SurfaceFrameRateController().apply { setActive(true) }
        val session = MediaSession.Builder(context, exo).setId(UUID.randomUUID().toString()).build()
        pausedOnResume = false
        starting = true
        surfaceFrameRate = frameRateController
        player = exo
        val start = scope.launch {
            val result = try {
                viewModel.start(exo) { frameRate ->
                    window?.matchFrameRate(displayManager, frameRate, frameRateController) { frameRateNotice = it }
                        ?: frameRateController.setFrameRate(frameRate)
                }
            } finally {
                starting = false
            }
            pausedOnResume = result.pausedOnResume
            if (result.detectFrameRate) {
                val measured = exo.detectFrameRate()
                var resumeAfterSwitch = false
                window?.matchFrameRate(displayManager, measured, frameRateController) { notice ->
                    frameRateNotice = notice
                    if (notice != null) {
                        resumeAfterSwitch = exo.playWhenReady
                        if (!exo.isReleased) exo.playWhenReady = false
                    } else if (resumeAfterSwitch) {
                        resumeAfterSwitch = false
                        if (!exo.isReleased) exo.playWhenReady = true
                    }
                } ?: frameRateController.setFrameRate(measured)
            }
        }
        val checkpoint = scope.launch {
            while (true) {
                delay(CHECKPOINT_INTERVAL_MS)
                if (exo.isPlaying) viewModel.checkpoint(exo)
            }
        }
        onStopOrDispose {
            start.cancel()
            checkpoint.cancel()
            starting = false
            frameRateNotice = null
            frameRateController.release()
            viewModel.stop(exo)
            viewModel.delay.onChanged = null
            session.release()
            exo.release()
            pausedOnResume = false
            surfaceFrameRate = null
            player = null
        }
    }

    VideoPlayerTheme(darkTheme = true) {
        val insets = overlayInsets()
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.scrim,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            val currentPlayer = player
            if (currentPlayer != null) {
                PlayerContent(
                    player = currentPlayer,
                    title = viewModel.uri.fileName,
                    subtitleDelay = subtitleDelay,
                    nextUri = { viewModel.next },
                    failure = failure,
                    frameRateNotice = frameRateNotice,
                    isFrameRateSwitching = { frameRateNotice != null },
                    pausedOnResume = pausedOnResume,
                    onShiftSubtitles = viewModel::shiftSubtitles,
                    onResetSubtitles = viewModel::resetSubtitles,
                    onSelectAudio = { group -> viewModel.selectAudio(currentPlayer, group) },
                    onSelectText = { group -> viewModel.selectText(currentPlayer, group) },
                    onStop = { viewModel.stop(currentPlayer) },
                    onRetry = onRetry,
                    onExit = onExit,
                    onNext = onNext,
                    surfaceFrameRate = surfaceFrameRate,
                    starting = starting
                )
            } else if (failure) {
                PlaybackError(insets = insets, onRetry = onRetry, onBack = onExit)
            }
        }
    }
}

@Composable
internal fun overlayInsets(): WindowInsets = if (isTelevision()) {
    tvOverscan()
} else {
    val offset = FloatingToolbarDefaults.ScreenOffset
    WindowInsets.safeDrawing.add(WindowInsets(offset, offset, offset, offset))
}

@kotlin.OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun PlayerContent(
    player: Player,
    title: String,
    subtitleDelay: Long,
    nextUri: () -> Uri?,
    failure: Boolean,
    frameRateNotice: CompletableDeferred<Unit>?,
    pausedOnResume: Boolean,
    onShiftSubtitles: (Boolean) -> Unit,
    onResetSubtitles: () -> Unit,
    onSelectAudio: (Tracks.Group) -> Unit,
    onSelectText: (Tracks.Group?) -> Unit,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    onExit: () -> Unit,
    onNext: (Uri) -> Unit,
    television: Boolean = isTelevision(),
    stepSeekSettleMs: Long = STEP_SEEK_SETTLE_MS,
    surfaceFrameRate: SurfaceFrameRateController? = null,
    starting: Boolean = false,
    isFrameRateSwitching: () -> Boolean = { frameRateNotice != null }
) {
    val scope = rememberCoroutineScope()
    val exoPlayer = player as? ExoPlayer
    val mediaPlayer = remember(player, surfaceFrameRate) {
        if (surfaceFrameRate != null) SurfaceInterceptingPlayer(player, surfaceFrameRate) else player
    }
    val playPause = rememberPlayPauseButtonState(player)
    val error = rememberErrorState(player).error
    val playbackError = failure || error != null
    val exit by rememberUpdatedState(onExit)
    val insets = overlayInsets()
    val inputModeManager = LocalInputModeManager.current
    var controls by remember { mutableStateOf(false) }
    var focusControls by remember { mutableStateOf(false) }
    var scrubbing by remember { mutableStateOf(false) }
    var pendingSeekTarget by remember(player) { mutableStateOf<Long?>(null) }
    var seekOriginPosition by remember(player) { mutableStateOf<Long?>(null) }
    var stepSeekSettle by remember(player) { mutableStateOf<Job?>(null) }
    var menu by remember { mutableStateOf<Menu?>(null) }
    var syncing by remember { mutableStateOf(false) }
    var next by remember { mutableStateOf<Uri?>(null) }
    var tracks by remember(player) { mutableStateOf(player.currentTracks) }
    var interactions by remember { mutableIntStateOf(0) }
    var rootFocused by remember { mutableStateOf(false) }
    var lastSeekForward by remember(player) { mutableStateOf<Boolean?>(null) }
    var lastSeekAt by remember(player) { mutableLongStateOf(0L) }
    var seekStreak by remember(player) { mutableIntStateOf(0) }
    var bottomControlsTop by remember { mutableFloatStateOf(Float.POSITIVE_INFINITY) }
    var subtitlesTop by remember { mutableFloatStateOf(0f) }
    var subtitlesBottom by remember { mutableFloatStateOf(0f) }
    val root = remember { FocusRequester() }
    val playFocus = remember { FocusRequester() }
    val playing = !playPause.showPlay
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val subtitleFrameHeight = subtitlesBottom - subtitlesTop
    val targetSubtitleBottomPadding = if (controls && bottomControlsTop.isFinite() && subtitleFrameHeight > 0f) {
        val overlap = (subtitlesBottom - bottomControlsTop).coerceAtLeast(0f)
        maxOf(
            SubtitleView.DEFAULT_BOTTOM_PADDING_FRACTION,
            (overlap / subtitleFrameHeight).coerceAtMost(MAX_SUBTITLE_BOTTOM_PADDING_FRACTION)
        )
    } else {
        SubtitleView.DEFAULT_BOTTOM_PADDING_FRACTION
    }
    val subtitleBottomPadding = animateFloatAsState(
        targetValue = targetSubtitleBottomPadding,
        animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "subtitleBottomPadding"
    )
    val cancelStepSeek: () -> Unit = {
        stepSeekSettle?.cancel()
        stepSeekSettle = null
        pendingSeekTarget = null
        seekOriginPosition = null
        seekStreak = 0
        lastSeekForward = null
    }
    val commitStepSeek: () -> Unit = {
        val target = pendingSeekTarget
        val origin = seekOriginPosition
        cancelStepSeek()
        if (target != null && player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)) {
            if (exoPlayer != null && !exoPlayer.isReleased) {
                exoPlayer.setSeekParameters(seekParametersForStep(origin, target))
            }
            player.seekTo(target)
            if (exoPlayer != null && !exoPlayer.isReleased && !player.currentTimeline.isEmpty) {
                exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC)
            }
            interactions++
        }
    }
    val stepSeek: (Long) -> Unit = { delta ->
        if (player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)) {
            if (seekOriginPosition == null) seekOriginPosition = player.currentPosition
            pendingSeekTarget = stepSeekTarget(player.currentPosition, pendingSeekTarget, delta, player.duration)
            interactions++
            stepSeekSettle?.cancel()
            stepSeekSettle = scope.launch {
                delay(stepSeekSettleMs)
                commitStepSeek()
            }
        }
    }
    val directionalSeek: (Boolean) -> Unit = { forward ->
        val now = SystemClock.elapsedRealtime()
        seekStreak = if (forward == lastSeekForward && now - lastSeekAt <= SEEK_STREAK_WINDOW_MS) {
            seekStreak + 1
        } else {
            1
        }
        lastSeekForward = forward
        lastSeekAt = now
        val step = seekStepMs(seekStreak)
        stepSeek(if (forward) step else -step)
    }
    val commitDirectPosition: (Long) -> Unit = { target ->
        cancelStepSeek()
        scrubbing = false
        if (player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)) {
            if (exoPlayer != null && !exoPlayer.isReleased) {
                exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC)
            }
            player.seekTo(target.coerceAtLeast(0L))
            interactions++
        }
    }
    val hide = {
        cancelStepSeek()
        root.requestFocus()
        controls = false
        syncing = false
        scrubbing = false
    }

    val hasError by rememberUpdatedState(playbackError)
    val switching = frameRateNotice != null
    val isSwitching by rememberUpdatedState(isFrameRateSwitching)
    val isSyncing by rememberUpdatedState(syncing)
    val hasNext by rememberUpdatedState(next != null)
    val controlsVisible by rememberUpdatedState(controls)
    val currentStepSeek by rememberUpdatedState(stepSeek)
    val currentCancelStepSeek by rememberUpdatedState(cancelStepSeek)
    val currentNextUri by rememberUpdatedState(nextUri)

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onTracksChanged(currentTracks: Tracks) {
                tracks = currentTracks
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (!playWhenReady && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST && !isSwitching() && !hasError && !hasNext && !isSyncing) {
                    controls = true
                    interactions++
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState != Player.STATE_ENDED) {
                    next = null
                    return
                }
                val upcoming = currentNextUri()
                if (upcoming != null) next = upcoming else exit()
            }
        }
        player.addListener(listener)
        onDispose {
            currentCancelStepSeek()
            player.removeListener(listener)
        }
    }

    LaunchedEffect(surfaceFrameRate, starting, switching, playing, playbackError, next != null) {
        surfaceFrameRate?.setActive(starting || switching || (playing && !playbackError && next == null))
    }

    LaunchedEffect(player, switching, playbackError) {
        if (!switching && !playbackError && !controls && !syncing && next == null && menu == null) {
            root.requestFocus()
        }
    }

    LaunchedEffect(pausedOnResume) {
        if (pausedOnResume && !playbackError && next == null) {
            controls = true
            if (inputModeManager.inputMode == InputMode.Keyboard) focusControls = true
        }
    }

    LaunchedEffect(playbackError, next != null, switching) {
        if (playbackError || next != null || switching) {
            cancelStepSeek()
            controls = false
            syncing = false
            scrubbing = false
            menu = null
        }
    }

    LaunchedEffect(controls, interactions, playing, menu, scrubbing, pendingSeekTarget != null) {
        if (controls && playing && menu == null && !scrubbing && pendingSeekTarget == null) {
            delay(PlayerControlView.DEFAULT_SHOW_TIMEOUT_MS.milliseconds)
            hide()
        }
    }

    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = controls || syncing || pendingSeekTarget != null,
        onBackCompleted = hide
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(if (playing) Modifier.keepScreenOn() else Modifier)
            .pointerInput(player, television) {
                detectTapGestures(
                    onTap = {
                        if (controlsVisible || isSyncing) {
                            hide()
                        } else if (!hasError && !hasNext) {
                            controls = true
                            interactions++
                        }
                    },
                    onDoubleTap = if (television) {
                        null
                    } else {
                        { offset ->
                            if (!hasError && !hasNext && !isSyncing && !isSwitching()) {
                                val forward = offset.x >= size.width / 2f
                                val delta = if (forward) player.seekForwardIncrement else -player.seekBackIncrement
                                currentStepSeek(delta)
                                controls = true
                            }
                        }
                    }
                )
            }
            .onPreviewKeyEvent { event ->
                if (hasError || hasNext || syncing || switching || menu != null) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.MediaRewind, Key.MediaFastForward -> {
                        if (event.type == KeyEventType.KeyDown) {
                            directionalSeek(event.key == Key.MediaFastForward)
                            controls = true
                        }
                        true
                    }
                    else -> false
                }
            }
            .onFocusChanged { rootFocused = it.isFocused }
            .focusRequester(root)
            .focusable()
            .onKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                interactions++
                if (!rootFocused || hasError || hasNext || syncing || switching || menu != null) return@onKeyEvent false
                when (event.key) {
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (pendingSeekTarget != null) {
                            commitStepSeek()
                        } else {
                            Util.handlePlayPauseButtonAction(player)
                            controls = !player.playWhenReady
                            if (!player.playWhenReady) focusControls = true
                        }
                    }
                    Key.DirectionLeft, Key.NumPadDirectionLeft -> {
                        directionalSeek(false)
                        controls = true
                    }
                    Key.DirectionRight, Key.NumPadDirectionRight -> {
                        directionalSeek(true)
                        controls = true
                    }
                    Key.DirectionUp, Key.DirectionDown -> {
                        controls = true
                        focusControls = true
                    }
                    else -> return@onKeyEvent false
                }
                true
            }
    ) {
        MediaPlayer(
            player = mediaPlayer,
            modifier = Modifier.fillMaxSize(),
            surfaceType = SURFACE_TYPE_SURFACE_VIEW,
            subtitles = {
                Subtitles(
                    player = player,
                    bottomPaddingFraction = { subtitleBottomPadding.value },
                    onBoundsPositioned = { top, bottom ->
                        subtitlesTop = top
                        subtitlesBottom = bottom
                    }
                )
            },
            artwork = null,
            showControls = controls,
            topControls = {
                PlayerTopControls(
                    player = player,
                    insets = insets,
                    audioEnabled = tracks.audio.size > 1,
                    subtitlesEnabled = tracks.text.isNotEmpty(),
                    onExit = onExit,
                    onAudio = {
                        interactions++
                        menu = Menu.Audio
                    },
                    onSubtitles = {
                        interactions++
                        menu = Menu.Subtitles
                    },
                    television = television
                )
            },
            centerControls = if (television) {
                null
            } else {
                {
                    LaunchedEffect(focusControls) {
                        if (focusControls) {
                            playFocus.requestFocus()
                            focusControls = false
                        }
                    }
                    PlayerCenterControls(
                        player = player,
                        insets = insets,
                        playFocus = playFocus,
                        onInteraction = { interactions++ },
                        onCommitSeek = commitStepSeek
                    )
                }
            },
            bottomControls = {
                if (television) {
                    LaunchedEffect(focusControls) {
                        if (focusControls) {
                            playFocus.requestFocus()
                            focusControls = false
                        }
                    }
                }
                PlayerBottomControls(
                    player = player,
                    title = title,
                    insets = insets,
                    onScrubStart = {
                        scrubbing = true
                        cancelStepSeek()
                        if (exoPlayer != null && !exoPlayer.isReleased) {
                            exoPlayer.setSeekParameters(SeekParameters.CLOSEST_SYNC)
                        }
                        interactions++
                    },
                    onScrubEnd = {
                        scrubbing = false
                        interactions++
                    },
                    modifier = Modifier.onGloballyPositioned { bottomControlsTop = it.positionInRoot().y },
                    playFocus = playFocus,
                    onInteraction = { interactions++ },
                    hasPendingSeek = { pendingSeekTarget != null },
                    onCommitSeek = commitStepSeek,
                    television = television,
                    previewPositionMs = pendingSeekTarget,
                    onDirectionalSeek = directionalSeek,
                    onCenterAction = {
                        if (pendingSeekTarget != null) {
                            commitStepSeek()
                        } else {
                            Util.handlePlayPauseButtonAction(player)
                            interactions++
                        }
                    },
                    onPointerPreview = { target ->
                        scrubbing = true
                        stepSeekSettle?.cancel()
                        stepSeekSettle = null
                        pendingSeekTarget = target
                        interactions++
                    },
                    onPointerCommit = commitDirectPosition
                )
            },
            errorOverlay = null
        )
        BufferingIndicator(
            player = if (!playbackError && !controls) player else null,
            modifier = Modifier.align(Alignment.Center)
        ) {
            LoadingIndicator()
        }
        CapturedAnimatedVisibility(
            visible = syncing,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
            enter = fadeIn(fade),
            exit = fadeOut(fade)
        ) {
            SubtitleSync(
                delayMs = subtitleDelay,
                onShift = onShiftSubtitles,
                onReset = onResetSubtitles,
                onClose = hide,
                television = television
            )
        }
        CapturedAnimatedVisibility(
            visible = next != null,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(insets.only(WindowInsetsSides.Bottom + WindowInsetsSides.End)),
            enter = fadeIn(fade),
            exit = fadeOut(fade)
        ) {
            next?.let { upcoming ->
                NextVideo(
                    name = upcoming.fileName,
                    onPlay = {
                        onStop()
                        player.stop()
                        onNext(upcoming)
                    },
                    onCancel = {
                        next = null
                        exit()
                    },
                    television = television
                )
            }
        }
        CapturedAnimatedVisibility(
            visible = frameRateNotice != null,
            modifier = Modifier
                .align(Alignment.Center)
                .windowInsetsPadding(insets),
            enter = fadeIn(fade),
            exit = fadeOut(fade)
        ) {
            frameRateNotice?.let { notice ->
                FrameRateNotice(onPlay = { notice.complete(Unit) }, television = television)
            }
        }
        CapturedAnimatedVisibility(
            visible = playbackError,
            modifier = Modifier.matchParentSize(),
            enter = fadeIn(fade),
            exit = fadeOut(fade)
        ) {
            PlaybackError(insets = insets, onRetry = onRetry, onBack = onExit, television = television)
        }
    }

    when (menu) {
        Menu.Audio -> {
            val current = tracks.audio.firstOrNull(Tracks.Group::isSelected)
            if (television) {
                TvOptionDialog<Tracks.Group?>(
                    title = stringResource(R.string.audio),
                    options = tracks.audio,
                    current = current,
                    onDismiss = { menu = null },
                    onSelect = { group -> group?.let(onSelectAudio) },
                    label = { group -> group?.let { trackName(it) }.orEmpty() }
                )
            } else {
                OptionDialog<Tracks.Group?>(
                    title = stringResource(R.string.audio),
                    options = tracks.audio,
                    current = current,
                    onDismiss = { menu = null },
                    onSelect = { group -> group?.let(onSelectAudio) },
                    label = { group -> group?.let { trackName(it) }.orEmpty() }
                )
            }
        }
        Menu.Subtitles -> {
            val current = tracks.text.firstOrNull(Tracks.Group::isSelected)
            if (television) {
                TvOptionDialog<Tracks.Group?>(
                    title = stringResource(R.string.subtitles),
                    options = listOf(null) + tracks.text,
                    current = current,
                    onDismiss = { menu = null },
                    onSelect = onSelectText,
                    label = { group -> group?.let { trackName(it) } ?: stringResource(R.string.subtitles_off) },
                    extraActionLabel = stringResource(R.string.subtitle_sync),
                    extraActionEnabled = current != null,
                    onExtraAction = {
                        menu = null
                        controls = false
                        syncing = true
                    }
                )
            } else {
                OptionDialog<Tracks.Group?>(
                    title = stringResource(R.string.subtitles),
                    options = listOf(null) + tracks.text,
                    current = current,
                    onDismiss = { menu = null },
                    onSelect = onSelectText,
                    label = { group -> group?.let { trackName(it) } ?: stringResource(R.string.subtitles_off) },
                    extraButton = {
                        TextButton(
                            onClick = {
                                menu = null
                                controls = false
                                syncing = true
                            },
                            enabled = current != null,
                            shapes = ButtonDefaults.shapes()
                        ) {
                            Text(text = stringResource(R.string.subtitle_sync))
                        }
                    }
                )
            }
        }
        null -> Unit
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OverlayAction(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    television: Boolean = isTelevision()
) {
    if (television) {
        TvOverlayIconButton(
            icon = icon,
            label = label,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled
        )
        return
    }
    val description = stringResource(label)
    ActionTooltip(label = description, position = TooltipAnchorPosition.Below) {
        FilledTonalIconButton(onClick = onClick, shapes = IconButtonDefaults.shapes(), modifier = modifier, enabled = enabled) {
            Icon(painter = painterResource(icon), contentDescription = description)
        }
    }
}

@Composable
internal fun SubtitleSync(
    delayMs: Long,
    onShift: (later: Boolean) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    television: Boolean = isTelevision()
) {
    if (television) {
        TvSubtitleSync(
            delayMs = delayMs,
            onShift = onShift,
            onReset = onReset,
            onClose = onClose,
            modifier = modifier
        )
        return
    }
    val focus = remember { FocusRequester() }
    val windowInfo = LocalWindowInfo.current
    var focusedOnWindow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { val _ = runCatching { focus.requestFocus() } }
    LaunchedEffect(windowInfo.isWindowFocused) {
        if (windowInfo.isWindowFocused && !focusedOnWindow) {
            focusedOnWindow = true
            val _ = runCatching { focus.requestFocus() }
        }
    }
    HorizontalFloatingToolbar(expanded = true, modifier = modifier) {
        BarAction(
            icon = R.drawable.ic_remove,
            label = stringResource(R.string.subtitle_sync_earlier),
            onClick = { onShift(false) }
        )
        Column(
            modifier = Modifier.padding(horizontal = ContentMargin),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = stringResource(R.string.subtitle_sync), style = MaterialTheme.typography.labelLarge)
            Text(
                text = stringResource(R.string.subtitle_sync_value, delayMs / 1000f),
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TABULAR_FIGURES)
            )
        }
        BarAction(
            icon = R.drawable.ic_add,
            label = stringResource(R.string.subtitle_sync_later),
            onClick = { onShift(true) },
            modifier = Modifier.focusRequester(focus)
        )
        BarAction(
            icon = R.drawable.ic_restart_alt,
            label = stringResource(R.string.subtitle_sync_reset),
            onClick = {
                focus.requestFocus()
                onReset()
            },
            enabled = delayMs != 0L
        )
        BarAction(
            icon = R.drawable.ic_close,
            label = stringResource(R.string.close),
            onClick = onClose
        )
    }
}

@Composable
private fun NextVideo(
    name: String,
    onPlay: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    television: Boolean = isTelevision()
) {
    val focus = remember { FocusRequester() }
    var remaining by remember { mutableIntStateOf(NEXT_COUNTDOWN_SECONDS) }
    val play by rememberUpdatedState(onPlay)
    LaunchedEffect(Unit) {
        focus.requestFocus()
        while (remaining > 0) {
            delay(1.seconds)
            remaining--
        }
        play()
    }
    if (television) {
        TvNextVideo(
            name = name,
            remaining = remaining,
            focus = focus,
            onPlay = onPlay,
            onCancel = onCancel,
            modifier = modifier
        )
        return
    }
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(ContentMargin), verticalArrangement = Arrangement.spacedBy(SmallSpacing)) {
            Text(text = stringResource(R.string.next_video), style = MaterialTheme.typography.labelLarge)
            Text(text = name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(
                text = pluralStringResource(R.plurals.next_video_in, remaining, remaining),
                style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_FIGURES),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(SmallSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(onClick = onPlay, shapes = ButtonDefaults.shapes(), modifier = Modifier.focusRequester(focus)) {
                    Text(text = stringResource(R.string.play))
                }
                TextButton(onClick = onCancel, shapes = ButtonDefaults.shapes()) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        }
    }
}

@Composable
private fun FrameRateNotice(
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    television: Boolean = isTelevision()
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    if (television) {
        TvFrameRateNotice(focus = focus, onPlay = onPlay, modifier = modifier)
        return
    }
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(ContentMargin), verticalArrangement = Arrangement.spacedBy(SmallSpacing)) {
            Text(text = stringResource(R.string.refresh_rate_changing), style = MaterialTheme.typography.titleMedium)
            Button(onClick = onPlay, shapes = ButtonDefaults.shapes(), modifier = Modifier.focusRequester(focus)) {
                Text(text = stringResource(R.string.play))
            }
        }
    }
}

@Composable
internal fun PlaybackError(
    insets: WindowInsets,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    television: Boolean = isTelevision()
) {
    if (television) {
        TvPlaybackError(insets = insets, onRetry = onRetry, onBack = onBack)
        return
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets.asPaddingValues())
        ) {
            val scrollState = rememberScrollState()
            EmptyState(
                symbol = R.drawable.ic_warning_large,
                title = stringResource(R.string.playback_failed),
                modifier = Modifier
                    .verticalScroll(scrollState, enabled = scrollState.canScrollForward || scrollState.canScrollBackward)
                    .heightIn(min = maxHeight)
            ) {
                Button(
                    onClick = onRetry,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.focusRequester(focus)
                ) {
                    Text(text = stringResource(R.string.try_again))
                }
            }
        }
        OverlayAction(
            icon = R.drawable.ic_arrow_back,
            label = R.string.back,
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(insets.only(WindowInsetsSides.Top + WindowInsetsSides.Start)),
            television = false
        )
    }
}

@Composable
internal fun PlayerTopControls(
    player: Player?,
    insets: WindowInsets,
    audioEnabled: Boolean,
    subtitlesEnabled: Boolean,
    onExit: () -> Unit,
    onAudio: () -> Unit,
    onSubtitles: () -> Unit,
    modifier: Modifier = Modifier,
    television: Boolean = isTelevision()
) {
    PlayerDefaults.TopControls(
        player = player,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(insets.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .then(if (television) Modifier.padding(2.dp) else Modifier)
    ) {
        OverlayAction(
            icon = R.drawable.ic_arrow_back,
            label = R.string.back,
            onClick = onExit,
            modifier = Modifier.align(Alignment.CenterStart),
            television = television
        )
        Row(
            modifier = Modifier.align(Alignment.CenterEnd),
            horizontalArrangement = Arrangement.spacedBy(SmallSpacing)
        ) {
            OverlayAction(
                icon = R.drawable.ic_audiotrack,
                label = R.string.audio,
                onClick = onAudio,
                enabled = audioEnabled,
                television = television
            )
            OverlayAction(
                icon = R.drawable.ic_subtitles,
                label = R.string.subtitles,
                onClick = onSubtitles,
                enabled = subtitlesEnabled,
                television = television
            )
        }
    }
}

@kotlin.OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerPlayPauseButton(
    player: Player?,
    playFocus: FocusRequester,
    onInteraction: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
    hasPendingSeek: () -> Boolean = { false },
    onCommitSeek: () -> Unit = {},
    onDirectionalSeek: ((Boolean) -> Unit)? = null
) {
    var consumedCenterCommit by remember { mutableStateOf(false) }
    PlayPauseButton(
        player = player,
        modifier = modifier
            .then(if (compact) Modifier else Modifier.size(IconButtonDefaults.mediumContainerSize()))
            .focusRequester(playFocus)
            .then(
                if (onDirectionalSeek != null) {
                    Modifier.onPreviewKeyEvent { event ->
                        when (event.key) {
                            Key.DirectionLeft, Key.NumPadDirectionLeft, Key.MediaRewind -> {
                                if (event.type == KeyEventType.KeyDown) onDirectionalSeek(false)
                                true
                            }
                            Key.DirectionRight, Key.NumPadDirectionRight, Key.MediaFastForward -> {
                                if (event.type == KeyEventType.KeyDown) onDirectionalSeek(true)
                                true
                            }
                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> when {
                                event.type == KeyEventType.KeyDown && hasPendingSeek() -> {
                                    consumedCenterCommit = true
                                    onCommitSeek()
                                    true
                                }
                                event.type == KeyEventType.KeyDown -> {
                                    consumedCenterCommit = false
                                    false
                                }
                                event.type == KeyEventType.KeyUp && consumedCenterCommit -> {
                                    consumedCenterCommit = false
                                    true
                                }
                                else -> false
                            }
                            else -> false
                        }
                    }
                } else {
                    Modifier
                }
            ),
        displayMode = SHOW_REPLAY_ON_ENDED or SHOW_RETRY_ON_ERROR,
        painter = {
            painterResource(
                when {
                    showReplay || showRetry -> R.drawable.ic_restart_alt
                    showPlay -> R.drawable.ic_play
                    else -> R.drawable.ic_pause
                }
            )
        },
        iconSize = if (compact) IconButtonDefaults.smallIconSize else IconButtonDefaults.mediumIconSize,
        shape = if (compact) IconButtonDefaults.smallRoundShape else IconButtonDefaults.mediumRoundShape,
        colors = IconButtonDefaults.filledIconButtonColors(),
        onClick = {
            onInteraction()
            onCommitSeek()
            this.onClick()
        }
    )
}

@Composable
internal fun PlayerCenterControls(
    player: Player?,
    insets: WindowInsets,
    playFocus: FocusRequester,
    onInteraction: () -> Unit,
    modifier: Modifier = Modifier,
    onCommitSeek: () -> Unit = {}
) {
    PlayerDefaults.CenterControls(
        player = player,
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal)),
        backSecondary = {},
        back = {},
        central = {
            PlayerPlayPauseButton(
                player = player,
                playFocus = playFocus,
                onInteraction = onInteraction,
                compact = false,
                onCommitSeek = onCommitSeek
            )
        },
        forward = {},
        forwardSecondary = {}
    )
}

@Composable
internal fun PlayerBottomControls(
    player: Player?,
    title: String,
    insets: WindowInsets,
    onScrubStart: () -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier,
    playFocus: FocusRequester = remember { FocusRequester() },
    onInteraction: () -> Unit = {},
    hasPendingSeek: () -> Boolean = { false },
    onCommitSeek: () -> Unit = {},
    television: Boolean = isTelevision(),
    previewPositionMs: Long? = null,
    onDirectionalSeek: (Boolean) -> Unit = {},
    onCenterAction: () -> Unit = {},
    onPointerPreview: (Long) -> Unit = {},
    onPointerCommit: (Long) -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    val bottomScheme = remember(scheme) { scheme.copy(background = scheme.scrim) }
    MaterialTheme(colorScheme = bottomScheme) {
        PlayerDefaults.BottomControls(
            player = player,
            modifier = modifier
                .fillMaxWidth()
                .padding(top = ContentMargin)
                .windowInsetsPadding(insets.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
            above = {
                Text(
                    text = title,
                    modifier = Modifier.padding(bottom = SmallSpacing),
                    style = if (television) TvMaterialTheme.typography.titleLarge else MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            left = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SmallSpacing)
                ) {
                    if (television) {
                        PlayerPlayPauseButton(
                            player = player,
                            playFocus = playFocus,
                            onInteraction = onInteraction,
                            compact = true,
                            hasPendingSeek = hasPendingSeek,
                            onCommitSeek = onCommitSeek,
                            onDirectionalSeek = onDirectionalSeek
                        )
                    }
                    if (previewPositionMs != null) {
                        Text(
                            text = Util.getStringForTime(previewPositionMs),
                            modifier = Modifier.padding(end = SmallSpacing),
                            maxLines = 1,
                            softWrap = false,
                            style = if (television) {
                                TvMaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_FIGURES)
                            } else {
                                TextStyle(fontFeatureSettings = TABULAR_FIGURES)
                            }
                        )
                    } else {
                        PositionText(player, Modifier.padding(end = SmallSpacing))
                    }
                }
            },
            progressSlider = {
                if (television) {
                    TvProgressSlider(
                        player = player,
                        previewPositionMs = previewPositionMs,
                        onDirectionalSeek = onDirectionalSeek,
                        onCenterAction = onCenterAction,
                        onPointerPreview = onPointerPreview,
                        onPointerCommit = onPointerCommit
                    )
                } else {
                    ProgressSlider(
                        player = player,
                        onValueChange = { onScrubStart() },
                        onValueChangeFinished = onScrubEnd
                    )
                }
            }
        )
    }
}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TvProgressSlider(
    player: Player?,
    previewPositionMs: Long?,
    onDirectionalSeek: (Boolean) -> Unit,
    onCenterAction: () -> Unit,
    onPointerPreview: (Long) -> Unit,
    onPointerCommit: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var sliderWidthPx by remember { mutableIntStateOf(0) }
    var pointerDragging by remember { mutableStateOf(false) }
    var pointerProgress by remember { mutableFloatStateOf(0f) }
    ProgressIndicator(player, totalTickCount = sliderWidthPx) {
        val displayProgress = when {
            pointerDragging -> pointerProgress
            previewPositionMs != null && durationMs > 0L -> (previewPositionMs.toFloat() / durationMs).coerceIn(0f, 1f)
            else -> currentPositionProgress
        }
        val sliderState = rememberSliderState(value = displayProgress)
        sliderState.value = displayProgress
        Slider(
            state = sliderState,
            onValueChange = { value ->
                pointerDragging = true
                pointerProgress = value
                onPointerPreview(progressToPosition(value))
            },
            onValueChangeFinished = {
                if (pointerDragging) {
                    val target = progressToPosition(pointerProgress)
                    pointerDragging = false
                    onPointerCommit(target)
                }
            },
            modifier = modifier
                .onPreviewKeyEvent { event ->
                    when (event.key) {
                        Key.DirectionLeft, Key.NumPadDirectionLeft, Key.MediaRewind -> {
                            if (event.type == KeyEventType.KeyDown) onDirectionalSeek(false)
                            true
                        }
                        Key.DirectionRight, Key.NumPadDirectionRight, Key.MediaFastForward -> {
                            if (event.type == KeyEventType.KeyDown) onDirectionalSeek(true)
                            true
                        }
                        Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                            if (event.type == KeyEventType.KeyDown) onCenterAction()
                            true
                        }
                        else -> false
                    }
                }
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints)
                    sliderWidthPx = minOf(placeable.width, constraints.maxWidth)
                    layout(placeable.width, placeable.height) { placeable.placeRelative(0, 0) }
                },
            enabled = changingProgressEnabled
        )
    }
}

internal fun createSubtitleView(context: Context): SubtitleView = SubtitleView(context).apply {
    setApplyEmbeddedStyles(false)
    setApplyEmbeddedFontSizes(false)
}

@Composable
private fun Subtitles(
    player: Player,
    bottomPaddingFraction: () -> Float,
    onBoundsPositioned: (top: Float, bottom: Float) -> Unit
) {
    val context = LocalContext.current
    val view = remember(context) { createSubtitleView(context) }
    val captioning: CaptioningManager? = remember(context) { context.getSystemService(CaptioningManager::class.java) }
    var style by remember(captioning) {
        mutableStateOf(captioning?.userStyle?.let(SubtitleStyle::fromCaptionStyle) ?: SubtitleStyle.DEFAULT)
    }
    var scale by remember(captioning) { mutableFloatStateOf(captioning?.fontScale ?: 1f) }
    var appliedStyle by remember(view) { mutableStateOf<SubtitleStyle?>(null) }
    var appliedScale by remember(view) { mutableFloatStateOf(Float.NaN) }
    var appliedBottomPadding by remember(view) { mutableFloatStateOf(SubtitleView.DEFAULT_BOTTOM_PADDING_FRACTION) }
    var appliedCues by remember(view) { mutableStateOf<List<Cue>?>(null) }
    DisposableEffect(captioning) {
        if (captioning == null) return@DisposableEffect onDispose {}
        val listener = object : CaptioningManager.CaptioningChangeListener() {
            override fun onUserStyleChanged(userStyle: CaptioningManager.CaptionStyle) {
                style = SubtitleStyle.fromCaptionStyle(userStyle)
            }

            override fun onFontScaleChanged(fontScale: Float) {
                scale = fontScale
            }
        }
        captioning.addCaptioningChangeListener(listener)
        style = SubtitleStyle.fromCaptionStyle(captioning.userStyle)
        scale = captioning.fontScale
        onDispose { captioning.removeCaptioningChangeListener(listener) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        captioning?.let {
            style = SubtitleStyle.fromCaptionStyle(it.userStyle)
            scale = it.fontScale
        }
    }
    val cues = rememberCuesState(player).cues
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                val top = coordinates.positionInRoot().y
                onBoundsPositioned(top, top + coordinates.size.height)
            }
    ) {
        AndroidView(
            factory = { view },
            modifier = Modifier.fillMaxSize(),
            update = {
                if (appliedStyle != style) {
                    it.setStyle(style)
                    appliedStyle = style
                }
                if (appliedScale != scale) {
                    it.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * scale)
                    appliedScale = scale
                }
                val fraction = bottomPaddingFraction()
                if (appliedBottomPadding != fraction) {
                    it.setBottomPaddingFraction(fraction)
                    appliedBottomPadding = fraction
                }
                if (appliedCues !== cues) {
                    it.setCues(cues)
                    appliedCues = cues
                }
            }
        )
    }
}

@Composable
private fun trackName(group: Tracks.Group): String {
    val resources = LocalResources.current
    val provider = remember(resources) { DefaultTrackNameProvider(resources) }
    val format = group.getTrackFormat(0)
    val name = provider.getTrackName(format)
    return format.label?.takeIf { it.isNotBlank() && it !in name }?.let { resources.getString(R.string.track_label, name, it) } ?: name
}
