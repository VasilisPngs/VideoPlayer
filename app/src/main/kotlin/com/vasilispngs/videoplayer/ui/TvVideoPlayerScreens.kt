@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.vasilispngs.videoplayer.ui

import android.net.Uri
import android.util.Size
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults as M3ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonColors
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.ListItem
import androidx.tv.material3.ListItemColors
import androidx.tv.material3.ListItemDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.StandardCardContainer
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Tab
import androidx.tv.material3.TabDefaults
import androidx.tv.material3.TabRow
import androidx.tv.material3.TabRowDefaults
import androidx.tv.material3.Text
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.data.Entry
import com.vasilispngs.videoplayer.data.Kind
import com.vasilispngs.videoplayer.data.Playback
import com.vasilispngs.videoplayer.data.ThemeMode
import com.vasilispngs.videoplayer.data.Thumbnails
import com.vasilispngs.videoplayer.data.Volume
import com.vasilispngs.videoplayer.data.fileName
import kotlin.math.ceil

private val TvListHorizontalPadding = 16.dp
private val TvItemSpacing = 12.dp
private val TvSectionSpacing = 20.dp
private val TvMaxPaneWidth = 680.dp
private val TvMaxFolderWidth = 800.dp
private val TvBrandIconSize = 20.dp
private val TvMinTouchTarget = 48.dp
private val TvContinueCardWidth = 260.dp
private val TvContinueCardGap = 20.dp
private val TvSourceCardMinWidth = 200.dp
private val TvSourceCardMinHeight = 64.dp
private val TvFolderThumbWidth = 128.dp
private val TvFolderThumbHeight = 72.dp
private val TvProgressBarHeight = 4.dp
private const val TV_ALL_FILES_KEY = "all-files"

private enum class TvTopTab(@StringRes val labelRes: Int) {
    Home(R.string.home),
    Settings(R.string.settings)
}

@Composable
internal fun TvHomeContent(
    volumes: List<Volume>?,
    inProgress: List<Playback>?,
    allFiles: Boolean,
    onAllFiles: (() -> Unit)?,
    thumbnails: Thumbnails,
    listState: LazyListState,
    focus: FocusRequester,
    onOpen: (Screen) -> Unit,
    onSettings: () -> Unit,
    onForget: (String) -> Unit,
    returnedUri: String?,
    onReturnedUriConsumed: () -> Unit,
    snackbarHost: @Composable () -> Unit
) {
    val loaded = volumes != null && inProgress != null
    val progress = inProgress.orEmpty()
    val usb = volumes.orEmpty()
    val warning = if (allFiles) 0 else 1
    val sources = warning + usb.size
    val empty = loaded && progress.isEmpty() && sources == 0
    val hasContent = loaded && (progress.isNotEmpty() || usb.isNotEmpty() || (!allFiles && onAllFiles != null))
    val continueRowState = rememberLazyListState()
    val sourcesRowState = rememberLazyListState()
    val settingsTabFocus = remember { FocusRequester() }
    val targetFocus = remember { FocusRequester() }
    var focusedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var removeTarget by remember { mutableStateOf<Playback?>(null) }
    var snackbarHeight by remember { mutableIntStateOf(0) }
    val inputModeManager = LocalInputModeManager.current
    val currentReturnedConsumed by rememberUpdatedState(onReturnedUriConsumed)
    val density = LocalDensity.current
    val cardThumbSize = remember(density) {
        with(density) {
            Size(TvContinueCardWidth.roundToPx(), (TvContinueCardWidth / CardDefaults.HorizontalImageAspectRatio).roundToPx())
        }
    }
    val motion = MaterialTheme.motionScheme
    val fade = motion.defaultEffectsSpec<Float>()
    val placement = motion.defaultSpatialSpec<IntOffset>()
    val canScroll by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }

    LaunchedEffect(loaded, returnedUri, progress, usb) {
        if (!loaded) return@LaunchedEffect
        val pendingReturn = returnedUri ?: return@LaunchedEffect
        val continueIndex = progress.indexOfFirst { it.uri == pendingReturn }
        val volumeIndex = usb.indexOfFirst { it.uri.toString() == pendingReturn }
        if (continueIndex < 0 && volumeIndex < 0) return@LaunchedEffect
        if (focusedKey != pendingReturn) {
            focusedKey = pendingReturn
            withFrameNanos { }
        }
        if (inputModeManager.inputMode == InputMode.Keyboard) {
            if (continueIndex >= 0 && continueRowState.layoutInfo.visibleItemsInfo.none { it.index == continueIndex }) {
                continueRowState.scrollToItem(continueIndex)
                withFrameNanos { }
            } else if (volumeIndex >= 0 && sourcesRowState.layoutInfo.visibleItemsInfo.none { it.index == volumeIndex }) {
                sourcesRowState.scrollToItem(volumeIndex)
                withFrameNanos { }
            }
            if (!targetFocus.tryFocus()) {
                withFrameNanos { }
                if (!targetFocus.tryFocus()) {
                    focus.requestFocusSafely()
                }
            }
        }
        currentReturnedConsumed()
    }

    LaunchedEffect(loaded) {
        if (!loaded || inputModeManager.inputMode != InputMode.Keyboard) return@LaunchedEffect
        if (returnedUri != null && (progress.any { it.uri == returnedUri } || usb.any { it.uri.toString() == returnedUri })) {
            return@LaunchedEffect
        }
        if (!hasContent) {
            settingsTabFocus.requestFocusSafely()
            return@LaunchedEffect
        }
        val continueIndex = focusedKey?.let { key -> progress.indexOfFirst { it.uri == key } } ?: -1
        val volumeIndex = focusedKey?.let { key -> usb.indexOfFirst { it.uri.toString() == key } } ?: -1
        if (continueIndex >= 0 || volumeIndex >= 0 || (focusedKey == TV_ALL_FILES_KEY && !allFiles && onAllFiles != null)) {
            if (continueIndex >= 0 && continueRowState.layoutInfo.visibleItemsInfo.none { it.index == continueIndex }) {
                continueRowState.scrollToItem(continueIndex)
                withFrameNanos { }
            } else if (volumeIndex >= 0 && sourcesRowState.layoutInfo.visibleItemsInfo.none { it.index == volumeIndex }) {
                sourcesRowState.scrollToItem(volumeIndex)
                withFrameNanos { }
            }
            if (!targetFocus.tryFocus()) {
                withFrameNanos { }
                if (!targetFocus.tryFocus()) {
                    focus.requestFocusSafely()
                }
            }
        } else {
            focus.requestFocusSafely()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RectangleShape,
        colors = SurfaceDefaults.colors(
            containerColor = TvMaterialTheme.colorScheme.surface,
            contentColor = TvMaterialTheme.colorScheme.onSurface
        )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= 600.dp
            val horizontalOverscan = if (wide) TvOverscanHorizontal else TvListHorizontalPadding
            val cardWidth = if (wide) TvContinueCardWidth else (maxWidth - 64.dp).coerceIn(180.dp, TvContinueCardWidth)
            val bottomPadding = TvListHorizontalPadding + with(density) { snackbarHeight.toDp() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalOverscan, vertical = TvOverscanVertical)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    TvTopBar(
                        activeTab = TvTopTab.Home,
                        showBrand = wide,
                        settingsFocus = settingsTabFocus,
                        onClickTab = { tab ->
                            if (tab == TvTopTab.Settings) onSettings()
                        }
                    )

                    Spacer(modifier = Modifier.height(TvSectionSpacing))

                    LazyColumn(
                        state = listState,
                        userScrollEnabled = canScroll,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .focusRequester(focus)
                            .focusRestorer(),
                        contentPadding = PaddingValues(bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(TvSectionSpacing)
                    ) {
                        if (!loaded) return@LazyColumn

                        if (empty) {
                            item(key = EMPTY, contentType = EMPTY) {
                                TvEmptyState(
                                    symbol = R.drawable.ic_usb_large,
                                    title = stringResource(R.string.usb_empty),
                                    modifier = Modifier.animateItem(fade, placement, fade)
                                )
                            }
                            return@LazyColumn
                        }

                        if (progress.isNotEmpty()) {
                            item(key = "continue", contentType = HEADER) {
                                Column(modifier = Modifier.animateItem(fade, placement, fade)) {
                                    Text(
                                        text = stringResource(R.string.continue_watching),
                                        style = TvMaterialTheme.typography.titleLarge,
                                        modifier = Modifier
                                            .padding(start = TvListHorizontalPadding, bottom = SmallSpacing)
                                            .semantics { heading() }
                                    )

                                    LazyRow(
                                        state = continueRowState,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRestorer(),
                                        contentPadding = PaddingValues(horizontal = TvListHorizontalPadding, vertical = SmallSpacing),
                                        horizontalArrangement = Arrangement.spacedBy(TvContinueCardGap)
                                    ) {
                                        itemsIndexed(
                                            items = progress,
                                            key = { _, item -> "${item.uri}#${item.size}" }
                                        ) { _, item ->
                                            TvContinueCard(
                                                item = item,
                                                cardWidth = cardWidth,
                                                thumbnails = thumbnails,
                                                thumbnailSize = cardThumbSize,
                                                onClick = {
                                                    focusedKey = item.uri
                                                    onOpen(Screen.Player(item.uri))
                                                },
                                                onLongClick = { removeTarget = item },
                                                modifier = Modifier
                                                    .then(if (item.uri == focusedKey) Modifier.focusRequester(targetFocus) else Modifier)
                                                    .onFocusEvent { if (it.hasFocus) focusedKey = item.uri }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (sources > 0) {
                            item(key = "sources", contentType = HEADER) {
                                Column(
                                    modifier = Modifier.animateItem(fade, placement, fade),
                                    verticalArrangement = Arrangement.spacedBy(TvItemSpacing)
                                ) {
                                    Text(
                                        text = stringResource(R.string.sources),
                                        style = TvMaterialTheme.typography.titleLarge,
                                        modifier = Modifier
                                            .padding(start = TvListHorizontalPadding)
                                            .semantics { heading() }
                                    )

                                    if (!allFiles) {
                                        TvAllFilesCard(
                                            onClick = onAllFiles?.let { action ->
                                                {
                                                    focusedKey = TV_ALL_FILES_KEY
                                                    action()
                                                }
                                            },
                                            modifier = Modifier
                                                .padding(horizontal = TvListHorizontalPadding)
                                                .widthIn(max = TvMaxPaneWidth)
                                                .fillMaxWidth()
                                                .then(
                                                    if (onAllFiles != null) {
                                                        Modifier
                                                            .then(if (focusedKey == TV_ALL_FILES_KEY) Modifier.focusRequester(targetFocus) else Modifier)
                                                            .onFocusEvent { if (it.hasFocus) focusedKey = TV_ALL_FILES_KEY }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                        )
                                    }

                                    if (usb.isNotEmpty()) {
                                        LazyRow(
                                            state = sourcesRowState,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .focusRestorer(),
                                            contentPadding = PaddingValues(horizontal = TvListHorizontalPadding, vertical = SmallSpacing),
                                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            itemsIndexed(
                                                items = usb,
                                                key = { _, volume -> volume.uri.toString() }
                                            ) { _, volume ->
                                                val volumeKey = volume.uri.toString()
                                                TvVolumeCard(
                                                    volume = volume,
                                                    onClick = {
                                                        focusedKey = volumeKey
                                                        onOpen(Screen.Folder(volumeKey, volume.name))
                                                    },
                                                    modifier = Modifier
                                                        .then(if (volumeKey == focusedKey) Modifier.focusRequester(targetFocus) else Modifier)
                                                        .onFocusEvent { if (it.hasFocus) focusedKey = volumeKey }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .onSizeChanged { snackbarHeight = it.height }
                ) {
                    snackbarHost()
                }
            }
        }
    }

    removeTarget?.let { target ->
        val title = remember(target.uri) { target.uri.toUri().fileName }
        AlertDialog(
            onDismissRequest = { removeTarget = null },
            title = { androidx.compose.material3.Text(text = stringResource(R.string.remove_named, title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onForget(target.uri)
                        removeTarget = null
                    },
                    shapes = M3ButtonDefaults.shapes()
                ) {
                    androidx.compose.material3.Text(text = stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { removeTarget = null },
                    shapes = M3ButtonDefaults.shapes()
                ) {
                    androidx.compose.material3.Text(text = stringResource(R.string.cancel))
                }
            },
            properties = dialogProperties()
        )
    }
}

@Composable
private fun TvContinueCard(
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
        val minutes = ceil((item.durationMs - item.positionMs) / MILLIS_PER_MINUTE).toInt()
        pluralStringResource(R.plurals.minutes_left, minutes, minutes)
    } else {
        null
    }
    val progressFraction = if (item.durationMs > 0L) {
        (item.positionMs.toFloat() / item.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val cardDescription = if (subtitleText != null) "$title, $subtitleText" else title

    StandardCardContainer(
        modifier = Modifier.width(cardWidth),
        imageCard = { interactionSource ->
            Card(
                onClick = onClick,
                onLongClick = onLongClick,
                interactionSource = interactionSource,
                modifier = modifier
                    .fillMaxWidth()
                    .aspectRatio(CardDefaults.HorizontalImageAspectRatio)
                    .semantics { contentDescription = cardDescription },
                shape = CardDefaults.shape(shape = TvMaterialTheme.shapes.medium),
                scale = CardDefaults.scale(focusedScale = 1.06f),
                border = CardDefaults.border(
                    focusedBorder = Border(
                        border = BorderStroke(2.dp, TvMaterialTheme.colorScheme.inverseSurface),
                        shape = TvMaterialTheme.shapes.medium
                    )
                )
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    TvVideoFrame(
                        video = video,
                        icon = R.drawable.ic_movie,
                        thumbnails = thumbnails,
                        size = thumbnailSize,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (progressFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(28.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f))
                                    )
                                )
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                .height(TvProgressBarHeight)
                                .clip(TvMaterialTheme.shapes.extraSmall)
                                .background(Color.White.copy(alpha = 0.35f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(progressFraction)
                                    .background(TvMaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }
        },
        title = {
            Text(
                text = title,
                style = TvMaterialTheme.typography.titleMedium,
                color = TvMaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
            )
        },
        subtitle = {
            if (subtitleText != null) {
                Text(
                    text = subtitleText,
                    style = TvMaterialTheme.typography.bodyMedium,
                    color = TvMaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                )
            }
        }
    )
}

@Composable
private fun TvVolumeCard(
    volume: Volume,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minWidth = TvSourceCardMinWidth, minHeight = TvSourceCardMinHeight),
        shape = ClickableSurfaceDefaults.shape(shape = TvMaterialTheme.shapes.medium),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = TvMaterialTheme.colorScheme.onSurface,
            focusedContainerColor = TvMaterialTheme.colorScheme.inverseSurface,
            focusedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface,
            pressedContainerColor = TvMaterialTheme.colorScheme.inverseSurface,
            pressedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(TvItemSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_usb),
                contentDescription = null
            )
            Text(
                text = volume.name,
                style = TvMaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun TvFolderContent(
    title: String,
    listing: Listing,
    thumbnails: Thumbnails,
    listState: LazyListState,
    focus: FocusRequester,
    targetFocus: FocusRequester,
    focusedKey: String?,
    onFocusedKeyChange: (String) -> Unit,
    onOpen: (Screen) -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    progress: Map<Pair<String, Long>, Playback>,
    snackbarHost: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val thumbSize = remember(density) {
        with(density) { Size(TvFolderThumbWidth.roundToPx(), TvFolderThumbHeight.roundToPx()) }
    }
    val motion = MaterialTheme.motionScheme
    val fade = motion.defaultEffectsSpec<Float>()
    val placement = motion.defaultSpatialSpec<IntOffset>()
    val canScroll by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }
    var snackbarHeight by remember { mutableIntStateOf(0) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RectangleShape,
        colors = SurfaceDefaults.colors(
            containerColor = TvMaterialTheme.colorScheme.surface,
            contentColor = TvMaterialTheme.colorScheme.onSurface
        )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= 600.dp
            val horizontalOverscan = if (wide) TvOverscanHorizontal else TvListHorizontalPadding
            val bottomPadding = TvListHorizontalPadding + with(density) { snackbarHeight.toDp() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalOverscan, vertical = TvOverscanVertical)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = TvListHorizontalPadding, bottom = TvSectionSpacing),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(TvItemSpacing)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.size(TvMinTouchTarget),
                            colors = tvIconButtonColors()
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_arrow_back),
                                contentDescription = stringResource(R.string.back)
                            )
                        }
                        Text(
                            text = title,
                            style = TvMaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.semantics { heading() }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        LazyColumn(
                            state = listState,
                            userScrollEnabled = canScroll,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = TvMaxFolderWidth)
                                .focusRequester(focus)
                                .focusRestorer(),
                            contentPadding = PaddingValues(
                                start = TvListHorizontalPadding,
                                top = SmallSpacing,
                                end = TvListHorizontalPadding,
                                bottom = bottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(TvItemSpacing)
                        ) {
                            when (val current = listing) {
                                Listing.Loading -> Unit
                                Listing.Failed -> item(key = EMPTY, contentType = EMPTY) {
                                    TvEmptyState(
                                        symbol = R.drawable.ic_warning_large,
                                        title = stringResource(R.string.folder_failed),
                                        modifier = Modifier.animateItem(fade, placement, fade)
                                    ) {
                                        Button(
                                            onClick = onRetry,
                                            modifier = Modifier.heightIn(min = TvMinTouchTarget),
                                            colors = tvPrimaryButtonColors()
                                        ) {
                                            Text(text = stringResource(R.string.try_again))
                                        }
                                    }
                                }
                                is Listing.Loaded if current.entries.isEmpty() -> item(key = EMPTY, contentType = EMPTY) {
                                    TvEmptyState(
                                        symbol = R.drawable.ic_folder_large,
                                        title = stringResource(R.string.folder_empty),
                                        modifier = Modifier.animateItem(fade, placement, fade)
                                    )
                                }
                                is Listing.Loaded -> itemsIndexed(
                                    items = current.entries,
                                    key = { _, entry -> entry.uri.toString() },
                                    contentType = { _, entry -> entry.kind }
                                ) { _, entry ->
                                    val itemKey = entry.uri.toString()
                                    val saved = if (entry.kind == Kind.Video) progress[itemKey to entry.size] else null
                                    val onClick: (() -> Unit)? = when (entry.kind) {
                                        Kind.Folder -> {
                                            {
                                                onFocusedKeyChange(itemKey)
                                                onOpen(Screen.Folder(itemKey, entry.name))
                                            }
                                        }
                                        Kind.Video -> {
                                            {
                                                onFocusedKeyChange(itemKey)
                                                onOpen(Screen.Player(itemKey))
                                            }
                                        }
                                        Kind.File -> null
                                    }
                                    TvEntryRow(
                                        entry = entry,
                                        saved = saved,
                                        thumbnails = thumbnails,
                                        thumbnailSize = thumbSize,
                                        onClick = onClick,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .animateItem(fade, placement, fade)
                                            .then(
                                                if (entry.kind != Kind.File) {
                                                    Modifier
                                                        .then(if (itemKey == focusedKey) Modifier.focusRequester(targetFocus) else Modifier)
                                                        .onFocusEvent { if (it.hasFocus) onFocusedKeyChange(itemKey) }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                    )
                                }
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = listing is Listing.Loading,
                            enter = fadeIn(fade),
                            exit = fadeOut(fade),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            LoadingIndicator()
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .onSizeChanged { snackbarHeight = it.height }
                ) {
                    snackbarHost()
                }
            }
        }
    }
}

@Composable
private fun TvEntryRow(
    entry: Entry,
    saved: Playback?,
    thumbnails: Thumbnails,
    thumbnailSize: Size,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val iconRes = when (entry.kind) {
        Kind.Folder -> R.drawable.ic_folder
        Kind.Video -> R.drawable.ic_movie
        Kind.File -> R.drawable.ic_draft
    }
    val progressFraction = if (saved != null && saved.positionMs > 0 && saved.durationMs > saved.positionMs) {
        (saved.positionMs.toFloat() / saved.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val supportingText: String? = when {
        saved != null && saved.positionMs > 0 && saved.durationMs > saved.positionMs -> {
            val minutes = ceil((saved.durationMs - saved.positionMs) / MILLIS_PER_MINUTE).toInt()
            pluralStringResource(R.plurals.minutes_left, minutes, minutes)
        }
        saved?.watched == true -> stringResource(R.string.watched)
        else -> null
    }
    val leading = @Composable {
        Box(
            modifier = Modifier
                .size(TvFolderThumbWidth, TvFolderThumbHeight)
                .clip(TvMaterialTheme.shapes.small)
        ) {
            TvVideoFrame(
                video = entry.uri.takeIf { entry.kind == Kind.Video },
                icon = iconRes,
                thumbnails = thumbnails,
                size = thumbnailSize,
                modifier = Modifier.fillMaxSize()
            )
            if (progressFraction > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(TvProgressBarHeight)
                        .background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFraction)
                            .background(TvMaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }

    if (onClick != null) {
        ListItem(
            selected = false,
            onClick = onClick,
            modifier = modifier,
            leadingContent = { leading() },
            headlineContent = {
                Text(text = entry.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
            },
            supportingContent = supportingText?.let { text -> { Text(text = text) } },
            colors = tvCardColors(),
            shape = ListItemDefaults.shape(shape = TvMaterialTheme.shapes.medium)
        )
    } else {
        Surface(
            modifier = modifier,
            shape = TvMaterialTheme.shapes.medium,
            colors = SurfaceDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = TvMaterialTheme.colorScheme.onSurface
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                leading()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = entry.name,
                        style = TvMaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (supportingText != null) {
                        Text(
                            text = supportingText,
                            style = TvMaterialTheme.typography.bodyMedium,
                            color = TvMaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TvSettingsContent(
    themeMode: ThemeMode,
    listState: LazyListState,
    focus: FocusRequester,
    onBack: () -> Unit,
    onSubtitles: (() -> Unit)?,
    onTheme: () -> Unit,
    snackbarHost: @Composable () -> Unit
) {
    val motion = MaterialTheme.motionScheme
    val fade = motion.defaultEffectsSpec<Float>()
    val placement = motion.defaultSpatialSpec<IntOffset>()
    val canScroll by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }
    var snackbarHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    rememberInitialFocus(true, focus)

    Surface(
        modifier = Modifier.fillMaxSize(),
        shape = RectangleShape,
        colors = SurfaceDefaults.colors(
            containerColor = TvMaterialTheme.colorScheme.surface,
            contentColor = TvMaterialTheme.colorScheme.onSurface
        )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= 600.dp
            val horizontalOverscan = if (wide) TvOverscanHorizontal else TvListHorizontalPadding
            val bottomPadding = TvListHorizontalPadding + with(density) { snackbarHeight.toDp() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalOverscan, vertical = TvOverscanVertical)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    TvTopBar(
                        activeTab = TvTopTab.Settings,
                        showBrand = wide,
                        onClickTab = { tab ->
                            if (tab == TvTopTab.Home) onBack()
                        }
                    )

                    Spacer(modifier = Modifier.height(TvSectionSpacing))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = TvMaxPaneWidth)
                            .fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.settings),
                            style = TvMaterialTheme.typography.headlineMedium,
                            modifier = Modifier
                                .padding(start = TvListHorizontalPadding, bottom = TvItemSpacing)
                                .semantics { heading() }
                        )

                        LazyColumn(
                            state = listState,
                            userScrollEnabled = canScroll,
                            modifier = Modifier
                                .fillMaxSize()
                                .focusRestorer(),
                            contentPadding = PaddingValues(
                                start = TvListHorizontalPadding,
                                top = SmallSpacing,
                                end = TvListHorizontalPadding,
                                bottom = bottomPadding
                            ),
                            verticalArrangement = Arrangement.spacedBy(TvItemSpacing)
                        ) {
                            if (onSubtitles != null) {
                                item(key = "playback", contentType = HEADER) {
                                    TvSectionHeader(
                                        text = stringResource(R.string.playback),
                                        modifier = Modifier.animateItem(fade, placement, fade)
                                    )
                                }
                                item(key = "subtitles", contentType = ROW) {
                                    ListItem(
                                        selected = false,
                                        onClick = onSubtitles,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focus)
                                            .animateItem(fade, placement, fade),
                                        headlineContent = { Text(text = stringResource(R.string.subtitles)) },
                                        trailingContent = { Text(text = stringResource(R.string.subtitle_size_and_style)) },
                                        colors = tvCardColors(),
                                        shape = ListItemDefaults.shape(shape = TvMaterialTheme.shapes.medium)
                                    )
                                }
                            }

                            item(key = "appearance", contentType = HEADER) {
                                TvSectionHeader(
                                    text = stringResource(R.string.appearance),
                                    modifier = Modifier
                                        .padding(top = if (onSubtitles != null) SmallSpacing else 0.dp)
                                        .animateItem(fade, placement, fade)
                                )
                            }
                            item(key = "theme", contentType = ROW) {
                                ListItem(
                                    selected = false,
                                    onClick = onTheme,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(if (onSubtitles == null) Modifier.focusRequester(focus) else Modifier)
                                        .animateItem(fade, placement, fade),
                                    headlineContent = { Text(text = stringResource(R.string.theme)) },
                                    trailingContent = { Text(text = stringResource(themeMode.labelRes)) },
                                    colors = tvCardColors(),
                                    shape = ListItemDefaults.shape(shape = TvMaterialTheme.shapes.medium)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .onSizeChanged { snackbarHeight = it.height }
                ) {
                    snackbarHost()
                }
            }
        }
    }
}

@Composable
private fun TvTopBar(
    activeTab: TvTopTab,
    showBrand: Boolean,
    settingsFocus: FocusRequester? = null,
    onClickTab: (TvTopTab) -> Unit
) {
    var focusedTab by remember(activeTab) { mutableStateOf(activeTab) }
    val tabColors = TabDefaults.pillIndicatorTabColors(
        contentColor = TvMaterialTheme.colorScheme.onSurfaceVariant,
        inactiveContentColor = TvMaterialTheme.colorScheme.onSurfaceVariant,
        selectedContentColor = TvMaterialTheme.colorScheme.onSecondaryContainer,
        focusedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface,
        focusedSelectedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TabRow(
            selectedTabIndex = focusedTab.ordinal,
            modifier = Modifier.focusRestorer(),
            indicator = { tabPositions, doesTabRowHaveFocus ->
                if (!doesTabRowHaveFocus || focusedTab != activeTab) {
                    TabRowDefaults.PillIndicator(
                        currentTabPosition = tabPositions[activeTab.ordinal],
                        doesTabRowHaveFocus = false,
                        activeColor = TvMaterialTheme.colorScheme.secondaryContainer,
                        inactiveColor = TvMaterialTheme.colorScheme.secondaryContainer
                    )
                }
                if (doesTabRowHaveFocus) {
                    TabRowDefaults.PillIndicator(
                        currentTabPosition = tabPositions[focusedTab.ordinal],
                        doesTabRowHaveFocus = true,
                        activeColor = TvMaterialTheme.colorScheme.inverseSurface,
                        inactiveColor = Color.Transparent
                    )
                }
            }
        ) {
            TvTopTab.entries.forEach { tab ->
                Tab(
                    selected = tab == activeTab,
                    onFocus = { focusedTab = tab },
                    onClick = {
                        focusedTab = tab
                        onClickTab(tab)
                    },
                    colors = tabColors,
                    modifier = Modifier
                        .heightIn(min = TvMinTouchTarget)
                        .then(if (tab == TvTopTab.Settings && settingsFocus != null) Modifier.focusRequester(settingsFocus) else Modifier)
                ) {
                    Text(
                        text = stringResource(tab.labelRes),
                        style = TvMaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
            }
        }

        if (showBrand) {
            Spacer(modifier = Modifier.weight(1f))
            Icon(
                painter = painterResource(R.drawable.ic_play_circle),
                contentDescription = null,
                tint = TvMaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(TvBrandIconSize)
            )
            Spacer(modifier = Modifier.width(SmallSpacing))
            Text(
                text = stringResource(R.string.app_name),
                style = TvMaterialTheme.typography.titleMedium,
                color = TvMaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TvAllFilesCard(onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val description = if (onClick != null) {
        stringResource(R.string.all_files_access_description)
    } else {
        stringResource(
            R.string.all_files_access_description_adb,
            stringResource(R.string.all_files_access_command, LocalContext.current.packageName)
        )
    }
    if (onClick != null) {
        val interactionSource = remember { MutableInteractionSource() }
        val focused by interactionSource.collectIsFocusedAsState()
        ListItem(
            selected = false,
            onClick = onClick,
            interactionSource = interactionSource,
            modifier = modifier,
            leadingContent = {
                Icon(
                    painter = painterResource(R.drawable.ic_warning),
                    contentDescription = null,
                    tint = if (focused) LocalContentColor.current else TvMaterialTheme.colorScheme.error
                )
            },
            headlineContent = { Text(text = stringResource(R.string.all_files_access)) },
            supportingContent = { Text(text = description) },
            colors = tvCardColors(),
            shape = ListItemDefaults.shape(shape = TvMaterialTheme.shapes.medium)
        )
    } else {
        Surface(
            modifier = modifier,
            shape = TvMaterialTheme.shapes.medium,
            colors = SurfaceDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = TvMaterialTheme.colorScheme.onSurface
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_warning),
                    contentDescription = null,
                    tint = TvMaterialTheme.colorScheme.error
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.all_files_access),
                        style = TvMaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = description,
                        style = TvMaterialTheme.typography.bodyMedium,
                        color = TvMaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun TvVideoFrame(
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
            tint = TvMaterialTheme.colorScheme.onSurfaceVariant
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
private fun TvSectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = TvMaterialTheme.typography.labelLarge,
        color = TvMaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(bottom = 4.dp)
            .semantics { heading() }
    )
}

@Composable
private fun TvEmptyState(
    @DrawableRes symbol: Int,
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SmallSpacing, Alignment.CenterVertically)
    ) {
        Icon(
            painter = painterResource(symbol),
            contentDescription = null,
            tint = TvMaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(EmptyIconSize)
        )
        Text(
            text = title,
            style = TvMaterialTheme.typography.titleLarge,
            color = TvMaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        if (action != null) Box(modifier = Modifier.padding(top = SmallSpacing)) { action() }
    }
}

@Composable
private fun tvCardColors(): ListItemColors = ListItemDefaults.colors(
    containerColor = MaterialTheme.colorScheme.surfaceContainer,
    contentColor = TvMaterialTheme.colorScheme.onSurface,
    focusedContainerColor = TvMaterialTheme.colorScheme.inverseSurface,
    focusedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
    disabledContentColor = TvMaterialTheme.colorScheme.onSurface
)

@Composable
private fun tvPrimaryButtonColors(): ButtonColors = ButtonDefaults.colors(
    containerColor = TvMaterialTheme.colorScheme.secondaryContainer,
    contentColor = TvMaterialTheme.colorScheme.onSecondaryContainer,
    focusedContainerColor = TvMaterialTheme.colorScheme.inverseSurface,
    focusedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface,
    pressedContainerColor = TvMaterialTheme.colorScheme.inverseSurface,
    pressedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface
)

@Composable
private fun tvIconButtonColors(): ButtonColors = IconButtonDefaults.colors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor = TvMaterialTheme.colorScheme.onSurface,
    focusedContainerColor = TvMaterialTheme.colorScheme.inverseSurface,
    focusedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface,
    pressedContainerColor = TvMaterialTheme.colorScheme.inverseSurface,
    pressedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface
)

private fun FocusRequester.tryFocus(): Boolean = runCatching { requestFocus() }.getOrDefault(false)

private fun FocusRequester.requestFocusSafely() {
    val _ = tryFocus()
}
