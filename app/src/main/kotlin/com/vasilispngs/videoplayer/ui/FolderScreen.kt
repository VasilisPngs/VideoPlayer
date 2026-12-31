package com.vasilispngs.videoplayer.ui

import android.util.Size
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.data.Entry
import com.vasilispngs.videoplayer.data.Kind
import com.vasilispngs.videoplayer.data.Playback
import com.vasilispngs.videoplayer.data.Thumbnails
import com.vasilispngs.videoplayer.ui.components.ContentMargin
import com.vasilispngs.videoplayer.ui.components.EmptyState
import com.vasilispngs.videoplayer.ui.components.ListScreen
import com.vasilispngs.videoplayer.ui.components.SmallSpacing
import com.vasilispngs.videoplayer.ui.components.TV_BUTTON_FOCUS_SCALE
import com.vasilispngs.videoplayer.ui.components.Thumbnail
import com.vasilispngs.videoplayer.ui.components.TvMaxPaneWidth
import com.vasilispngs.videoplayer.ui.components.formatRemainingTime
import com.vasilispngs.videoplayer.ui.components.isTelevision
import com.vasilispngs.videoplayer.ui.components.listItemColors
import com.vasilispngs.videoplayer.ui.components.rememberThumbnailSize
import com.vasilispngs.videoplayer.ui.components.requestFocusSafely
import com.vasilispngs.videoplayer.ui.components.tryFocus
import com.vasilispngs.videoplayer.ui.components.tvFocusScale

@Composable
fun FolderScreen(
    title: String,
    viewModel: FolderViewModel,
    thumbnails: Thumbnails,
    onOpen: (Screen) -> Unit,
    onBack: () -> Unit,
    focus: FocusRequester = remember { FocusRequester() },
    returnedUri: String? = null,
    onReturnedUriConsumed: () -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    snackbarFocus: FocusRequester? = null,
    snackbarAction: Boolean = false,
    snackbarHost: @Composable () -> Unit = {},
    embedded: Boolean = false,
    externalBottomPadding: Dp = 0.dp,
    snackbarUpActive: Boolean = true,
    onSnackbarUpFocusChange: (FocusRequester) -> Unit = {},
    railFocus: FocusRequester? = null
) {
    val listing by viewModel.listing.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    FolderContent(
        title = title,
        listing = listing,
        thumbnails = thumbnails,
        onOpen = onOpen,
        onBack = onBack,
        onRetry = viewModel::retry,
        progress = progress,
        focus = focus,
        returnedUri = returnedUri,
        onReturnedUriConsumed = onReturnedUriConsumed,
        snackbarHostState = snackbarHostState,
        snackbarFocus = snackbarFocus,
        snackbarAction = snackbarAction,
        snackbarHost = snackbarHost,
        embedded = embedded,
        externalBottomPadding = externalBottomPadding,
        snackbarUpActive = snackbarUpActive,
        onSnackbarUpFocusChange = onSnackbarUpFocusChange,
        railFocus = railFocus
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun FolderContent(
    title: String,
    listing: Listing,
    thumbnails: Thumbnails,
    onOpen: (Screen) -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit = {},
    progress: Map<Pair<String, Long>, Playback> = emptyMap(),
    focus: FocusRequester = remember { FocusRequester() },
    returnedUri: String? = null,
    onReturnedUriConsumed: () -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    snackbarFocus: FocusRequester? = null,
    snackbarAction: Boolean = false,
    snackbarHost: @Composable () -> Unit = {},
    television: Boolean = isTelevision(),
    embedded: Boolean = false,
    externalBottomPadding: Dp = 0.dp,
    snackbarUpActive: Boolean = true,
    onSnackbarUpFocusChange: (FocusRequester) -> Unit = {},
    railFocus: FocusRequester? = null
) {
    val entries = (listing as? Listing.Loaded)?.entries
    val lastFocusableIndex = entries?.indexOfLast { it.kind != Kind.File } ?: -1
    val hasContent = lastFocusableIndex >= 0 || listing is Listing.Failed
    val listState = rememberLazyListState()
    val targetFocus = remember { FocusRequester() }
    var focusedKey by rememberSaveable { mutableStateOf<String?>(null) }
    val inputModeManager = LocalInputModeManager.current
    val currentReturnedConsumed by rememberUpdatedState(onReturnedUriConsumed)
    val thumbnailSize = rememberThumbnailSize()
    val motion = MaterialTheme.motionScheme
    val fade = motion.defaultEffectsSpec<Float>()
    val placement = motion.defaultSpatialSpec<IntOffset>()

    LaunchedEffect(entries != null, hasContent, returnedUri) {
        val currentEntries = entries
        var targetKey = focusedKey
        val shouldConsumeReturn = returnedUri != null && currentEntries != null
        if (shouldConsumeReturn) {
            if (currentEntries.any { it.kind != Kind.File && it.uri.toString() == returnedUri }) {
                if (focusedKey != returnedUri) {
                    focusedKey = returnedUri
                    targetKey = returnedUri
                    withFrameNanos { }
                }
            }
        }
        if (hasContent && (television || inputModeManager.inputMode == InputMode.Keyboard)) {
            val targetIndex = if (targetKey != null && currentEntries != null) {
                currentEntries.indexOfFirst { it.kind != Kind.File && it.uri.toString() == targetKey }
            } else {
                -1
            }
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
        if (shouldConsumeReturn) currentReturnedConsumed()
    }

    if (television) {
        val canScroll by remember(listState) {
            derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
        }
        val backFocus = remember { FocusRequester() }
        val retryFocus = remember { FocusRequester() }
        val localSnackbarFocus = remember { FocusRequester() }
        val resolvedSnackbarFocus = snackbarFocus ?: localSnackbarFocus
        val hasSnackbarAction = snackbarAction || snackbarHostState?.currentSnackbarData?.visuals?.actionLabel != null
        val upFocus = when {
            listing is Listing.Failed -> retryFocus
            hasContent -> focus
            else -> backFocus
        }
        val currentSnackbarUpFocusChange by rememberUpdatedState(onSnackbarUpFocusChange)

        LaunchedEffect(snackbarUpActive, upFocus) {
            if (snackbarUpActive) currentSnackbarUpFocusChange(upFocus)
        }

        LaunchedEffect(listing) {
            when (listing) {
                Listing.Failed -> retryFocus.requestFocusSafely()
                is Listing.Loaded if lastFocusableIndex < 0 -> backFocus.requestFocusSafely()
                else -> Unit
            }
        }

        val paneBody: @Composable (Dp) -> Unit = { bottomPadding ->
            Column(
                modifier = Modifier
                    .widthIn(max = TvMaxPaneWidth)
                    .fillMaxWidth()
                    .fillMaxHeight()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = SmallSpacing, top = SmallSpacing, end = ContentMargin, bottom = SmallSpacing),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(SmallSpacing)
                ) {
                    IconButton(
                        onClick = onBack,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier
                            .focusRequester(backFocus)
                            .focusProperties {
                                if (railFocus != null) start = railFocus
                                if (!hasContent && hasSnackbarAction) down = resolvedSnackbarFocus
                            }
                            .tvFocusScale(focusedScale = TV_BUTTON_FOCUS_SCALE)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .semantics { heading() }
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val emptyMinHeight = (maxHeight - SmallSpacing - bottomPadding).coerceAtLeast(0.dp)
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = canScroll,
                        modifier = Modifier
                            .fillMaxSize()
                            .focusRequester(focus)
                            .focusRestorer(),
                        contentPadding = PaddingValues(
                            start = ContentMargin,
                            top = SmallSpacing,
                            end = ContentMargin,
                            bottom = bottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                    ) {
                        when (val current = listing) {
                            Listing.Loading -> Unit
                            Listing.Failed -> item(key = EMPTY, contentType = EMPTY) {
                                EmptyState(
                                    symbol = R.drawable.ic_warning_large,
                                    title = stringResource(R.string.folder_failed),
                                    modifier = Modifier
                                        .heightIn(min = emptyMinHeight)
                                        .animateItem(fade, placement, fade)
                                ) {
                                    Button(
                                        onClick = onRetry,
                                        shapes = ButtonDefaults.shapes(),
                                        modifier = Modifier
                                            .focusRequester(retryFocus)
                                            .then(
                                                if (hasSnackbarAction) {
                                                    Modifier.focusProperties { down = resolvedSnackbarFocus }
                                                } else {
                                                    Modifier
                                                }
                                            )
                                            .tvFocusScale(focusedScale = TV_BUTTON_FOCUS_SCALE)
                                    ) {
                                        Text(text = stringResource(R.string.try_again))
                                    }
                                }
                            }
                            is Listing.Loaded if current.entries.isEmpty() -> item(key = EMPTY, contentType = EMPTY) {
                                EmptyState(
                                    symbol = R.drawable.ic_folder_large,
                                    title = stringResource(R.string.folder_empty),
                                    modifier = Modifier
                                        .heightIn(min = emptyMinHeight)
                                        .animateItem(fade, placement, fade)
                                )
                            }
                            is Listing.Loaded -> itemsIndexed(
                                items = current.entries,
                                key = { _, entry -> entry.uri.toString() },
                                contentType = { _, entry -> entry.kind }
                            ) { index, entry ->
                                val itemKey = entry.uri.toString()
                                val saved = if (entry.kind == Kind.Video) progress[itemKey to entry.size] else null
                                EntryItem(
                                    entry = entry,
                                    saved = saved,
                                    index = index,
                                    count = current.entries.size,
                                    thumbnails = thumbnails,
                                    thumbnailSize = thumbnailSize,
                                    showProgressOverlay = true,
                                    onClick = when (entry.kind) {
                                        Kind.Folder -> {
                                            {
                                                focusedKey = itemKey
                                                onOpen(Screen.Folder(itemKey, entry.name))
                                            }
                                        }
                                        Kind.Video -> {
                                            {
                                                focusedKey = itemKey
                                                onOpen(Screen.Player(itemKey))
                                            }
                                        }
                                        Kind.File -> null
                                    },
                                    modifier = Modifier
                                        .animateItem(fade, placement, fade)
                                        .tvFocusScale(enabled = entry.kind != Kind.File)
                                        .then(
                                            if (entry.kind != Kind.File) {
                                                Modifier
                                                    .then(if (itemKey == focusedKey) Modifier.focusRequester(targetFocus) else Modifier)
                                                    .onFocusEvent { if (it.hasFocus) focusedKey = itemKey }
                                                    .then(
                                                        if (index == lastFocusableIndex && hasSnackbarAction) {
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
        }

        if (embedded) {
            paneBody(ContentMargin + externalBottomPadding)
        } else {
            val homeRailFocus = remember { FocusRequester() }
            TvStandaloneShell(
                activeDestination = TvDestination.Home,
                homeRailFocus = homeRailFocus,
                contentFocus = upFocus,
                onSelectDestination = { destination ->
                    if (destination == TvDestination.Home) onBack()
                },
                snackbarHostState = snackbarHostState,
                snackbarFocus = resolvedSnackbarFocus,
                snackbarUpFocus = upFocus,
                snackbarHost = snackbarHost,
                autoSwitchOnFocus = false
            ) { bottomPadding ->
                paneBody(bottomPadding)
            }
        }
        return
    }

    ListScreen(
        title = title,
        focus = focus,
        onBack = onBack,
        listState = listState,
        hasContent = hasContent,
        snackbarFocus = snackbarFocus,
        snackbarAction = snackbarAction,
        snackbarHost = snackbarHost
    ) { contentPadding, emptyMinHeight, nestedScroll, canScroll, reveal ->
        Box(modifier = Modifier.fillMaxSize()) {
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
                when (val current = listing) {
                    Listing.Loading -> Unit
                    Listing.Failed -> item(key = EMPTY, contentType = EMPTY) {
                        EmptyState(
                            symbol = R.drawable.ic_warning_large,
                            title = stringResource(R.string.folder_failed),
                            modifier = Modifier
                                .heightIn(min = emptyMinHeight)
                                .animateItem(fade, placement, fade)
                        ) {
                            Button(onClick = onRetry, shapes = ButtonDefaults.shapes()) {
                                Text(text = stringResource(R.string.try_again))
                            }
                        }
                    }
                    is Listing.Loaded if current.entries.isEmpty() -> item(key = EMPTY, contentType = EMPTY) {
                        EmptyState(
                            symbol = R.drawable.ic_folder_large,
                            title = stringResource(R.string.folder_empty),
                            modifier = Modifier
                                .heightIn(min = emptyMinHeight)
                                .animateItem(fade, placement, fade)
                        )
                    }
                    is Listing.Loaded -> itemsIndexed(
                        items = current.entries,
                        key = { _, entry -> entry.uri.toString() },
                        contentType = { _, entry -> entry.kind }
                    ) { index, entry ->
                        val itemKey = entry.uri.toString()
                        val saved = if (entry.kind == Kind.Video) progress[itemKey to entry.size] else null
                        EntryItem(
                            entry = entry,
                            saved = saved,
                            index = index,
                            count = current.entries.size,
                            thumbnails = thumbnails,
                            thumbnailSize = thumbnailSize,
                            showProgressOverlay = false,
                            onClick = when (entry.kind) {
                                Kind.Folder -> {
                                    {
                                        focusedKey = itemKey
                                        onOpen(Screen.Folder(itemKey, entry.name))
                                    }
                                }
                                Kind.Video -> {
                                    {
                                        focusedKey = itemKey
                                        onOpen(Screen.Player(itemKey))
                                    }
                                }
                                Kind.File -> null
                            },
                            modifier = Modifier
                                .animateItem(fade, placement, fade)
                                .then(if (index == 0) reveal.modifier else Modifier)
                                .then(
                                    if (entry.kind != Kind.File) {
                                        Modifier
                                            .then(if (itemKey == focusedKey) Modifier.focusRequester(targetFocus) else Modifier)
                                            .onFocusEvent { if (it.hasFocus) focusedKey = itemKey }
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = listing is Listing.Loading,
                enter = fadeIn(fade),
                exit = fadeOut(fade),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(contentPadding)
            ) {
                LoadingIndicator()
            }
        }
    }
}

@Composable
private fun EntryItem(
    entry: Entry,
    saved: Playback?,
    index: Int,
    count: Int,
    thumbnails: Thumbnails,
    thumbnailSize: Size,
    showProgressOverlay: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier
) {
    val progressFraction = if (showProgressOverlay && saved != null && saved.positionMs > 0 && saved.durationMs > saved.positionMs) {
        (saved.positionMs.toFloat() / saved.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val leading = @Composable {
        Thumbnail(
            video = entry.uri.takeIf { entry.kind == Kind.Video },
            icon = when (entry.kind) {
                Kind.Folder -> R.drawable.ic_folder
                Kind.Video -> R.drawable.ic_movie
                Kind.File -> R.drawable.ic_draft
            },
            thumbnails = thumbnails,
            size = thumbnailSize,
            progressFraction = progressFraction
        )
    }
    val supporting: (@Composable () -> Unit)? = when {
        saved != null && saved.positionMs > 0 && saved.durationMs > saved.positionMs -> {
            {
                Text(text = formatRemainingTime(saved.durationMs, saved.positionMs))
            }
        }
        saved?.watched == true -> {
            { Text(text = stringResource(R.string.watched)) }
        }
        else -> null
    }
    val name = @Composable { Text(text = entry.name) }
    if (onClick != null) {
        SegmentedListItem(
            onClick = onClick,
            shapes = ListItemDefaults.segmentedShapes(index, count),
            modifier = modifier,
            colors = listItemColors(),
            leadingContent = leading,
            supportingContent = supporting,
            content = name
        )
    } else {
        SegmentedListItem(
            shapes = ListItemDefaults.segmentedShapes(index, count),
            modifier = modifier,
            colors = listItemColors(),
            leadingContent = leading,
            supportingContent = supporting,
            content = name
        )
    }
}
