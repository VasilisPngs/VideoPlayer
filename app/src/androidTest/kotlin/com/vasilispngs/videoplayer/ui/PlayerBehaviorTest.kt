@file:OptIn(UnstableApi::class)

package com.vasilispngs.videoplayer.ui

import android.net.Uri
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.annotation.OptIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.platform.app.InstrumentationRegistry
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.vasilispngs.videoplayer.data.Entry
import com.vasilispngs.videoplayer.data.Kind
import com.vasilispngs.videoplayer.data.Thumbnails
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
        compose.onNodeWithContentDescription("Pause").assertIsDisplayed()
        assertTrue(player.seeks.isEmpty())

        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionCenter) }
        compose.waitForIdle()

        assertEquals(listOf(POSITION_MS + 60_000L), player.seeks)
        assertTrue(player.playing)
    }

    @Test
    fun tvProgressBarUsesFixedStepsInsteadOfPercentJumps() {
        val player = RecordingPlayer(positionMs = POSITION_MS, durationMs = DURATION_MS)
        setPlayerContent(player, television = true, keyboardMode = true, stepSeekSettleMs = MANUAL_COMMIT_SETTLE_MS)
        compose.waitForIdle()

        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Pause").assertIsFocused()

        compose.onNode(isFocused()).performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        val slider = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
        slider.assertIsFocused()

        slider.performKeyInput { pressKey(Key.DirectionRight) }
        compose.waitForIdle()
        compose.onNodeWithText("30:10").assertIsDisplayed()
        assertTrue(player.seeks.isEmpty())

        slider.performKeyInput { pressKey(Key.DirectionCenter) }
        compose.waitForIdle()
        assertEquals(listOf(POSITION_MS + 10_000L), player.seeks)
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
    fun phoneModeHidesStepButtonsAndSeeksWithEdgeDoubleTap() {
        val player = RecordingPlayer(positionMs = POSITION_MS, durationMs = DURATION_MS)
        setPlayerContent(player, television = false, keyboardMode = false)
        compose.waitForIdle()

        compose.onRoot().performTouchInput {
            doubleClick(Offset(width * 0.85f, height * 0.5f))
        }
        compose.waitForIdle()

        compose.onNodeWithText("30:10").assertIsDisplayed()
        compose.onNodeWithContentDescription("Pause").assertIsDisplayed()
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

    private fun setPlayerContent(
        player: Player,
        television: Boolean,
        keyboardMode: Boolean,
        stepSeekSettleMs: Long? = null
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
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.scrim,
                    contentColor = MaterialTheme.colorScheme.onSurface
                ) {
                    if (stepSeekSettleMs != null) {
                        PlayerContent(
                            player = player,
                            title = "Movie.mkv",
                            subtitleDelay = 0L,
                            nextUri = { null },
                            failure = null,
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
                            stepSeekSettleMs = stepSeekSettleMs
                        )
                    } else {
                        PlayerContent(
                            player = player,
                            title = "Movie.mkv",
                            subtitleDelay = 0L,
                            nextUri = { null },
                            failure = null,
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
                            television = television
                        )
                    }
                }
            }
        }
    }

    private class RecordingPlayer(
        private var positionMs: Long,
        private val durationMs: Long
    ) : SimpleBasePlayer(Looper.getMainLooper()) {
        var playing = true
            private set

        val seeks = mutableListOf<Long>()

        override fun getState(): State = State.Builder()
            .setAvailableCommands(
                Player.Commands.Builder()
                    .addAll(
                        Player.COMMAND_PLAY_PAUSE,
                        Player.COMMAND_SEEK_BACK,
                        Player.COMMAND_SEEK_FORWARD,
                        Player.COMMAND_GET_TIMELINE,
                        Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
                        Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM
                    )
                    .build()
            )
            .setPlayWhenReady(playing, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(Player.STATE_READY)
            .setSeekBackIncrementMs(SEEK_INCREMENT_MS)
            .setSeekForwardIncrementMs(SEEK_INCREMENT_MS)
            .setPlaylist(
                listOf(
                    MediaItemData.Builder("recording")
                        .setDurationUs(durationMs * 1_000L)
                        .setIsSeekable(true)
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
