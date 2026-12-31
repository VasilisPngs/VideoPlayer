package com.vasilispngs.videoplayer.ui.components

import android.net.Uri
import android.util.Size
import androidx.annotation.DrawableRes
import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.data.Thumbnails
import kotlin.math.ceil

private const val MILLIS_PER_MINUTE = 60_000.0
private const val MINUTES_PER_HOUR = 60
private val ThumbnailWidth = 114.dp
private val ThumbnailHeight = 64.dp
private val ProgressOverlayHeight = 18.dp
private val ProgressBarHeight = 4.dp

@Composable
internal fun formatRemainingTime(durationMs: Long, positionMs: Long): String {
    val totalMinutes = ceil((durationMs - positionMs).coerceAtLeast(0L) / MILLIS_PER_MINUTE).toInt().coerceAtLeast(1)
    val hours = totalMinutes / MINUTES_PER_HOUR
    val minutes = totalMinutes % MINUTES_PER_HOUR
    return when {
        hours > 0 && minutes > 0 -> stringResource(R.string.time_left_hours_minutes, hours, minutes)
        hours > 0 -> stringResource(R.string.time_left_hours, hours)
        else -> stringResource(R.string.time_left_minutes, minutes)
    }
}

@Composable
internal fun rememberThumbnailSize(): Size {
    val density = LocalDensity.current
    return remember(density) { with(density) { Size(ThumbnailWidth.roundToPx(), ThumbnailHeight.roundToPx()) } }
}

@Composable
internal fun ThumbnailFrame(
    video: Uri?,
    @DrawableRes icon: Int,
    thumbnails: Thumbnails,
    size: Size,
    modifier: Modifier = Modifier
) {
    val image by produceState(video?.let { thumbnails.cached(it, size) }, video, size) {
        value = video?.let { thumbnails.cached(it, size) ?: thumbnails.load(it, size) }
    }
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
        val frame = image
        CapturedAnimatedVisibility(
            visible = frame != null,
            modifier = Modifier.fillMaxSize(),
            enter = fadeIn(fade),
            exit = fadeOut(fade)
        ) {
            frame?.let {
                Image(
                    bitmap = it,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }
    }
}

@Composable
internal fun Thumbnail(
    video: Uri?,
    @DrawableRes icon: Int,
    thumbnails: Thumbnails,
    size: Size,
    progressFraction: Float = 0f
) {
    Box(
        modifier = Modifier
            .size(ThumbnailWidth, ThumbnailHeight)
            .clip(MaterialTheme.shapes.small)
    ) {
        ThumbnailFrame(
            video = video,
            icon = icon,
            thumbnails = thumbnails,
            size = size,
            modifier = Modifier.fillMaxSize()
        )
        if (progressFraction > 0f) {
            ThumbnailProgressOverlay(
                progressFraction = progressFraction,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
internal fun ThumbnailProgressOverlay(
    progressFraction: Float,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 6.dp,
    verticalPadding: Dp = 6.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(ProgressOverlayHeight)
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                )
            )
    ) {
        LinearProgressIndicator(
            progress = { progressFraction },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding)
                .height(ProgressBarHeight)
                .clearAndSetSemantics {},
            color = MaterialTheme.colorScheme.primary,
            trackColor = Color.White.copy(alpha = 0.35f),
            gapSize = 0.dp,
            drawStopIndicator = {}
        )
    }
}
