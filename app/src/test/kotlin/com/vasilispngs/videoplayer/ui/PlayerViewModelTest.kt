package com.vasilispngs.videoplayer.ui

import android.net.Uri
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.TrackGroup
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.vasilispngs.videoplayer.data.Library
import com.vasilispngs.videoplayer.data.Playback
import com.vasilispngs.videoplayer.data.PlaybackDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File

@OptIn(UnstableApi::class)
@kotlin.OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class PlayerViewModelTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val mainDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `resumes in-session position after backgrounding past 95 percent while marking Room watched`() = runTest {
        val dir = temp.newFolder("videos")
        val file = File(dir, "movie.mkv").apply { writeBytes(byteArrayOf(1, 2, 3, 4)) }
        val dao = FakePlaybackDao()
        val library = Library(RuntimeEnvironment.getApplication())
        val viewModel = PlayerViewModel(Uri.fromFile(file), library, dao, backgroundScope)

        val firstPlayer = FakePlayer(positionMs = 96_000L, durationMs = 100_000L)
        viewModel.start(firstPlayer) {}
        viewModel.stop(firstPlayer)
        advanceUntilIdle()

        val saved = dao.find(Uri.fromFile(file).toString(), 4L)
        assertEquals(0L, saved?.positionMs)
        assertEquals(true, saved?.watched)

        val secondPlayer = FakePlayer(positionMs = 0L, durationMs = 100_000L)
        val resumed = viewModel.start(secondPlayer) {}
        assertTrue(resumed.pausedOnResume)
        assertEquals(96_000L, secondPlayer.startPositionMs)
    }

    @Test
    fun `retries loading after video file is initially missing inside an existing folder`() = runTest {
        val dir = temp.newFolder("retry")
        val file = File(dir, "missing.mkv")
        val dao = FakePlaybackDao()
        val library = Library(RuntimeEnvironment.getApplication())
        val viewModel = PlayerViewModel(Uri.fromFile(file), library, dao, backgroundScope)

        val firstPlayer = FakePlayer(positionMs = 0L, durationMs = 100_000L)
        viewModel.start(firstPlayer) {}
        assertTrue(viewModel.failure.value)

        file.writeBytes(byteArrayOf(1, 2, 3, 4, 5))
        viewModel.prepareRetry()
        val secondPlayer = FakePlayer(positionMs = 0L, durationMs = 100_000L)
        viewModel.start(secondPlayer) {}
        assertFalse(viewModel.failure.value)
        assertEquals(0L, secondPlayer.startPositionMs)
    }

    private class FakePlaybackDao : PlaybackDao {
        private val rows = LinkedHashMap<Pair<String, Long>, Playback>()
        private val flow = MutableStateFlow<List<Playback>>(emptyList())

        override fun all(): Flow<List<Playback>> = flow
        override fun inProgress(): Flow<List<Playback>> = flow
        override suspend fun find(uri: String, size: Long): Playback? = rows[uri to size]
        override suspend fun save(playback: Playback) {
            rows[playback.uri to playback.size] = playback
            flow.value = rows.values.toList()
        }

        override suspend fun forget(uri: String) {
            rows.keys.removeAll { it.first == uri }
            flow.value = rows.values.toList()
        }

        override suspend fun forget(playbacks: List<Playback>) {
            playbacks.forEach { rows.remove(it.uri to it.size) }
            flow.value = rows.values.toList()
        }
    }

    private class FakePlayer(
        private var positionMs: Long,
        private val durationMs: Long
    ) : SimpleBasePlayer(Looper.getMainLooper()) {
        var startPositionMs: Long = C.TIME_UNSET
            private set
        private var playWhenReadyState = false
        private var playbackStateValue = Player.STATE_IDLE
        private var items: List<MediaItem> = emptyList()
        private val videoTracks = Tracks(
            listOf(
                Tracks.Group(
                    TrackGroup(Format.Builder().setSampleMimeType(MimeTypes.VIDEO_H264).setFrameRate(24f).build()),
                    false,
                    intArrayOf(C.FORMAT_HANDLED),
                    booleanArrayOf(true)
                )
            )
        )

        override fun getState(): State = State.Builder()
            .setAvailableCommands(
                Player.Commands.Builder()
                    .addAll(
                        Player.COMMAND_PREPARE,
                        Player.COMMAND_SET_MEDIA_ITEM,
                        Player.COMMAND_PLAY_PAUSE,
                        Player.COMMAND_GET_TIMELINE,
                        Player.COMMAND_GET_CURRENT_MEDIA_ITEM,
                        Player.COMMAND_GET_TRACKS
                    )
                    .build()
            )
            .setPlayWhenReady(playWhenReadyState, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
            .setPlaybackState(playbackStateValue)
            .setPlaylist(
                items.mapIndexed { index, item ->
                    MediaItemData.Builder(index)
                        .setMediaItem(item)
                        .setDurationUs(durationMs * 1_000L)
                        .setTracks(videoTracks)
                        .build()
                }
            )
            .setContentPositionMs(PositionSupplier.getConstant(positionMs))
            .build()

        override fun handleSetMediaItems(
            mediaItems: MutableList<MediaItem>,
            startIndex: Int,
            startPositionMs: Long
        ): ListenableFuture<*> {
            items = mediaItems.toList()
            this.startPositionMs = startPositionMs
            return Futures.immediateVoidFuture()
        }

        override fun handlePrepare(): ListenableFuture<*> {
            playbackStateValue = Player.STATE_READY
            return Futures.immediateVoidFuture()
        }

        override fun handleSetPlayWhenReady(playWhenReady: Boolean): ListenableFuture<*> {
            playWhenReadyState = playWhenReady
            return Futures.immediateVoidFuture()
        }
    }
}
