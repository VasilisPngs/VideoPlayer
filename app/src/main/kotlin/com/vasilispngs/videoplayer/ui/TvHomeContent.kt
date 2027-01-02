package com.vasilispngs.videoplayer.ui

import android.util.Size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.data.Playback
import com.vasilispngs.videoplayer.data.Thumbnails
import com.vasilispngs.videoplayer.data.Volume
import com.vasilispngs.videoplayer.data.fileName
import com.vasilispngs.videoplayer.ui.components.AllFilesItem
import com.vasilispngs.videoplayer.ui.components.CONTINUE_CARD_ASPECT_RATIO
import com.vasilispngs.videoplayer.ui.components.ConfirmRemoveDialog
import com.vasilispngs.videoplayer.ui.components.ContentMargin
import com.vasilispngs.videoplayer.ui.components.EmptyState
import com.vasilispngs.videoplayer.ui.components.SmallSpacing
import com.vasilispngs.videoplayer.ui.components.TvContinueCard
import com.vasilispngs.videoplayer.ui.components.TvMaxPaneWidth
import com.vasilispngs.videoplayer.ui.components.TvVolumeCard
import com.vasilispngs.videoplayer.ui.components.requestFocusSafely
import com.vasilispngs.videoplayer.ui.components.tryFocus
import com.vasilispngs.videoplayer.ui.components.tvFocusScale

private val TvSectionSpacing = 20.dp
private val TvCardGap = 20.dp
private val TvContinueCardWidth = 196.dp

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
    snackbarHostState: SnackbarHostState?,
    snackbarFocus: FocusRequester?,
    snackbarHost: @Composable () -> Unit,
    embedded: Boolean,
    focusContent: Boolean,
    onFocusConsumed: () -> Unit,
    externalBottomPadding: Dp,
    externalHomeRailFocus: FocusRequester?,
    onHasContentChange: (Boolean) -> Unit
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
    val localHomeRailFocus = remember { FocusRequester() }
    val homeRailFocus = externalHomeRailFocus ?: localHomeRailFocus
    val targetFocus = remember { FocusRequester() }
    val localSnackbarFocus = remember { FocusRequester() }
    val resolvedSnackbarFocus = snackbarFocus ?: localSnackbarFocus
    val snackbarAction = snackbarHostState?.currentSnackbarData?.visuals?.actionLabel != null
    var focusedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var removeTarget by remember { mutableStateOf<Playback?>(null) }
    var removedUri by remember { mutableStateOf<String?>(null) }
    val currentReturnedConsumed by rememberUpdatedState(onReturnedUriConsumed)
    val currentFocusConsumed by rememberUpdatedState(onFocusConsumed)
    val currentHasContentChange by rememberUpdatedState(onHasContentChange)
    val density = LocalDensity.current
    val cardThumbSize = remember(density) {
        with(density) {
            Size(TvContinueCardWidth.roundToPx(), (TvContinueCardWidth / CONTINUE_CARD_ASPECT_RATIO).roundToPx())
        }
    }
    val motion = MaterialTheme.motionScheme
    val fade = motion.defaultEffectsSpec<Float>()
    val placement = motion.defaultSpatialSpec<IntOffset>()
    val canScroll by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }

    LaunchedEffect(hasContent) {
        currentHasContentChange(hasContent)
    }

    LaunchedEffect(loaded, hasContent) {
        if (loaded && !hasContent) homeRailFocus.requestFocusSafely()
    }

    LaunchedEffect(removedUri, progress, hasContent) {
        val removed = removedUri ?: return@LaunchedEffect
        if (progress.any { it.uri == removed }) return@LaunchedEffect
        removedUri = null
        if (!hasContent) {
            homeRailFocus.requestFocusSafely()
            return@LaunchedEffect
        }
        withFrameNanos { }
        if (!targetFocus.tryFocus()) {
            withFrameNanos { }
            if (!targetFocus.tryFocus()) {
                focus.requestFocusSafely()
            }
        }
    }

    LaunchedEffect(loaded, returnedUri, progress, usb) {
        if (!loaded) return@LaunchedEffect
        val pendingReturn = returnedUri ?: return@LaunchedEffect
        val continueIndex = progress.indexOfFirst { it.uri == pendingReturn }
        val volumeIndex = usb.indexOfFirst { it.uri.toString() == pendingReturn }
        if (continueIndex < 0 && volumeIndex < 0) {
            currentReturnedConsumed()
            return@LaunchedEffect
        }
        if (focusedKey != pendingReturn) {
            focusedKey = pendingReturn
            withFrameNanos { }
        }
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
        currentReturnedConsumed()
        currentFocusConsumed()
    }

    val initialKey = when {
        progress.isNotEmpty() -> progress.first().uri
        !allFiles && onAllFiles != null -> ALL_FILES
        usb.isNotEmpty() -> usb.first().uri.toString()
        else -> null
    }
    val activeFocusKey = focusedKey?.takeIf { key ->
        progress.any { it.uri == key } ||
            usb.any { it.uri.toString() == key } ||
            (key == ALL_FILES && !allFiles && onAllFiles != null)
    } ?: initialKey

    LaunchedEffect(loaded, focusContent) {
        if (!loaded || !focusContent) return@LaunchedEffect
        if (returnedUri != null && (progress.any { it.uri == returnedUri } || usb.any { it.uri.toString() == returnedUri })) {
            return@LaunchedEffect
        }
        if (!hasContent) {
            homeRailFocus.requestFocusSafely()
            currentFocusConsumed()
            return@LaunchedEffect
        }
        val continueIndex = activeFocusKey?.let { key -> progress.indexOfFirst { it.uri == key } } ?: -1
        val volumeIndex = activeFocusKey?.let { key -> usb.indexOfFirst { it.uri.toString() == key } } ?: -1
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
        currentFocusConsumed()
    }

    val continueIsBottom = progress.isNotEmpty() && usb.isEmpty() && (allFiles || onAllFiles == null)
    val allFilesIsBottom = !allFiles && onAllFiles != null && usb.isEmpty()

    val paneBody: @Composable (Dp) -> Unit = { bottomPadding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= 560.dp
            val cardWidth = if (wide) TvContinueCardWidth else (maxWidth - 64.dp).coerceIn(160.dp, TvContinueCardWidth)
            val emptyMinHeight = (maxHeight - bottomPadding).coerceAtLeast(0.dp)
            LazyColumn(
                state = listState,
                userScrollEnabled = canScroll,
                modifier = Modifier
                    .fillMaxSize()
                    .focusRequester(focus)
                    .focusRestorer(),
                contentPadding = PaddingValues(top = SmallSpacing, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(TvSectionSpacing)
            ) {
                if (!loaded) return@LazyColumn

                if (empty) {
                    item(key = EMPTY, contentType = EMPTY) {
                        EmptyState(
                            symbol = R.drawable.ic_usb_large,
                            title = stringResource(R.string.usb_empty),
                            modifier = Modifier
                                .heightIn(min = emptyMinHeight)
                                .animateItem(fade, placement, fade)
                        )
                    }
                    return@LazyColumn
                }

                if (progress.isNotEmpty()) {
                    item(key = "continue", contentType = HEADER) {
                        Column(modifier = Modifier.animateItem(fade, placement, fade)) {
                            Text(
                                text = stringResource(R.string.continue_watching),
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier
                                    .padding(start = ContentMargin, bottom = SmallSpacing)
                                    .semantics { heading() }
                            )

                            LazyRow(
                                state = continueRowState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRestorer(),
                                contentPadding = PaddingValues(horizontal = ContentMargin, vertical = SmallSpacing),
                                horizontalArrangement = Arrangement.spacedBy(TvCardGap)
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
                                            .then(if (item.uri == activeFocusKey) Modifier.focusRequester(targetFocus) else Modifier)
                                            .onFocusEvent { if (it.hasFocus) focusedKey = item.uri }
                                            .then(
                                                if (continueIsBottom && snackbarAction) {
                                                    Modifier.focusProperties { down = resolvedSnackbarFocus }
                                                } else {
                                                    Modifier
                                                }
                                            )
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
                            verticalArrangement = Arrangement.spacedBy(SmallSpacing)
                        ) {
                            Text(
                                text = stringResource(R.string.sources),
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier
                                    .padding(start = ContentMargin)
                                    .semantics { heading() }
                            )

                            if (!allFiles) {
                                AllFilesItem(
                                    count = 1,
                                    onClick = onAllFiles?.let { action ->
                                        {
                                            focusedKey = ALL_FILES
                                            action()
                                        }
                                    },
                                    modifier = Modifier
                                        .padding(horizontal = ContentMargin)
                                        .widthIn(max = TvMaxPaneWidth)
                                        .fillMaxWidth()
                                        .tvFocusScale(enabled = onAllFiles != null)
                                        .then(
                                            if (onAllFiles != null) {
                                                Modifier
                                                    .then(if (activeFocusKey == ALL_FILES) Modifier.focusRequester(targetFocus) else Modifier)
                                                    .onFocusEvent { if (it.hasFocus) focusedKey = ALL_FILES }
                                                    .then(
                                                        if (allFilesIsBottom && snackbarAction) {
                                                            Modifier.focusProperties { down = resolvedSnackbarFocus }
                                                        } else {
                                                            Modifier
                                                        }
                                                    )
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
                                    contentPadding = PaddingValues(horizontal = ContentMargin, vertical = SmallSpacing),
                                    horizontalArrangement = Arrangement.spacedBy(TvCardGap)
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
                                                .then(if (volumeKey == activeFocusKey) Modifier.focusRequester(targetFocus) else Modifier)
                                                .onFocusEvent { if (it.hasFocus) focusedKey = volumeKey }
                                                .then(
                                                    if (snackbarAction) {
                                                        Modifier.focusProperties { down = resolvedSnackbarFocus }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (embedded) {
        paneBody(ContentMargin + externalBottomPadding)
    } else {
        TvStandaloneShell(
            activeDestination = TvDestination.Home,
            homeRailFocus = homeRailFocus,
            contentFocus = if (hasContent) focus else if (snackbarAction) resolvedSnackbarFocus else FocusRequester.Default,
            onSelectDestination = { destination ->
                if (destination == TvDestination.Settings) onSettings()
            },
            snackbarHostState = snackbarHostState,
            snackbarFocus = resolvedSnackbarFocus,
            snackbarUpFocus = if (hasContent) focus else homeRailFocus,
            snackbarHost = snackbarHost
        ) { bottomPadding ->
            paneBody(bottomPadding)
        }
    }

    removeTarget?.let { target ->
        val title = remember(target.uri) { target.uri.toUri().fileName }
        ConfirmRemoveDialog(
            title = stringResource(R.string.remove_named, title),
            television = true,
            onDismiss = { removeTarget = null },
            onConfirm = {
                val index = progress.indexOfFirst { it.uri == target.uri }
                focusedKey = progress.getOrNull(index + 1)?.uri
                    ?: progress.getOrNull(index - 1)?.uri
                    ?: if (!allFiles && onAllFiles != null) ALL_FILES else usb.firstOrNull()?.uri?.toString()
                removedUri = target.uri
                onForget(target.uri)
                removeTarget = null
            }
        )
    }
}
