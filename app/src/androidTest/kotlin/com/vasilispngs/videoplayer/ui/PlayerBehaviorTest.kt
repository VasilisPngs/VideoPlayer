@file:OptIn(UnstableApi::class)

package com.vasilispngs.videoplayer.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Looper
import android.os.SystemClock
import android.text.SpannableString
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.CaptioningManager
import androidx.activity.ComponentActivity
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import androidx.media3.common.text.Cue
import androidx.media3.common.text.CueGroup
import androidx.media3.common.text.SubtitleStyle
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.SubtitleView
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.data.Entry
import com.vasilispngs.videoplayer.data.Kind
import com.vasilispngs.videoplayer.data.Playback
import com.vasilispngs.videoplayer.data.ThemeMode
import com.vasilispngs.videoplayer.data.Thumbnails
import com.vasilispngs.videoplayer.data.Volume
import com.vasilispngs.videoplayer.player.SubtitleDelay
import com.vasilispngs.videoplayer.player.buildPlayer
import com.vasilispngs.videoplayer.ui.theme.VideoPlayerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File
import kotlin.math.abs

class PlayerBehaviorTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun tvModeHidesStepButtonsAndCoalescesDpadSeekWithImmediatePreview() {
        val player = RecordingPlayer(positionMs = POSITION_MS, durationMs = DURATION_MS)
        setPlayerContent(player, television = true, keyboardMode = true, stepSeekSettleMs = MANUAL_COMMIT_SETTLE_MS)
        compose.waitForIdle()

        compose.onNode(isFocused()).performKeyInput {
            pressKey(Key.DirectionRight)
            pressKey(Key.DirectionRight)
            pressKey(Key.DirectionRight)
            pressKey(Key.DirectionRight)
        }
        compose.waitForIdle()

        compose.onNodeWithText("31:00").assertIsDisplayed()
        compose.onNodeWithContentDescription("Skip back", substring = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Skip forward", substring = true).assertDoesNotExist()
        val pause = compose.onNodeWithContentDescription("Pause").assertIsDisplayed()
        val slider = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
        val rootBounds = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val pauseBounds = pause.fetchSemanticsNode().boundsInRoot
        val sliderBounds = slider.fetchSemanticsNode().boundsInRoot
        assertTrue(abs(pauseBounds.center.y - sliderBounds.center.y) < pauseBounds.height)
        assertTrue(pauseBounds.top > rootBounds.center.y)
        assertTrue(player.seeks.isEmpty())

        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionCenter) }
        compose.waitForIdle()

        assertEquals(listOf(POSITION_MS + 60_000L), player.seeks)
        assertTrue(player.playing)
    }

    @Test
    fun tvProgressBarUsesFixedStepsInsteadOfPercentJumps() {
        val subtitleTracks = Tracks(
            listOf(
                Tracks.Group(
                    TrackGroup(Format.Builder().setSampleMimeType(MimeTypes.APPLICATION_SUBRIP).setLanguage("en").build()),
                    false,
                    intArrayOf(C.FORMAT_HANDLED),
                    booleanArrayOf(false)
                )
            )
        )
        val player = RecordingPlayer(positionMs = POSITION_MS, durationMs = DURATION_MS, tracks = subtitleTracks)
        setPlayerContent(player, television = true, keyboardMode = true, stepSeekSettleMs = MANUAL_COMMIT_SETTLE_MS)
        compose.waitForIdle()

        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        val pause = compose.onNodeWithContentDescription("Pause").assertIsFocused()

        pause.performKeyInput { pressKey(Key.DirectionRight) }
        compose.waitForIdle()
        compose.onNodeWithText("30:10").assertIsDisplayed()
        assertTrue(player.seeks.isEmpty())

        pause.performKeyInput { pressKey(Key.DirectionCenter) }
        compose.waitForIdle()
        assertEquals(listOf(POSITION_MS + 10_000L), player.seeks)
        assertTrue(player.playing)

        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionUp) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Back").assertIsFocused()

        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionRight) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Subtitles").assertIsFocused()

        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        val slider = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
        slider.assertIsFocused()

        slider.performKeyInput { pressKey(Key.DirectionRight) }
        compose.waitForIdle()
        compose.onNodeWithText("30:20").assertIsDisplayed()
        assertEquals(listOf(POSITION_MS + 10_000L), player.seeks)

        slider.performKeyInput { pressKey(Key.DirectionCenter) }
        compose.waitForIdle()
        assertEquals(listOf(POSITION_MS + 10_000L, POSITION_MS + 20_000L), player.seeks)
        assertTrue(player.playing)
    }

    @Test
    fun tvBackCancelsPendingSeekWithoutSeeking() {
        val player = RecordingPlayer(positionMs = POSITION_MS, durationMs = DURATION_MS)
        setPlayerContent(player, television = true, keyboardMode = true)
        compose.waitForIdle()

        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionLeft) }
        compose.waitForIdle()
        compose.onNodeWithText("29:50").assertIsDisplayed()
        assertTrue(player.seeks.isEmpty())

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        SystemClock.sleep(500L)
        compose.waitForIdle()

        assertTrue(player.seeks.isEmpty())
    }

    @Test
    fun frameRateSwitchPauseDoesNotShowControlsOverNotice() {
        val player = RecordingPlayer(positionMs = POSITION_MS, durationMs = DURATION_MS)
        var switching by mutableStateOf(false)
        setPlayerContent(
            player = player,
            television = true,
            keyboardMode = true,
            isFrameRateSwitching = { switching }
        )
        compose.waitForIdle()

        compose.runOnUiThread {
            switching = true
            player.playWhenReady = false
        }
        compose.waitForIdle()

        assertFalse(player.playing)
        compose.onNodeWithContentDescription("Play").assertDoesNotExist()
        compose.onNodeWithContentDescription("Pause").assertDoesNotExist()
    }

    @Test
    fun phoneModeHidesStepButtonsAndSeeksWithEdgeDoubleTap() {
        val player = RecordingPlayer(positionMs = POSITION_MS, durationMs = DURATION_MS)
        setPlayerContent(player, television = false, keyboardMode = false)
        compose.waitForIdle()

        compose.onRoot().performTouchInput {
            doubleClick(Offset(width * 0.85f, height * 0.5f))
        }
        compose.waitForIdle()

        compose.onNodeWithText("30:10").assertIsDisplayed()
        val pause = compose.onNodeWithContentDescription("Pause").assertIsDisplayed()
        val slider = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
        val rootBounds = compose.onRoot().fetchSemanticsNode().boundsInRoot
        val pauseBounds = pause.fetchSemanticsNode().boundsInRoot
        val sliderBounds = slider.fetchSemanticsNode().boundsInRoot
        assertTrue(abs(pauseBounds.center.y - rootBounds.center.y) < pauseBounds.height)
        assertTrue(pauseBounds.bottom < sliderBounds.top)
        compose.onNodeWithContentDescription("Skip back", substring = true).assertDoesNotExist()
        compose.onNodeWithContentDescription("Skip forward", substring = true).assertDoesNotExist()
        assertTrue(player.seeks.isEmpty())

        compose.waitUntil(timeoutMillis = 3_000L) { player.seeks.isNotEmpty() }
        assertEquals(listOf(POSITION_MS + 10_000L), player.seeks)
    }

    @Test
    fun realExoPlayerPlaysAndSeeksOnTvWithoutScrubbingModeOrFractionalTolerance() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val mediaFile = File(compose.activity.cacheDir, "seek_test.mp4")
        instrumentation.context.assets.open("seek_test.mp4").use { input ->
            mediaFile.outputStream().use { output -> input.copyTo(output) }
        }
        lateinit var exoPlayer: ExoPlayer
        compose.runOnUiThread {
            exoPlayer = buildPlayer(compose.activity, SubtitleDelay()).apply {
                setMediaItem(MediaItem.fromUri(Uri.fromFile(mediaFile)))
                playWhenReady = true
                prepare()
            }
        }
        try {
            setPlayerContent(exoPlayer, television = true, keyboardMode = true, stepSeekSettleMs = MANUAL_COMMIT_SETTLE_MS)
            compose.waitUntil(timeoutMillis = 10_000L) {
                var ready = false
                compose.runOnUiThread { ready = exoPlayer.playbackState == Player.STATE_READY && exoPlayer.duration > 0L }
                ready
            }

            compose.onNode(isFocused()).performKeyInput {
                pressKey(Key.DirectionRight)
                pressKey(Key.DirectionRight)
            }
            compose.waitForIdle()

            compose.runOnUiThread {
                assertFalse(exoPlayer.isScrubbingModeEnabled)
                assertNull(exoPlayer.scrubbingModeParameters.fractionalSeekToleranceBefore)
                assertNull(exoPlayer.scrubbingModeParameters.fractionalSeekToleranceAfter)
            }

            compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionCenter) }
            var afterForward = 0L
            compose.waitUntil(timeoutMillis = 10_000L) {
                var sought = false
                compose.runOnUiThread {
                    afterForward = exoPlayer.currentPosition
                    sought = exoPlayer.playbackState == Player.STATE_READY && afterForward >= 15_000L
                }
                sought
            }

            compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionLeft) }
            compose.waitForIdle()
            compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionCenter) }
            compose.waitUntil(timeoutMillis = 10_000L) {
                var rewound = false
                compose.runOnUiThread {
                    rewound = exoPlayer.playbackState == Player.STATE_READY && exoPlayer.currentPosition < afterForward - 5_000L
                }
                rewound
            }

            compose.runOnUiThread {
                assertNull(exoPlayer.playerError)
                assertFalse(exoPlayer.isScrubbingModeEnabled)
                assertNull(exoPlayer.scrubbingModeParameters.fractionalSeekToleranceBefore)
                assertNull(exoPlayer.scrubbingModeParameters.fractionalSeekToleranceAfter)
            }
        } finally {
            compose.runOnUiThread { exoPlayer.release() }
            mediaFile.delete()
        }
    }

    @Test
    fun folderRestoresFocusToReturnedEpisode() {
        val entries = (1..4).map { index ->
            Entry(
                name = "Episode $index.mkv",
                uri = "file:///storage/usb/Series/Episode%20$index.mkv".toUri(),
                kind = Kind.Video,
                size = 1_000_000L * index
            )
        }
        var returnedUri by mutableStateOf<String?>(null)
        val thumbnails = Thumbnails(InstrumentationRegistry.getInstrumentation().targetContext)

        compose.setContent {
            val inputModeManager = LocalInputModeManager.current
            LaunchedEffect(Unit) {
                inputModeManager.requestInputMode(InputMode.Keyboard)
            }
            VideoPlayerTheme(darkTheme = true) {
                FolderContent(
                    title = "Series",
                    listing = Listing.Loaded(entries),
                    thumbnails = thumbnails,
                    onOpen = {},
                    onBack = {},
                    returnedUri = returnedUri,
                    onReturnedUriConsumed = { returnedUri = null }
                )
            }
        }

        compose.waitForIdle()
        returnedUri = entries[2].uri.toString()
        compose.waitForIdle()
        compose.onNodeWithText("Episode 3.mkv").assertIsFocused()
    }

    @Test
    fun folderDisablesScrollingWhenEntriesFitAndEnablesWhenOverflowing() {
        fun entries(count: Int) = (1..count).map { index ->
            Entry(
                name = "Episode $index.mkv",
                uri = "file:///storage/usb/Series/Episode%20$index.mkv".toUri(),
                kind = Kind.Video,
                size = 1_000_000L * index
            )
        }
        var listing by mutableStateOf<Listing>(Listing.Loaded(entries(2)))
        val thumbnails = Thumbnails(InstrumentationRegistry.getInstrumentation().targetContext)

        compose.setContent {
            VideoPlayerTheme(darkTheme = true) {
                FolderContent(
                    title = "Series",
                    listing = listing,
                    thumbnails = thumbnails,
                    onOpen = {},
                    onBack = {}
                )
            }
        }

        compose.waitForIdle()
        compose.onNode(hasScrollAction()).assertDoesNotExist()

        listing = Listing.Loaded(entries(40))
        compose.waitForIdle()
        compose.onNode(hasScrollAction()).assertExists()

        listing = Listing.Loaded(entries(2))
        compose.waitForIdle()
        compose.onNode(hasScrollAction()).assertDoesNotExist()
    }

    @Test
    fun tvHomeUsesMaterialExpressiveRailAndCards() {
        val thumbnails = Thumbnails(InstrumentationRegistry.getInstrumentation().targetContext)
        val volume = Volume("SanDisk", "file:///storage/usb".toUri())
        val playback = Playback(
            uri = "file:///storage/usb/Movie.mkv",
            size = 4_000_000_000L,
            positionMs = POSITION_MS,
            durationMs = DURATION_MS
        )
        var opened: Screen? = null
        var settingsOpened = false

        compose.setContent {
            val inputModeManager = LocalInputModeManager.current
            LaunchedEffect(Unit) {
                inputModeManager.requestInputMode(InputMode.Keyboard)
            }
            VideoPlayerTheme(darkTheme = true) {
                HomeContent(
                    volumes = listOf(volume),
                    inProgress = listOf(playback),
                    allFiles = true,
                    onAllFiles = null,
                    thumbnails = thumbnails,
                    listState = rememberLazyListState(),
                    barState = rememberTopAppBarState(),
                    focus = remember { FocusRequester() },
                    onOpen = { opened = it },
                    onSettings = { settingsOpened = true },
                    television = true
                )
            }
        }

        compose.waitForIdle()
        compose.onNodeWithText("Movie.mkv").assertIsDisplayed()
        compose.onNodeWithText("SanDisk").performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(Screen.Folder(volume.uri.toString(), volume.name), opened)

        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionLeft) }
        compose.waitForIdle()
        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        assertTrue(settingsOpened)
    }

    @Test
    fun tvDpadReachesSelfUpdateSnackbarAndThemeDialog() {
        val thumbnails = Thumbnails(InstrumentationRegistry.getInstrumentation().targetContext)
        val volume = Volume("SanDisk", "file:///storage/usb".toUri())
        var onSettings by mutableStateOf(false)
        var theme by mutableStateOf(ThemeMode.System)
        var updateTriggered = false

        compose.setContent {
            val inputModeManager = LocalInputModeManager.current
            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(Unit) {
                inputModeManager.requestInputMode(InputMode.Keyboard)
                val result = snackbarHostState.showSnackbar(
                    message = compose.activity.getString(R.string.self_update_available),
                    actionLabel = compose.activity.getString(R.string.self_update_action),
                    duration = SnackbarDuration.Indefinite
                )
                if (result == SnackbarResult.ActionPerformed) updateTriggered = true
            }
            VideoPlayerTheme(darkTheme = true) {
                if (onSettings) {
                    SettingsContent(
                        themeMode = theme,
                        listState = rememberLazyListState(),
                        barState = rememberTopAppBarState(),
                        focus = remember { FocusRequester() },
                        onSubtitles = null,
                        onThemeMode = { theme = it },
                        snackbarHostState = snackbarHostState,
                        television = true
                    )
                } else {
                    HomeContent(
                        volumes = listOf(volume),
                        inProgress = emptyList(),
                        allFiles = true,
                        onAllFiles = null,
                        thumbnails = thumbnails,
                        listState = rememberLazyListState(),
                        barState = rememberTopAppBarState(),
                        focus = remember { FocusRequester() },
                        onOpen = {},
                        onSettings = { onSettings = true },
                        snackbarHostState = snackbarHostState,
                        television = true
                    )
                }
            }
        }

        compose.waitForIdle()
        compose.onNodeWithText(compose.activity.getString(R.string.self_update_action)).assertIsDisplayed()
        compose.onNodeWithText("SanDisk").assertIsFocused()
        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionCenter) }
        compose.waitForIdle()
        assertTrue(updateTriggered)

        compose.onNode(
            hasText(compose.activity.getString(R.string.settings)) and hasClickAction()
        ).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText(compose.activity.getString(R.string.theme)).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNode(
            hasText(compose.activity.getString(R.string.theme_system)) and isSelected() and isFocused()
        ).assertExists()
        compose.onNodeWithText(compose.activity.getString(R.string.theme_dark)).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithText(compose.activity.getString(R.string.ok)).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(ThemeMode.Dark, theme)
    }

    @Test
    fun tvEmptyHomeFocusesHomeRailItemWithoutOpeningSettings() {
        val thumbnails = Thumbnails(InstrumentationRegistry.getInstrumentation().targetContext)
        var settingsOpened = false

        compose.setContent {
            val inputModeManager = LocalInputModeManager.current
            LaunchedEffect(Unit) {
                inputModeManager.requestInputMode(InputMode.Keyboard)
            }
            VideoPlayerTheme(darkTheme = true) {
                HomeContent(
                    volumes = emptyList(),
                    inProgress = emptyList(),
                    allFiles = true,
                    onAllFiles = null,
                    thumbnails = thumbnails,
                    listState = rememberLazyListState(),
                    barState = rememberTopAppBarState(),
                    focus = remember { FocusRequester() },
                    onOpen = {},
                    onSettings = { settingsOpened = true },
                    television = true
                )
            }
        }

        compose.waitForIdle()
        assertFalse(settingsOpened)
        compose.onNodeWithText(compose.activity.getString(R.string.usb_empty)).assertIsDisplayed()
        compose.onNode(
            hasText(compose.activity.getString(R.string.home)) and isFocused()
        ).assertExists()

        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        assertTrue(settingsOpened)
    }

    @Test
    fun tvPlaybackErrorRetryRestoresRemoteFocus() {
        val player = RecordingPlayer(positionMs = POSITION_MS, durationMs = DURATION_MS)
        var failure by mutableStateOf(true)

        compose.setContent {
            val inputModeManager = LocalInputModeManager.current
            LaunchedEffect(Unit) {
                inputModeManager.requestInputMode(InputMode.Keyboard)
            }
            VideoPlayerTheme(darkTheme = true) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.scrim,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    PlayerContent(
                        player = player,
                        title = "Movie.mkv",
                        subtitleDelay = 0L,
                        nextUri = { null },
                        failure = failure,
                        frameRateNotice = null,
                        pausedOnResume = false,
                        onShiftSubtitles = {},
                        onResetSubtitles = {},
                        onSelectAudio = {},
                        onSelectText = {},
                        onStop = {},
                        onRetry = { failure = false },
                        onExit = {},
                        onNext = {},
                        television = true,
                        stepSeekSettleMs = MANUAL_COMMIT_SETTLE_MS
                    )
                }
            }
        }

        compose.waitForIdle()
        compose.onNodeWithText(compose.activity.getString(R.string.try_again)).assertIsFocused()
        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionCenter) }
        compose.waitForIdle()
        assertFalse(failure)

        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionRight) }
        compose.waitForIdle()
        compose.onNodeWithText("30:10").assertIsDisplayed()
    }

    @Test
    fun subtitlesIgnoreEmbeddedStylesAndApplyUserStyle() {
        val text = "Sample subtitle"
        val userStyle = SubtitleStyle.Builder()
            .setForegroundColor(Color.YELLOW)
            .setBackgroundColor(Color.TRANSPARENT)
            .setWindowColor(Color.TRANSPARENT)
            .setEdgeType(SubtitleStyle.EDGE_TYPE_OUTLINE)
            .setEdgeColor(Color.BLUE)
            .build()
        lateinit var embeddedBitmap: Bitmap
        lateinit var plainBitmap: Bitmap
        compose.runOnUiThread {
            embeddedBitmap = renderSubtitle(compose.activity, userStyle, 1.5f, styledCue(text), 640, 240)
            plainBitmap = renderSubtitle(compose.activity, userStyle, 1.5f, Cue.Builder().setText(text).build(), 640, 240)
        }
        try {
            assertTrue(embeddedBitmap.sameAs(plainBitmap))
            val pixels = IntArray(embeddedBitmap.width * embeddedBitmap.height)
            embeddedBitmap.getPixels(pixels, 0, embeddedBitmap.width, 0, 0, embeddedBitmap.width, embeddedBitmap.height)
            assertTrue(pixels.any { it == Color.YELLOW })
            assertTrue(pixels.any { it == Color.BLUE })
            assertFalse(pixels.any { it == Color.RED || it == Color.GREEN || it == Color.MAGENTA })
        } finally {
            embeddedBitmap.recycle()
            plainBitmap.recycle()
        }

        val player = RecordingPlayer(
            positionMs = POSITION_MS,
            durationMs = DURATION_MS,
            cues = listOf(styledCue(text))
        )
        setPlayerContent(
            player = player,
            television = true,
            keyboardMode = true,
            modifier = Modifier.size(320.dp, 180.dp)
        )
        compose.waitForIdle()
        compose.waitUntil(timeoutMillis = 5_000L) {
            var ready = false
            compose.runOnUiThread {
                val view = findSubtitleView(compose.activity.window.decorView)
                ready = view != null && view.width > 0 && view.height > 0
            }
            ready
        }

        lateinit var liveBitmap: Bitmap
        lateinit var expectedBitmap: Bitmap
        lateinit var emptyBitmap: Bitmap
        compose.runOnUiThread {
            val view = checkNotNull(findSubtitleView(compose.activity.window.decorView))
            val captioning = compose.activity.getSystemService(CaptioningManager::class.java)
            val expectedStyle = captioning?.userStyle?.let(SubtitleStyle::fromCaptionStyle) ?: SubtitleStyle.DEFAULT
            val expectedScale = captioning?.fontScale ?: 1f
            liveBitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(liveBitmap))
            expectedBitmap = renderSubtitle(
                compose.activity,
                expectedStyle,
                expectedScale,
                Cue.Builder().setText(text).build(),
                view.width,
                view.height
            )
            emptyBitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        }
        try {
            assertFalse(liveBitmap.sameAs(emptyBitmap))
            assertTrue(liveBitmap.sameAs(expectedBitmap))
        } finally {
            liveBitmap.recycle()
            expectedBitmap.recycle()
            emptyBitmap.recycle()
        }
    }

    private fun styledCue(text: String): Cue {
        val styled = SpannableString(text).apply {
            setSpan(ForegroundColorSpan(Color.RED), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(BackgroundColorSpan(Color.GREEN), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(StyleSpan(Typeface.BOLD_ITALIC), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(UnderlineSpan(), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(TypefaceSpan("serif"), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(AbsoluteSizeSpan(12), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(RelativeSizeSpan(0.4f), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return Cue.Builder()
            .setText(styled)
            .setTextSize(0.25f, Cue.TEXT_SIZE_TYPE_FRACTIONAL_IGNORE_PADDING)
            .setWindowColor(Color.MAGENTA)
            .build()
    }

    private fun renderSubtitle(
        context: Context,
        style: SubtitleStyle,
        scale: Float,
        cue: Cue,
        width: Int,
        height: Int
    ): Bitmap {
        val view = createSubtitleView(context).apply {
            setStyle(style)
            setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * scale)
            setCues(listOf(cue))
            measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
            )
            layout(0, 0, width, height)
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        return bitmap
    }

    private fun findSubtitleView(root: View): SubtitleView? {
        if (root is SubtitleView) return root
        if (root is ViewGroup) {
            for (index in 0 until root.childCount) {
                findSubtitleView(root.getChildAt(index))?.let { return it }
            }
        }
        return null
    }

    private fun setPlayerContent(
        player: Player,
        television: Boolean,
        keyboardMode: Boolean,
        stepSeekSettleMs: Long = STEP_SEEK_SETTLE_MS,
        modifier: Modifier = Modifier.fillMaxSize(),
        isFrameRateSwitching: () -> Boolean = { false }
    ) {
        compose.setContent {
            if (keyboardMode) {
                val inputModeManager = LocalInputModeManager.current
                LaunchedEffect(Unit) {
                    inputModeManager.requestInputMode(InputMode.Keyboard)
                }
            }
            VideoPlayerTheme(darkTheme = true) {
                Surface(
                    modifier = modifier,
                    color = MaterialTheme.colorScheme.scrim,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    PlayerContent(
                        player = player,
                        title = "Movie.mkv",
                        subtitleDelay = 0L,
                        nextUri = { null },
                        failure = false,
                        frameRateNotice = null,
                        pausedOnResume = false,
                        onShiftSubtitles = {},
                        onResetSubtitles = {},
                        onSelectAudio = {},
                        onSelectText = {},
                        onStop = {},
                        onRetry = {},
                        onExit = {},
                        onNext = {},
                        television = television,
                        stepSeekSettleMs = stepSeekSettleMs,
                        isFrameRateSwitching = isFrameRateSwitching
                    )
                }
            }
        }
    }

    private class RecordingPlayer(
        private var positionMs: Long,
        private val durationMs: Long,
        private val cues: List<Cue> = emptyList(),
        private val tracks: Tracks = Tracks.EMPTY
    ) : SimpleBasePlayer(Looper.getMainLooper()) {
        var playing = true
            private set

        val seeks = mutableListOf<Long>()

        override fun getState(): State = State.Builder()
            .setAvailableCommands(
                Player.Commands.Builder()
                    .addAll(
                        Player.COMMAND_PLAY_PAUSE,
                        Player.COMMAND_GET_TIMELINE,
                        Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
                        Player.COMMAND_GET_TRACKS,
                        Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM,
                        Player.COMMAND_GET_TEXT
                    )
                    .build()
            )
            .setPlayWhenReady(playing, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(Player.STATE_READY)
            .setSeekBackIncrementMs(SEEK_INCREMENT_MS)
            .setSeekForwardIncrementMs(SEEK_INCREMENT_MS)
            .setCurrentCues(CueGroup(cues, 0L))
            .setPlaylist(
                listOf(
                    MediaItemData.Builder("recording")
                        .setDurationUs(durationMs * 1_000L)
                        .setIsSeekable(true)
                        .setTracks(tracks)
                        .build()
                )
            )
            .setContentPositionMs(PositionSupplier.getConstant(positionMs))
            .build()

        override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
            playing = playWhenReady
            return Futures.immediateVoidFuture()
        }

        override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
            this.positionMs = positionMs.coerceIn(0L, durationMs)
            seeks += this.positionMs
            return Futures.immediateVoidFuture()
        }
    }

    private companion object {
        const val POSITION_MS = 1_800_000L
        const val DURATION_MS = 7_200_000L
        const val SEEK_INCREMENT_MS = 10_000L
        const val MANUAL_COMMIT_SETTLE_MS = 5_000L
    }
}
