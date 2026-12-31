package com.vasilispngs.videoplayer.ui.components

import android.util.Size
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.data.Playback
import com.vasilispngs.videoplayer.data.Thumbnails
import com.vasilispngs.videoplayer.data.Volume
import com.vasilispngs.videoplayer.data.fileName

internal const val CONTINUE_CARD_ASPECT_RATIO = 16f / 9f
private val TvSourceCardMinWidth = 200.dp
private val TvSourceCardMinHeight = 56.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TvContinueCard(
    item: Playback,
    cardWidth: Dp,
    thumbnails: Thumbnails,
    thumbnailSize: Size,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val video = remember(item.uri) { item.uri.toUri() }
    val title = video.fileName
    val subtitleText = if (item.durationMs > item.positionMs) {
        formatRemainingTime(item.durationMs, item.positionMs)
    } else {
        null
    }
    val progressFraction = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val cardDescription = if (subtitleText != null) "$title, $subtitleText" else title
    val shape = MaterialTheme.shapes.medium
    val interactionSource = remember { MutableInteractionSource() }

    Column(modifier = Modifier.width(cardWidth)) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .aspectRatio(CONTINUE_CARD_ASPECT_RATIO)
                .tvFocusScale(focusedScale = TV_BUTTON_FOCUS_SCALE)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = ripple(focusRingShape = shape, enableFocusIndication = false),
                    onClick = onClick,
                    onLongClick = onLongClick
                )
                .semantics { contentDescription = cardDescription }
        ) {
            ThumbnailFrame(
                video = video,
                icon = R.drawable.ic_movie,
                thumbnails = thumbnails,
                size = thumbnailSize,
                modifier = Modifier.fillMaxSize()
            )
            if (progressFraction > 0f) {
                ThumbnailProgressOverlay(
                    progressFraction = progressFraction,
                    horizontalPadding = 10.dp,
                    verticalPadding = 8.dp,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .indication(
                        interactionSource = interactionSource,
                        indication = ripple(
                            focusRingShape = shape,
                            enablePressIndication = false,
                            enableFocusIndication = true,
                            enableDragIndication = false,
                            enableHoverIndication = false
                        )
                    )
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = SmallSpacing)
        )
        if (subtitleText != null) {
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
            )
        }
    }
}

@Composable
internal fun TvVolumeCard(
    volume: Volume,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
            .defaultMinSize(minWidth = TvSourceCardMinWidth, minHeight = TvSourceCardMinHeight)
            .tvFocusScale(focusedScale = TV_BUTTON_FOCUS_SCALE)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_usb),
                contentDescription = null
            )
            Text(
                text = volume.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun ContinueItem(
    item: Playback,
    index: Int,
    count: Int,
    rowFocus: FocusRequester,
    focusNeighborRow: () -> Boolean,
    thumbnails: Thumbnails,
    thumbnailSize: Size,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val video = remember(item.uri) { item.uri.toUri() }
    val title = video.fileName
    val removeLabel = stringResource(R.string.remove_named, title)
    val remove = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val inputModeManager = LocalInputModeManager.current
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        modifier = modifier
            .focusRequester(rowFocus)
            .focusProperties {
                end = remove
                onEnter = {
                    if (requestedFocusDirection == FocusDirection.Enter) cancelFocusChange()
                }
            },
        colors = listItemColors(),
        leadingContent = { Thumbnail(video = video, icon = R.drawable.ic_movie, thumbnails = thumbnails, size = thumbnailSize) },
        trailingContent = {
            ActionTooltip(label = removeLabel) {
                IconButton(
                    onClick = {
                        if (inputModeManager.inputMode == InputMode.Keyboard && !focusNeighborRow()) {
                            val _ = focusManager.moveFocus(FocusDirection.Down) || focusManager.moveFocus(FocusDirection.Up)
                        }
                        onRemove()
                    },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier
                        .focusRequester(remove)
                        .focusProperties {
                            start = rowFocus
                            end = FocusRequester.Cancel
                        }
                ) {
                    Icon(painter = painterResource(R.drawable.ic_close), contentDescription = removeLabel)
                }
            }
        },
        supportingContent = if (item.durationMs > item.positionMs) {
            {
                Text(text = formatRemainingTime(item.durationMs, item.positionMs))
            }
        } else {
            null
        }
    ) {
        Text(text = title)
    }
}

@Composable
internal fun AllFilesItem(count: Int, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val leading = @Composable {
        Icon(painter = painterResource(R.drawable.ic_warning), contentDescription = null, tint = MaterialTheme.colorScheme.error)
    }
    val supporting = @Composable {
        Text(
            text = if (onClick != null) {
                stringResource(R.string.all_files_access_description)
            } else {
                stringResource(
                    R.string.all_files_access_description_adb,
                    stringResource(R.string.all_files_access_command, LocalContext.current.packageName)
                )
            }
        )
    }
    val title = @Composable { Text(text = stringResource(R.string.all_files_access)) }
    if (onClick != null) {
        SegmentedListItem(
            onClick = onClick,
            shapes = ListItemDefaults.segmentedShapes(0, count),
            modifier = modifier,
            colors = listItemColors(),
            leadingContent = leading,
            supportingContent = supporting,
            content = title
        )
    } else {
        SegmentedListItem(
            shapes = ListItemDefaults.segmentedShapes(0, count),
            modifier = modifier,
            colors = listItemColors(),
            leadingContent = leading,
            supportingContent = supporting,
            content = title
        )
    }
}

@Composable
internal fun VolumeItem(volume: Volume, index: Int, count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(index, count),
        modifier = modifier,
        colors = listItemColors(),
        leadingContent = { Icon(painter = painterResource(R.drawable.ic_usb), contentDescription = null) }
    ) {
        Text(text = volume.name)
    }
}
