package com.vasilispngs.videoplayer.ui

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
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.vasilispngs.videoplayer.data.Thumbnails

private val ThumbnailWidth = 114.dp
private val ThumbnailHeight = 64.dp
private val ProgressOverlayHeight = 18.dp
private val ProgressBarHeight = 4.dp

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
    horizontalPadding: androidx.compose.ui.unit.Dp = 6.dp,
    verticalPadding: androidx.compose.ui.unit.Dp = 6.dp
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
