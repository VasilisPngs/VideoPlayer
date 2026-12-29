package com.vasilispngs.videoplayer.player

import android.hardware.display.DisplayManager
import android.media.MediaFormat
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.Window
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.video.VideoFrameMetadataListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

private const val EXACT_MISMATCH = 0.0002f
private const val NEAR_MISMATCH = 0.002f
private const val FRAME_RATE_SAMPLES = 24
private const val MIN_FRAME_DELTA_US = 4_000L
private const val MAX_FRAME_DELTA_US = 200_000L
private const val MICROS_PER_SECOND = 1_000_000f
private val SWITCH_TIMEOUT = 5.seconds
private val SWITCH_SETTLE = 2.seconds

internal data class RefreshRateSwitch(val rate: Float, val seamless: Boolean)

internal class SurfaceFrameRateController(
    private val applyFrameRate: (Surface, Float, Int, Int) -> Unit = { surface, rate, compatibility, strategy ->
        runCatching { surface.setFrameRate(rate, compatibility, strategy) }
    },
    private val isSurfaceValid: (Surface) -> Boolean = Surface::isValid
) {
    private var surfaceView: SurfaceView? = null
    private var directSurface: Surface? = null
    private var activeSurface: Surface? = null
    private var frameRate: Float = 0f
    private var active: Boolean = false
    private var appliedSurface: Surface? = null
    private var appliedRate: Float = 0f

    private val holderCallback = object : SurfaceHolder.Callback {
        override fun surfaceCreated(holder: SurfaceHolder) {
            setSurface(holder.surface)
        }

        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            setSurface(holder.surface)
        }

        override fun surfaceDestroyed(holder: SurfaceHolder) {
            if (activeSurface === holder.surface) {
                activeSurface = null
                appliedSurface = null
                appliedRate = 0f
            }
        }
    }

    fun attach(view: SurfaceView?) {
        if (surfaceView === view) return
        surfaceView?.holder?.removeCallback(holderCallback)
        surfaceView = view
        directSurface = null
        if (view != null) {
            view.holder.addCallback(holderCallback)
            setSurface(view.holder.surface)
        } else {
            setSurface(null)
        }
    }

    fun detach(view: SurfaceView?) {
        if (view == null || surfaceView === view) attach(null)
    }

    fun attachSurface(surface: Surface?) {
        surfaceView?.holder?.removeCallback(holderCallback)
        surfaceView = null
        directSurface = surface
        setSurface(surface)
    }

    fun detachSurface(surface: Surface?) {
        if (surface == null || directSurface === surface) attachSurface(null)
    }

    fun setFrameRate(rate: Float) {
        val sanitized = if (rate.isFinite() && rate > 0f) rate else 0f
        if (frameRate == sanitized) return
        frameRate = sanitized
        sync()
    }

    fun setActive(isActive: Boolean) {
        if (active == isActive) return
        active = isActive
        sync()
    }

    fun release() {
        surfaceView?.holder?.removeCallback(holderCallback)
        surfaceView = null
        directSurface = null
        activeSurface = null
        appliedSurface = null
        appliedRate = 0f
        frameRate = 0f
        active = false
    }

    private fun setSurface(surface: Surface?) {
        if (activeSurface === surface) {
            sync()
            return
        }
        activeSurface = surface
        appliedSurface = null
        appliedRate = 0f
        sync()
    }

    private fun sync() {
        val surface = activeSurface ?: return
        if (!isSurfaceValid(surface)) return
        val desired = if (active) frameRate else 0f
        if (appliedSurface === surface && appliedRate == desired) return
        if (desired > 0f) {
            applyFrameRate(
                surface,
                desired,
                Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE,
                Surface.CHANGE_FRAME_RATE_ALWAYS
            )
            appliedSurface = surface
            appliedRate = desired
        } else if (appliedSurface === surface && appliedRate > 0f) {
            applyFrameRate(
                surface,
                0f,
                Surface.FRAME_RATE_COMPATIBILITY_DEFAULT,
                Surface.CHANGE_FRAME_RATE_ONLY_IF_SEAMLESS
            )
            appliedRate = 0f
        }
    }
}

@OptIn(UnstableApi::class)
internal class SurfaceInterceptingPlayer(
    player: Player,
    private val controller: SurfaceFrameRateController
) : ForwardingPlayer(player) {
    override fun setVideoSurfaceView(surfaceView: SurfaceView?) {
        controller.attach(surfaceView)
        super.setVideoSurfaceView(surfaceView)
    }

    override fun clearVideoSurfaceView(surfaceView: SurfaceView?) {
        controller.detach(surfaceView)
        super.clearVideoSurfaceView(surfaceView)
    }

    override fun setVideoSurface(surface: Surface?) {
        controller.attachSurface(surface)
        super.setVideoSurface(surface)
    }

    override fun clearVideoSurface() {
        controller.attach(null)
        super.clearVideoSurface()
    }

    override fun clearVideoSurface(surface: Surface?) {
        controller.detachSurface(surface)
        super.clearVideoSurface(surface)
    }
}

internal fun refreshRateSwitchFor(
    current: Float,
    available: List<Float>,
    seamless: FloatArray,
    frameRate: Float,
    preference: Int
): RefreshRateSwitch? {
    if (preference == DisplayManager.MATCH_CONTENT_FRAMERATE_NEVER || frameRate <= 0f) return null
    val seamlessRates = available.filter { rate -> rate == current || seamless.any { it == rate } }
    val allowNonSeamless = preference == DisplayManager.MATCH_CONTENT_FRAMERATE_ALWAYS
    for (limit in floatArrayOf(EXACT_MISMATCH, NEAR_MISMATCH)) {
        val seamlessMatches = seamlessRates.filter { mismatch(it, frameRate) < limit }
        if (current in seamlessMatches) return null
        seamlessMatches.minOrNull()?.let { return RefreshRateSwitch(it, seamless = true) }
        if (allowNonSeamless) {
            val allMatches = available.filter { mismatch(it, frameRate) < limit }
            if (current in allMatches) return null
            allMatches.minOrNull()?.let { return RefreshRateSwitch(it, seamless = false) }
        }
    }
    return null
}

internal fun estimateFrameRate(deltasUs: List<Long>): Float? {
    val valid = deltasUs.filter { it in MIN_FRAME_DELTA_US..MAX_FRAME_DELTA_US }
    if (valid.isEmpty()) return null
    val total = valid.sum()
    return if (total > 0L) valid.size * MICROS_PER_SECOND / total else null
}

@OptIn(UnstableApi::class)
internal suspend fun ExoPlayer.detectFrameRate(): Float = callbackFlow {
    var previousPtsUs = C.TIME_UNSET
    val deltas = ArrayList<Long>(FRAME_RATE_SAMPLES)
    val listener = VideoFrameMetadataListener { presentationTimeUs, _, format, mediaFormat ->
        val reported = format.frameRate.takeIf { it > 0f }
            ?: mediaFormat?.frameRate()
        if (reported != null) {
            val _ = trySend(reported)
            return@VideoFrameMetadataListener
        }
        if (previousPtsUs != C.TIME_UNSET) {
            val delta = presentationTimeUs - previousPtsUs
            if (delta in MIN_FRAME_DELTA_US..MAX_FRAME_DELTA_US) {
                deltas += delta
                if (deltas.size >= FRAME_RATE_SAMPLES) {
                    estimateFrameRate(deltas)?.let { val _ = trySend(it) }
                }
            } else {
                deltas.clear()
            }
        }
        previousPtsUs = presentationTimeUs
    }
    addVideoFrameMetadataListener(listener)
    awaitClose { removeVideoFrameMetadataListener(listener) }
}.first()

private fun MediaFormat.frameRate(): Float? {
    if (!containsKey(MediaFormat.KEY_FRAME_RATE)) return null
    val rate = runCatching { getFloat(MediaFormat.KEY_FRAME_RATE) }.getOrNull()
        ?: runCatching { getInteger(MediaFormat.KEY_FRAME_RATE).toFloat() }.getOrNull()
    return rate?.takeIf { it > 0f }
}

private fun mismatch(refreshRate: Float, frameRate: Float): Float {
    val ratio = refreshRate / frameRate
    val multiple = ratio.roundToInt()
    return if (multiple < 1) Float.MAX_VALUE else abs(ratio - multiple) / multiple
}

internal suspend fun Window.matchFrameRate(
    displayManager: DisplayManager,
    frameRate: Float,
    surfaceFrameRate: SurfaceFrameRateController,
    onNotice: (CompletableDeferred<Unit>?) -> Unit
) {
    val display = decorView.display
    if (display == null) {
        surfaceFrameRate.setFrameRate(frameRate)
        return
    }
    val current = display.mode
    val candidates = display.supportedModes.filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
    val plan = refreshRateSwitchFor(
        current = current.refreshRate,
        available = candidates.map(Display.Mode::getRefreshRate),
        seamless = current.alternativeRefreshRates,
        frameRate = frameRate,
        preference = displayManager.matchContentFrameRateUserPreference
    )
    if (plan == null) {
        surfaceFrameRate.setFrameRate(frameRate)
        return
    }
    val target = candidates.first { it.refreshRate == plan.rate }
    if (plan.seamless) {
        surfaceFrameRate.setFrameRate(frameRate)
        switchTo(displayManager, display, target)
    } else {
        switchWithNotice(onNotice) {
            surfaceFrameRate.setFrameRate(frameRate)
            switchTo(displayManager, display, target)
        }
    }
}

internal suspend fun switchWithNotice(onNotice: (CompletableDeferred<Unit>?) -> Unit, switch: suspend () -> Boolean) {
    val skip = CompletableDeferred<Unit>()
    onNotice(skip)
    try {
        val switched = coroutineScope {
            val pending = async(start = CoroutineStart.UNDISPATCHED) { switch() }
            select<Boolean> {
                pending.onAwait { it }
                skip.onAwait {
                    pending.cancel()
                    false
                }
            }
        }
        if (switched) {
            val _ = withTimeoutOrNull(SWITCH_SETTLE) { skip.await() }
        }
    } finally {
        onNotice(null)
    }
}

private suspend fun Window.switchTo(displayManager: DisplayManager, display: Display, target: Display.Mode): Boolean =
    coroutineScope {
        val switched = async(start = CoroutineStart.UNDISPATCHED) {
            callbackFlow {
                val listener = object : DisplayManager.DisplayListener {
                    override fun onDisplayAdded(displayId: Int) = Unit

                    override fun onDisplayRemoved(displayId: Int) = Unit

                    override fun onDisplayChanged(displayId: Int) {
                        if (displayId == display.displayId) {
                            val _ = trySend(Unit)
                        }
                    }
                }
                displayManager.registerDisplayListener(listener, Handler(Looper.getMainLooper()))
                awaitClose { displayManager.unregisterDisplayListener(listener) }
            }.first { display.mode.modeId == target.modeId }
        }
        attributes = attributes.apply { preferredDisplayModeId = target.modeId }
        if (display.mode.modeId == target.modeId) {
            switched.cancel()
            return@coroutineScope true
        }
        val done = withTimeoutOrNull(SWITCH_TIMEOUT) { switched.await() } != null
        if (!done) switched.cancel()
        done
    }

fun Window.resetDisplayMode() {
    if (attributes.preferredDisplayModeId != 0) attributes = attributes.apply { preferredDisplayModeId = 0 }
}
