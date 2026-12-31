@file:OptIn(UnstableApi::class, ExperimentalApi::class)

package com.vasilispngs.videoplayer.ui

import androidx.annotation.DrawableRes
import androidx.annotation.OptIn
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.ui.compose.indicators.ProgressIndicator
import androidx.media3.ui.compose.material3.PlayerDefaults
import androidx.media3.ui.compose.material3.buttons.PlayPauseButton
import androidx.media3.ui.compose.material3.indicator.PositionText
import androidx.media3.ui.compose.material3.indicator.ProgressSlider
import androidx.media3.ui.compose.state.SHOW_REPLAY_ON_ENDED
import androidx.media3.ui.compose.state.SHOW_RETRY_ON_ERROR
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.ui.components.ActionTooltip
import com.vasilispngs.videoplayer.ui.components.ContentMargin
import com.vasilispngs.videoplayer.ui.components.SmallSpacing
import com.vasilispngs.videoplayer.ui.components.TABULAR_FIGURES
import com.vasilispngs.videoplayer.ui.components.TV_BUTTON_FOCUS_SCALE
import com.vasilispngs.videoplayer.ui.components.isTelevision
import com.vasilispngs.videoplayer.ui.components.tvFocusScale

@Composable
internal fun OverlayAction(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    television: Boolean = isTelevision()
) {
    val description = stringResource(label)
    ActionTooltip(label = description, tooltipAbove = false) {
        FilledTonalIconButton(
            onClick = onClick,
            shapes = IconButtonDefaults.shapes(),
            modifier = modifier
                .focusProperties { canFocus = enabled }
                .tvFocusScale(enabled = television, focusedScale = TV_BUTTON_FOCUS_SCALE),
            enabled = enabled
        ) {
            Icon(painter = painterResource(icon), contentDescription = description)
        }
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
            .tvFocusScale(enabled = compact, focusedScale = TV_BUTTON_FOCUS_SCALE)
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
                    style = MaterialTheme.typography.titleLarge,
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
                            style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_FIGURES)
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
