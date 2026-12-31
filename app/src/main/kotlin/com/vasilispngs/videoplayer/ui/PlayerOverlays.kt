@file:OptIn(UnstableApi::class)

package com.vasilispngs.videoplayer.ui

import android.content.Context
import android.view.accessibility.CaptioningManager
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.Player
import androidx.media3.common.text.Cue
import androidx.media3.common.text.SubtitleStyle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.SubtitleView
import androidx.media3.ui.compose.state.rememberCuesState
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.ui.components.BarAction
import com.vasilispngs.videoplayer.ui.components.ContentMargin
import com.vasilispngs.videoplayer.ui.components.EmptyState
import com.vasilispngs.videoplayer.ui.components.SmallSpacing
import com.vasilispngs.videoplayer.ui.components.TABULAR_FIGURES
import com.vasilispngs.videoplayer.ui.components.TV_BUTTON_FOCUS_SCALE
import com.vasilispngs.videoplayer.ui.components.isTelevision
import com.vasilispngs.videoplayer.ui.components.requestFocusSafely
import com.vasilispngs.videoplayer.ui.components.tvFocusScale
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

private const val NEXT_COUNTDOWN_SECONDS = 10

@kotlin.OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SubtitleSync(
    delayMs: Long,
    onShift: (later: Boolean) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    television: Boolean = isTelevision()
) {
    val focus = remember { FocusRequester() }
    val windowInfo = LocalWindowInfo.current
    var focusedOnWindow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { focus.requestFocusSafely() }
    LaunchedEffect(windowInfo.isWindowFocused) {
        if (windowInfo.isWindowFocused && !focusedOnWindow) {
            focusedOnWindow = true
            focus.requestFocusSafely()
        }
    }
    HorizontalFloatingToolbar(expanded = true, modifier = modifier) {
        BarAction(
            icon = R.drawable.ic_remove,
            label = stringResource(R.string.subtitle_sync_earlier),
            onClick = { onShift(false) },
            modifier = Modifier.tvFocusScale(enabled = television, focusedScale = TV_BUTTON_FOCUS_SCALE)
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
            modifier = Modifier
                .focusRequester(focus)
                .tvFocusScale(enabled = television, focusedScale = TV_BUTTON_FOCUS_SCALE)
        )
        BarAction(
            icon = R.drawable.ic_restart_alt,
            label = stringResource(R.string.subtitle_sync_reset),
            onClick = {
                focus.requestFocusSafely()
                onReset()
            },
            enabled = delayMs != 0L,
            modifier = Modifier
                .focusProperties { canFocus = delayMs != 0L }
                .tvFocusScale(enabled = television, focusedScale = TV_BUTTON_FOCUS_SCALE)
        )
        BarAction(
            icon = R.drawable.ic_close,
            label = stringResource(R.string.close),
            onClick = onClose,
            modifier = Modifier.tvFocusScale(enabled = television, focusedScale = TV_BUTTON_FOCUS_SCALE)
        )
    }
}

@Composable
internal fun NextVideo(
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
        focus.requestFocusSafely()
        while (remaining > 0) {
            delay(1.seconds)
            remaining--
        }
        play()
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
                Button(
                    onClick = onPlay,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .focusRequester(focus)
                        .tvFocusScale(enabled = television, focusedScale = TV_BUTTON_FOCUS_SCALE)
                ) {
                    Text(text = stringResource(R.string.play))
                }
                TextButton(
                    onClick = onCancel,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.tvFocusScale(enabled = television, focusedScale = TV_BUTTON_FOCUS_SCALE)
                ) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        }
    }
}

@Composable
internal fun FrameRateNotice(
    onPlay: () -> Unit,
    modifier: Modifier = Modifier,
    television: Boolean = isTelevision()
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocusSafely() }
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(ContentMargin), verticalArrangement = Arrangement.spacedBy(SmallSpacing)) {
            Text(text = stringResource(R.string.refresh_rate_changing), style = MaterialTheme.typography.titleMedium)
            Button(
                onClick = onPlay,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .focusRequester(focus)
                    .tvFocusScale(enabled = television, focusedScale = TV_BUTTON_FOCUS_SCALE)
            ) {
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
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocusSafely() }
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
                    modifier = Modifier
                        .focusRequester(focus)
                        .tvFocusScale(enabled = television, focusedScale = TV_BUTTON_FOCUS_SCALE)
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
            television = television
        )
    }
}

internal fun createSubtitleView(context: Context): SubtitleView = SubtitleView(context).apply {
    setApplyEmbeddedStyles(false)
    setApplyEmbeddedFontSizes(false)
}

@Composable
internal fun Subtitles(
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
