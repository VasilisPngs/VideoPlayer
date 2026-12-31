package com.vasilispngs.videoplayer.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import android.util.Size
import androidx.activity.compose.ReportDrawnWhen
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.data.Playback
import com.vasilispngs.videoplayer.data.Thumbnails
import com.vasilispngs.videoplayer.data.Volume
import com.vasilispngs.videoplayer.data.fileName
import com.vasilispngs.videoplayer.ui.components.ActionTooltip
import com.vasilispngs.videoplayer.ui.components.BarAction
import com.vasilispngs.videoplayer.ui.components.ConfirmRemoveDialog
import com.vasilispngs.videoplayer.ui.components.ContentMargin
import com.vasilispngs.videoplayer.ui.components.EmptyState
import com.vasilispngs.videoplayer.ui.components.ListScreen
import com.vasilispngs.videoplayer.ui.components.SectionHeader
import com.vasilispngs.videoplayer.ui.components.SmallSpacing
import com.vasilispngs.videoplayer.ui.components.TV_BUTTON_FOCUS_SCALE
import com.vasilispngs.videoplayer.ui.components.TvMaxPaneWidth
import com.vasilispngs.videoplayer.ui.components.isTelevision
import com.vasilispngs.videoplayer.ui.components.listItemColors
import com.vasilispngs.videoplayer.ui.components.requestFocusSafely
import com.vasilispngs.videoplayer.ui.components.tryFocus
import com.vasilispngs.videoplayer.ui.components.tvFocusScale
import kotlin.math.ceil

internal const val MILLIS_PER_MINUTE = 60_000.0
private const val ALL_FILES = "all-files"
private const val CONTINUE_CARD_ASPECT_RATIO = 16f / 9f
private val TvSectionSpacing = 20.dp
private val TvCardGap = 20.dp
private val TvContinueCardWidth = 196.dp
private val TvSourceCardMinWidth = 200.dp
private val TvSourceCardMinHeight = 56.dp

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    thumbnails: Thumbnails,
    onOpen: (Screen) -> Unit,
    onSettings: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    barState: TopAppBarState = rememberTopAppBarState(),
    focus: FocusRequester = remember { FocusRequester() },
    returnedUri: String? = null,
    onReturnedUriConsumed: () -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    snackbarFocus: FocusRequester? = null,
    snackbarAction: Boolean = false,
    snackbarHost: @Composable () -> Unit = {},
    embedded: Boolean = false,
    focusContent: Boolean = true,
    onFocusConsumed: () -> Unit = {},
    externalBottomPadding: Dp = 0.dp,
    externalHomeRailFocus: FocusRequester? = null,
    onHasContentChange: (Boolean) -> Unit = {}
) {
    val volumes by viewModel.volumes.collectAsStateWithLifecycle()
    val inProgress by viewModel.inProgress.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var allFiles by remember { mutableStateOf(Environment.isExternalStorageManager()) }
    val allFilesSettings = remember(context) { context.allFilesSettings() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { allFiles = Environment.isExternalStorageManager() }

    HomeContent(
        volumes = volumes,
        inProgress = inProgress,
        allFiles = allFiles,
        onAllFiles = allFilesSettings?.let { intent -> { context.open(intent) } },
        thumbnails = thumbnails,
        listState = listState,
        barState = barState,
        focus = focus,
        onOpen = onOpen,
        onSettings = onSettings,
        onForget = viewModel::forgetPlayback,
        returnedUri = returnedUri,
        onReturnedUriConsumed = onReturnedUriConsumed,
        snackbarHostState = snackbarHostState,
        snackbarFocus = snackbarFocus,
        snackbarAction = snackbarAction,
        snackbarHost = snackbarHost,
        embedded = embedded,
        focusContent = focusContent,
        onFocusConsumed = onFocusConsumed,
        externalBottomPadding = externalBottomPadding,
        externalHomeRailFocus = externalHomeRailFocus,
        onHasContentChange = onHasContentChange
    )
}

@Composable
internal fun HomeContent(
    volumes: List<Volume>?,
    inProgress: List<Playback>?,
    allFiles: Boolean,
    onAllFiles: (() -> Unit)?,
    thumbnails: Thumbnails,
    listState: LazyListState,
    barState: TopAppBarState,
    focus: FocusRequester,
    onOpen: (Screen) -> Unit,
    onSettings: () -> Unit = {},
    onForget: (String) -> Unit = {},
    returnedUri: String? = null,
    onReturnedUriConsumed: () -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    snackbarFocus: FocusRequester? = null,
    snackbarAction: Boolean = false,
    snackbarHost: @Composable () -> Unit = {},
    television: Boolean = isTelevision(),
    embedded: Boolean = false,
    focusContent: Boolean = true,
    onFocusConsumed: () -> Unit = {},
    externalBottomPadding: Dp = 0.dp,
    externalHomeRailFocus: FocusRequester? = null,
    onHasContentChange: (Boolean) -> Unit = {}
) {
    val loaded = volumes != null && inProgress != null
    ReportDrawnWhen { loaded }
    if (television) {
        TvHomeContent(
            volumes = volumes,
            inProgress = inProgress,
            allFiles = allFiles,
            onAllFiles = onAllFiles,
            thumbnails = thumbnails,
            listState = listState,
            focus = focus,
            onOpen = onOpen,
            onSettings = onSettings,
            onForget = onForget,
            returnedUri = returnedUri,
            onReturnedUriConsumed = onReturnedUriConsumed,
            snackbarHostState = snackbarHostState,
            snackbarFocus = snackbarFocus,
            snackbarHost = snackbarHost,
            embedded = embedded,
            focusContent = focusContent,
            onFocusConsumed = onFocusConsumed,
            externalBottomPadding = externalBottomPadding,
            externalHomeRailFocus = externalHomeRailFocus,
            onHasContentChange = onHasContentChange
        )
        return
    }
    val progress = inProgress.orEmpty()
    val usb = volumes.orEmpty()
    val warning = if (allFiles) 0 else 1
    val sources = warning + usb.size
    val empty = loaded && progress.isEmpty() && sources == 0
    val hasContent = loaded && (progress.isNotEmpty() || usb.isNotEmpty() || (!allFiles && onAllFiles != null))
    val settingsFocus = remember { FocusRequester() }
    val targetFocus = remember { FocusRequester() }
    var focusedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val inputModeManager = LocalInputModeManager.current
    val currentReturnedConsumed by rememberUpdatedState(onReturnedUriConsumed)
    val settingsDown = when {
        hasContent -> focus
        snackbarAction && snackbarFocus != null -> snackbarFocus
        else -> FocusRequester.Default
    }
    val focusableIndices = buildMap {
        var index = 0
        if (progress.isNotEmpty()) {
            index++
            progress.forEach { item -> this[item.uri] = index++ }
        }
        if (sources > 0) {
            index++
            if (!allFiles) {
                if (onAllFiles != null) this[ALL_FILES] = index
                index++
            }
            usb.forEach { volume -> this[volume.uri.toString()] = index++ }
        }
    }
    val thumbnailSize = rememberThumbnailSize()
    val motion = MaterialTheme.motionScheme
    val fade = motion.defaultEffectsSpec<Float>()
    val placement = motion.defaultSpatialSpec<IntOffset>()
    val rowRequesters = remember { HashMap<String, FocusRequester>() }

    LaunchedEffect(loaded, returnedUri, focusableIndices) {
        if (!loaded) return@LaunchedEffect
        val pendingReturn = returnedUri ?: return@LaunchedEffect
        val returnIndex = focusableIndices[pendingReturn] ?: return@LaunchedEffect
        if (focusedKey != pendingReturn) {
            focusedKey = pendingReturn
            withFrameNanos { }
        }
        if (inputModeManager.inputMode == InputMode.Keyboard) {
            if (listState.layoutInfo.visibleItemsInfo.none { it.index == returnIndex }) {
                listState.scrollToItem(returnIndex)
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
        if (returnedUri != null && returnedUri in focusableIndices) return@LaunchedEffect
        if (!hasContent) {
            settingsFocus.requestFocusSafely()
            return@LaunchedEffect
        }
        val targetIndex = focusedKey?.let(focusableIndices::get) ?: -1
        if (targetIndex >= 0) {
            if (listState.layoutInfo.visibleItemsInfo.none { it.index == targetIndex }) {
                listState.scrollToItem(targetIndex)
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

    ListScreen(
        title = stringResource(R.string.app_name),
        focus = focus,
        onBack = null,
        listState = listState,
        barState = barState,
        actions = {
            BarAction(
                icon = R.drawable.ic_settings,
                label = stringResource(R.string.settings),
                onClick = onSettings,
                modifier = Modifier
                    .focusRequester(settingsFocus)
                    .focusProperties { down = settingsDown }
            )
        },
        snackbarHost = snackbarHost
    ) { contentPadding, emptyMinHeight, nestedScroll, canScroll, reveal ->
        LazyColumn(
            state = listState,
            userScrollEnabled = canScroll,
            modifier = Modifier
                .fillMaxSize()
                .then(if (nestedScroll != null) Modifier.nestedScroll(nestedScroll) else Modifier)
                .focusRequester(focus)
                .focusRestorer(),
            contentPadding = contentPadding,
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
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
                    SectionHeader(text = stringResource(R.string.continue_watching), modifier = Modifier.animateItem(fade, placement, fade))
                }
                itemsIndexed(progress, key = { _, item -> "${item.uri}#${item.size}" }, contentType = { _, _ -> ROW }) { index, item ->
                    val key = "${item.uri}#${item.size}"
                    val rowFocus = remember { FocusRequester() }
                    DisposableEffect(rowRequesters, key) {
                        rowRequesters[key] = rowFocus
                        onDispose { rowRequesters.remove(key) }
                    }
                    val neighborKey = progress.getOrNull(index + 1)?.let { "${it.uri}#${it.size}" }
                        ?: progress.getOrNull(index - 1)?.let { "${it.uri}#${it.size}" }
                    ContinueItem(
                        item = item,
                        index = index,
                        count = progress.size,
                        rowFocus = rowFocus,
                        focusNeighborRow = { neighborKey?.let(rowRequesters::get)?.tryFocus() == true },
                        thumbnails = thumbnails,
                        thumbnailSize = thumbnailSize,
                        onClick = {
                            focusedKey = item.uri
                            onOpen(Screen.Player(item.uri))
                        },
                        onRemove = { onForget(item.uri) },
                        modifier = (if (index == 0) reveal.modifier else Modifier)
                            .animateItem(fade, placement, fade)
                            .then(if (item.uri == focusedKey) Modifier.focusRequester(targetFocus) else Modifier)
                            .onFocusEvent { if (it.hasFocus) focusedKey = item.uri }
                    )
                }
            }
            if (sources > 0) {
                item(key = "sources", contentType = HEADER) {
                    SectionHeader(text = stringResource(R.string.sources), modifier = Modifier.animateItem(fade, placement, fade))
                }
                if (!allFiles) {
                    item(key = ALL_FILES, contentType = ROW) {
                        AllFilesItem(
                            count = sources,
                            onClick = onAllFiles?.let { action ->
                                {
                                    focusedKey = ALL_FILES
                                    action()
                                }
                            },
                            modifier = (if (progress.isEmpty() && onAllFiles != null) reveal.modifier else Modifier)
                                .animateItem(fade, placement, fade)
                                .then(
                                    if (onAllFiles != null) {
                                        Modifier
                                            .then(if (focusedKey == ALL_FILES) Modifier.focusRequester(targetFocus) else Modifier)
                                            .onFocusEvent { if (it.hasFocus) focusedKey = ALL_FILES }
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }
                }
                itemsIndexed(usb, key = { _, volume -> volume.uri.toString() }, contentType = { _, _ -> ROW }) { index, volume ->
                    val volumeKey = volume.uri.toString()
                    VolumeItem(
                        volume = volume,
                        index = warning + index,
                        count = sources,
                        onClick = {
                            focusedKey = volumeKey
                            onOpen(Screen.Folder(volumeKey, volume.name))
                        },
                        modifier = (if (progress.isEmpty() && (allFiles || onAllFiles == null) && index == 0) reveal.modifier else Modifier)
                            .animateItem(fade, placement, fade)
                            .then(if (volumeKey == focusedKey) Modifier.focusRequester(targetFocus) else Modifier)
                            .onFocusEvent { if (it.hasFocus) focusedKey = volumeKey }
                    )
                }
            }
        }
    }
}

@Composable
private fun TvHomeContent(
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
                onForget(target.uri)
                removeTarget = null
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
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
private fun TvVolumeCard(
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
private fun ContinueItem(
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
                val minutes = ceil((item.durationMs - item.positionMs) / MILLIS_PER_MINUTE).toInt()
                Text(text = pluralStringResource(R.plurals.minutes_left, minutes, minutes))
            }
        } else {
            null
        }
    ) {
        Text(text = title)
    }
}

@Composable
private fun AllFilesItem(count: Int, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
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
private fun VolumeItem(volume: Volume, index: Int, count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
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

private fun Context.allFilesSettings(): Intent? =
    Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.fromParts("package", packageName, null))
        .takeIf { packageManager.resolveActivity(it, PackageManager.ResolveInfoFlags.of(0)) != null }

internal fun Context.open(intent: Intent) {
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
    }
}

internal const val HEADER = "header"
internal const val ROW = "row"
internal const val EMPTY = "empty"
