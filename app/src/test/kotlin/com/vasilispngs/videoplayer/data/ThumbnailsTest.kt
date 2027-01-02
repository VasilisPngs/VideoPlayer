package com.vasilispngs.videoplayer.data

import android.graphics.Bitmap
import android.net.Uri
import android.util.Size
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ThumbnailsTest {
    @get:Rule
    val temp = TemporaryFolder()

    private val size = Size(160, 90)

    @Test
    fun `does not persist zero-byte failure files so a new session can retry`() = runTest {
        val cache = temp.newFolder("frames")
        val video = temp.newFile("movie.mkv").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        var fail = true
        val extract: (File, Size) -> Bitmap? = { _, _ ->
            if (fail) null else Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888)
        }

        val first = Thumbnails(cache, extract = extract, decode = { Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888) })
        assertNull(first.load(Uri.fromFile(video), size))
        assertTrue(cache.listFiles().orEmpty().isEmpty())

        fail = false
        val second = Thumbnails(cache, extract = extract, decode = { Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888) })
        assertNotNull(second.load(Uri.fromFile(video), size))
        assertEquals(1, cache.listFiles().orEmpty().size)
    }

    @Test
    fun `deletes legacy zero-byte cache files and re-extracts`() = runTest {
        val cache = temp.newFolder("frames-legacy")
        val video = temp.newFile("legacy.mkv").apply { writeBytes(byteArrayOf(4, 5, 6)) }
        val key = thumbnailDiskKey(video, size)
        val zeroFile = File(cache, key).apply { createNewFile() }
        assertEquals(0L, zeroFile.length())

        val thumbnails = Thumbnails(
            folder = cache,
            extract = { _, _ -> Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888) },
            decode = { Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888) }
        )

        assertNotNull(thumbnails.load(Uri.fromFile(video), size))
        assertTrue(zeroFile.length() > 0L)
    }

    @Test
    fun `evicts least recently used cached thumbnails when over disk limit`() = runTest {
        val cache = temp.newFolder("frames-lru")
        val v1 = temp.newFile("v1.mkv").apply { writeBytes(byteArrayOf(1)) }
        val v2 = temp.newFile("v2.mkv").apply { writeBytes(byteArrayOf(2)) }
        val v3 = temp.newFile("v3.mkv").apply { writeBytes(byteArrayOf(3)) }
        var clock = 10_000L
        val probe = Thumbnails(
            folder = temp.newFolder("probe"),
            extract = { _, _ -> Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888) },
            decode = { Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888) }
        )
        assertNotNull(probe.load(Uri.fromFile(v1), size))
        val entryBytes = File(temp.root, "probe").listFiles()!!.first().length()

        val thumbnails = Thumbnails(
            folder = cache,
            maxDiskBytes = entryBytes * 2,
            extract = { _, _ -> Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888) },
            decode = { Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888) },
            nowMillis = { clock }
        )

        assertNotNull(thumbnails.load(Uri.fromFile(v1), size))
        clock += 5_000L
        assertNotNull(thumbnails.load(Uri.fromFile(v2), size))
        clock += 5_000L
        assertNotNull(thumbnails.load(Uri.fromFile(v1), size))
        clock += 5_000L
        assertNotNull(thumbnails.load(Uri.fromFile(v3), size))

        val key1 = thumbnailDiskKey(v1, size)
        val key2 = thumbnailDiskKey(v2, size)
        val key3 = thumbnailDiskKey(v3, size)
        val remainingNames = cache.listFiles().orEmpty().map(File::getName).toSet()
        assertEquals(setOf(key1, key3), remainingNames)
        assertTrue(key2 !in remainingNames)
    }

    @Test
    fun `invalidates in-memory cache when file changes and does not poison failed cache on disconnect`() = runTest {
        val cache = temp.newFolder("frames-refresh")
        val video = temp.newFile("episode.mkv").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val uri = Uri.fromFile(video)
        var extractCount = 0
        var disconnectOnFirst = true
        val thumbnails = Thumbnails(
            folder = cache,
            extract = { file, _ ->
                if (disconnectOnFirst) {
                    disconnectOnFirst = false
                    file.delete()
                    null
                } else {
                    extractCount++
                    Bitmap.createBitmap(16 + extractCount, 9, Bitmap.Config.ARGB_8888)
                }
            },
            decode = { Bitmap.createBitmap(16, 9, Bitmap.Config.ARGB_8888) }
        )

        assertNull(thumbnails.load(uri, size))
        video.writeBytes(byteArrayOf(1, 2, 3))
        val first = thumbnails.load(uri, size)
        assertNotNull(first)
        assertEquals(17, first!!.width)

        video.writeBytes(byteArrayOf(1, 2, 3, 4, 5, 6))
        val second = thumbnails.load(uri, size)
        assertNotNull(second)
        assertEquals(18, second!!.width)
    }
}
