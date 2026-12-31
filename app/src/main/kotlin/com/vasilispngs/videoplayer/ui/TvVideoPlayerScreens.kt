@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)

package com.vasilispngs.videoplayer.ui

import android.net.Uri
import android.util.Size
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.CapturedAnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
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
import androidx.compose.ui.window.Dialog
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
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.OutlinedButtonDefaults
import androidx.tv.material3.RadioButton
import androidx.tv.material3.RadioButtonDefaults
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

internal val TvListHorizontalPadding = 16.dp
private val TvItemSpacing = 12.dp
internal val TvSectionSpacing = 20.dp
private val TvHeaderSpacing = 4.dp
private val TvMaxPaneWidth = 640.dp
private val TvBrandIconSize = 20.dp
private val TvMinTouchTarget = 48.dp
private val TvDialogMinWidth = 320.dp
private val TvDialogMaxWidth = 440.dp
private val TvDialogPadding = 24.dp
private val TvContinueCardWidth = 196.dp
private val TvCardGap = 20.dp
private val TvSourceCardMinWidth = 200.dp
private val TvSourceCardMinHeight = 56.dp
private val TvFolderThumbWidth = 128.dp
private val TvFolderThumbHeight = 72.dp
private val TvProgressBarHeight = 4.dp
private val TvCardScale = ListItemDefaults.scale(focusedScale = 1.025f)
private val TvButtonScale = ButtonDefaults.scale(focusedScale = 1.05f)
private val TvOutlinedButtonScale = OutlinedButtonDefaults.scale(focusedScale = 1.05f)
private val TvIconButtonScale = IconButtonDefaults.scale(focusedScale = 1.05f)
private const val TV_ALL_FILES_KEY = "all-files"

internal enum class TvTopTab(@StringRes val labelRes: Int, val screen: Screen) {
    Home(R.string.home, Screen.Home),
    Settings(R.string.settings, Screen.Settings)
}

internal fun tvTabIndex(sceneKey: Any): Int? =
    TvTopTab.entries.indexOfFirst { it.screen.toString() == sceneKey }.takeIf { it >= 0 }

internal fun tvTabTransition(
    fromKey: Any,
    toKey: Any,
    spatial: FiniteAnimationSpec<IntOffset>,
    fade: FiniteAnimationSpec<Float>
): ContentTransform {
    val from = tvTabIndex(fromKey)
    val to = tvTabIndex(toKey)
    if (from != null && to != null && from != to) {
        val direction = if (to > from) 1 else -1
        return (slideInHorizontally(spatial) { it / 12 * direction } + fadeIn(fade)) togetherWith
            (slideOutHorizontally(spatial) { -it / 12 * direction } + fadeOut(fade))
    }
    return fadeIn(fade) togetherWith fadeOut(fade)
}

@Composable
internal fun TvPivotScroll(
    parentFraction: Float = 0.35f,
    childFraction: Float = 0.5f,
    content: @Composable () -> Unit
) {
    val spec = remember(parentFraction, childFraction) {
        object : BringIntoViewSpec {
            override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
                val initialTarget = (parentFraction * containerSize - childFraction * size).coerceAtLeast(0f)
                val target = if (size <= containerSize && (containerSize - initialTarget) < size) {
                    containerSize - size
                } else {
                    initialTarget
                }
                return offset - target
            }
        }
    }
    CompositionLocalProvider(LocalBringIntoViewSpec provides spec, content = content)
}

@Composable
internal fun TvAppShell(
    current: Screen,
    snackbarHostState: SnackbarHostState,
    snackbarFocus: FocusRequester,
    snackbarUpFocus: FocusRequester,
    homeTabFocus: FocusRequester,
    snackbarDownOnTopBar: Boolean,
    onSelectTab: (Screen) -> Unit,
    onFocusTabContent: (Screen) -> Unit,
    onSnackbarHeightChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val playing = current is Screen.Player
    val showTopBar = current == Screen.Home || current == Screen.Settings
    val activeTab = if (current == Screen.Settings) TvTopTab.Settings else TvTopTab.Home

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RectangleShape,
        colors = SurfaceDefaults.colors(
            containerColor = TvMaterialTheme.colorScheme.surface,
            contentColor = TvMaterialTheme.colorScheme.onSurface
        )
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= 600.dp
            val horizontalOverscan = if (playing) 0.dp else if (wide) TvOverscanHorizontal else TvListHorizontalPadding
            val verticalOverscan = if (playing) 0.dp else TvOverscanVertical

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalOverscan, vertical = verticalOverscan)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    if (showTopBar) {
                        TvTopBar(
                            activeTab = activeTab,
                            showBrand = wide,
                            homeFocus = homeTabFocus,
                            downFocus = if (snackbarDownOnTopBar) snackbarFocus else null,
                            onFocusTab = { tab ->
                                if (tab != activeTab) onSelectTab(tab.screen)
                            },
                            onClickTab = { tab ->
                                onSelectTab(tab.screen)
                                onFocusTabContent(tab.screen)
                            }
                        )

                        Spacer(modifier = Modifier.height(TvSectionSpacing))
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        if (playing) {
                            content()
                        } else {
                            TvPivotScroll(content = content)
                        }
                    }
                }

                if (!playing) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .onSizeChanged { onSnackbarHeightChange(it.height) }
                    ) {
                        TvSnackbarHost(
                            hostState = snackbarHostState,
                            actionFocus = snackbarFocus,
                            upFocus = snackbarUpFocus
                        )
                    }
                }
            }
        }
    }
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
    snackbarHostState: SnackbarHostState?,
    snackbarFocus: FocusRequester?,
    snackbarHost: @Composable () -> Unit,
    embedded: Boolean = false,
    focusContent: Boolean = true,
    onFocusConsumed: () -> Unit = {},
    externalBottomPadding: Dp = 0.dp,
    externalHomeTabFocus: FocusRequester? = null,
    onHasContentChange: (Boolean) -> Unit = {}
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
    val localHomeTabFocus = remember { FocusRequester() }
    val homeTabFocus = externalHomeTabFocus ?: localHomeTabFocus
    val targetFocus = remember { FocusRequester() }
    val localSnackbarFocus = remember { FocusRequester() }
    val resolvedSnackbarFocus = snackbarFocus ?: localSnackbarFocus
    val snackbarAction = snackbarHostState?.currentSnackbarData?.visuals?.actionLabel != null
    var focusedKey by rememberSaveable { mutableStateOf<String?>(null) }
    var removeTarget by remember { mutableStateOf<Playback?>(null) }
    var snackbarHeight by remember { mutableIntStateOf(0) }
    val currentReturnedConsumed by rememberUpdatedState(onReturnedUriConsumed)
    val currentFocusConsumed by rememberUpdatedState(onFocusConsumed)
    val currentHasContentChange by rememberUpdatedState(onHasContentChange)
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

    LaunchedEffect(hasContent) {
        currentHasContentChange(hasContent)
    }

    LaunchedEffect(loaded, hasContent) {
        if (loaded && !hasContent) homeTabFocus.requestFocusSafely()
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
        !allFiles && onAllFiles != null -> TV_ALL_FILES_KEY
        usb.isNotEmpty() -> usb.first().uri.toString()
        else -> null
    }
    val activeFocusKey = focusedKey?.takeIf { key ->
        progress.any { it.uri == key } ||
            usb.any { it.uri.toString() == key } ||
            (key == TV_ALL_FILES_KEY && !allFiles && onAllFiles != null)
    } ?: initialKey

    LaunchedEffect(loaded, focusContent) {
        if (!loaded || !focusContent) return@LaunchedEffect
        if (returnedUri != null && (progress.any { it.uri == returnedUri } || usb.any { it.uri.toString() == returnedUri })) {
            return@LaunchedEffect
        }
        if (!hasContent) {
            homeTabFocus.requestFocusSafely()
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
                contentPadding = PaddingValues(bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(TvSectionSpacing)
            ) {
                if (!loaded) return@LazyColumn

                if (empty) {
                    item(key = EMPTY, contentType = EMPTY) {
                        TvEmptyState(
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
                                style = TvMaterialTheme.typography.titleLarge,
                                modifier = Modifier
                                    .padding(start = TvListHorizontalPadding, bottom = TvHeaderSpacing)
                                    .semantics { heading() }
                            )

                            LazyRow(
                                state = continueRowState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRestorer(),
                                contentPadding = PaddingValues(horizontal = TvListHorizontalPadding, vertical = SmallSpacing),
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
                                                    .then(if (activeFocusKey == TV_ALL_FILES_KEY) Modifier.focusRequester(targetFocus) else Modifier)
                                                    .onFocusEvent { if (it.hasFocus) focusedKey = TV_ALL_FILES_KEY }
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
                                    contentPadding = PaddingValues(horizontal = TvListHorizontalPadding, vertical = SmallSpacing),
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
        paneBody(TvListHorizontalPadding + externalBottomPadding)
    } else {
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
                            activeTab = TvTopTab.Home,
                            showBrand = wide,
                            homeFocus = homeTabFocus,
                            downFocus = if (!hasContent && snackbarAction) resolvedSnackbarFocus else null,
                            onFocusTab = { tab ->
                                if (tab == TvTopTab.Settings) onSettings()
                            },
                            onClickTab = { tab ->
                                if (tab == TvTopTab.Settings) onSettings()
                            }
                        )

                        Spacer(modifier = Modifier.height(TvSectionSpacing))

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            TvPivotScroll { paneBody(bottomPadding) }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .onSizeChanged { snackbarHeight = it.height }
                    ) {
                        if (snackbarHostState != null) {
                            TvSnackbarHost(
                                hostState = snackbarHostState,
                                actionFocus = resolvedSnackbarFocus,
                                upFocus = if (hasContent) focus else homeTabFocus
                            )
                        } else {
                            snackbarHost()
                        }
                    }
                }
            }
        }
    }

    removeTarget?.let { target ->
        val title = remember(target.uri) { target.uri.toUri().fileName }
        TvConfirmRemoveDialog(
            title = stringResource(R.string.remove_named, title),
            onDismiss = { removeTarget = null },
            onConfirm = {
                onForget(target.uri)
                removeTarget = null
            }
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
                scale = CardDefaults.scale(focusedScale = 1.05f),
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
                                .height(24.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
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
                    .padding(top = 8.dp)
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
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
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
    snackbarHostState: SnackbarHostState?,
    snackbarFocus: FocusRequester?,
    snackbarHost: @Composable () -> Unit,
    embedded: Boolean = false,
    externalBottomPadding: Dp = 0.dp,
    snackbarUpActive: Boolean = true,
    onSnackbarUpFocusChange: (FocusRequester) -> Unit = {}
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
    val backFocus = remember { FocusRequester() }
    val retryFocus = remember { FocusRequester() }
    val localSnackbarFocus = remember { FocusRequester() }
    val resolvedSnackbarFocus = snackbarFocus ?: localSnackbarFocus
    val snackbarAction = snackbarHostState?.currentSnackbarData?.visuals?.actionLabel != null
    var snackbarHeight by remember { mutableIntStateOf(0) }
    val entries = (listing as? Listing.Loaded)?.entries
    val lastFocusableIndex = entries?.indexOfLast { it.kind != Kind.File } ?: -1
    val hasContent = lastFocusableIndex >= 0 || listing is Listing.Failed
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

    val paneBody: @Composable (Boolean, Dp) -> Unit = { showBrand, bottomPadding ->
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = TvListHorizontalPadding, top = 2.dp, bottom = TvSectionSpacing),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TvItemSpacing)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(TvMinTouchTarget)
                        .focusRequester(backFocus)
                        .then(
                            if (!hasContent && snackbarAction) {
                                Modifier.focusProperties { down = resolvedSnackbarFocus }
                            } else {
                                Modifier
                            }
                        ),
                    colors = tvIconButtonColors(),
                    scale = TvIconButtonScale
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
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                if (showBrand) {
                    TvBrandBadge()
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.TopStart
            ) {
                val emptyMinHeight = (maxHeight - SmallSpacing - bottomPadding).coerceAtLeast(0.dp)
                LazyColumn(
                    state = listState,
                    userScrollEnabled = canScroll,
                    modifier = Modifier
                        .then(
                            if (listing is Listing.Loaded && listing.entries.isNotEmpty()) {
                                Modifier.widthIn(max = TvMaxPaneWidth)
                            } else {
                                Modifier
                            }
                        )
                        .fillMaxWidth()
                        .fillMaxHeight()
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
                                modifier = Modifier
                                    .heightIn(min = emptyMinHeight)
                                    .animateItem(fade, placement, fade)
                            ) {
                                Button(
                                    onClick = onRetry,
                                    modifier = Modifier
                                        .heightIn(min = TvMinTouchTarget)
                                        .focusRequester(retryFocus)
                                        .then(
                                            if (snackbarAction) {
                                                Modifier.focusProperties { down = resolvedSnackbarFocus }
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    colors = tvPrimaryButtonColors(),
                                    scale = TvButtonScale
                                ) {
                                    Text(text = stringResource(R.string.try_again))
                                }
                            }
                        }
                        is Listing.Loaded if current.entries.isEmpty() -> item(key = EMPTY, contentType = EMPTY) {
                            TvEmptyState(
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
                                                .then(
                                                    if (index == lastFocusableIndex && snackbarAction) {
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
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            paneBody(maxWidth >= 560.dp, TvListHorizontalPadding + externalBottomPadding)
        }
    } else {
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
                    TvPivotScroll { paneBody(wide, bottomPadding) }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .onSizeChanged { snackbarHeight = it.height }
                    ) {
                        if (snackbarHostState != null) {
                            TvSnackbarHost(
                                hostState = snackbarHostState,
                                actionFocus = resolvedSnackbarFocus,
                                upFocus = upFocus
                            )
                        } else {
                            snackbarHost()
                        }
                    }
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
                        .height(18.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp)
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
            scale = TvCardScale,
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
                horizontalArrangement = Arrangement.spacedBy(SmallSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                leading()
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = entry.name,
                        style = TvMaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (supportingText != null) {
                        Text(
                            text = supportingText,
                            style = TvMaterialTheme.typography.bodySmall,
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
    snackbarHostState: SnackbarHostState?,
    snackbarFocus: FocusRequester?,
    snackbarHost: @Composable () -> Unit,
    embedded: Boolean = false,
    focusContent: Boolean = true,
    onFocusConsumed: () -> Unit = {},
    externalBottomPadding: Dp = 0.dp
) {
    val motion = MaterialTheme.motionScheme
    val fade = motion.defaultEffectsSpec<Float>()
    val placement = motion.defaultSpatialSpec<IntOffset>()
    val canScroll by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }
    val localSnackbarFocus = remember { FocusRequester() }
    val resolvedSnackbarFocus = snackbarFocus ?: localSnackbarFocus
    val snackbarAction = snackbarHostState?.currentSnackbarData?.visuals?.actionLabel != null
    var snackbarHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val currentFocusConsumed by rememberUpdatedState(onFocusConsumed)

    LaunchedEffect(focusContent) {
        if (focusContent) {
            focus.requestFocusSafely()
            currentFocusConsumed()
        }
    }

    val paneBody: @Composable (Dp) -> Unit = { bottomPadding ->
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopStart
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = TvMaxPaneWidth)
                    .fillMaxWidth()
                    .fillMaxHeight()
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
                                    .animateItem(fade, placement, fade),
                                headlineContent = { Text(text = stringResource(R.string.subtitles)) },
                                trailingContent = { Text(text = stringResource(R.string.subtitle_size_and_style)) },
                                colors = tvCardColors(),
                                scale = TvCardScale,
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
                                .then(
                                    if (snackbarAction) {
                                        Modifier.focusProperties { down = resolvedSnackbarFocus }
                                    } else {
                                        Modifier
                                    }
                                )
                                .animateItem(fade, placement, fade),
                            headlineContent = { Text(text = stringResource(R.string.theme)) },
                            trailingContent = { Text(text = stringResource(themeMode.labelRes)) },
                            colors = tvCardColors(),
                            scale = TvCardScale,
                            shape = ListItemDefaults.shape(shape = TvMaterialTheme.shapes.medium)
                        )
                    }
                }
            }
        }
    }

    if (embedded) {
        paneBody(TvListHorizontalPadding + externalBottomPadding)
    } else {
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
                            onFocusTab = { tab ->
                                if (tab == TvTopTab.Home) onBack()
                            },
                            onClickTab = { tab ->
                                if (tab == TvTopTab.Home) onBack()
                            }
                        )

                        Spacer(modifier = Modifier.height(TvSectionSpacing))

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            TvPivotScroll { paneBody(bottomPadding) }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .onSizeChanged { snackbarHeight = it.height }
                    ) {
                        if (snackbarHostState != null) {
                            TvSnackbarHost(
                                hostState = snackbarHostState,
                                actionFocus = resolvedSnackbarFocus,
                                upFocus = focus
                            )
                        } else {
                            snackbarHost()
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun TvOverlayIconButton(
    @DrawableRes icon: Int,
    @StringRes label: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .size(TvMinTouchTarget)
            .focusProperties { canFocus = enabled },
        colors = tvIconButtonColors(),
        scale = TvIconButtonScale
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(label)
        )
    }
}

@Composable
internal fun TvSubtitleSync(
    delayMs: Long,
    onShift: (later: Boolean) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focus = remember { FocusRequester() }
    val windowInfo = LocalWindowInfo.current
    var focusedOnWindow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { focus.requestFocusSafely() }
    LaunchedEffect(windowInfo.isWindowFocused) {
        if (windowInfo.isWindowFocused && !focusedOnWindow) {
            focusedOnWindow = true
            focus.requestFocusSafely()
        }
    }
    Surface(
        modifier = modifier,
        shape = CircleShape,
        colors = SurfaceDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = TvMaterialTheme.colorScheme.onSurface
        ),
        border = Border(
            border = BorderStroke(1.dp, TvMaterialTheme.colorScheme.borderVariant),
            shape = CircleShape
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = SmallSpacing, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(SmallSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TvOverlayIconButton(
                icon = R.drawable.ic_remove,
                label = R.string.subtitle_sync_earlier,
                onClick = { onShift(false) }
            )
            Column(
                modifier = Modifier.padding(horizontal = SmallSpacing),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.subtitle_sync),
                    style = TvMaterialTheme.typography.labelLarge
                )
                Text(
                    text = stringResource(R.string.subtitle_sync_value, delayMs / 1000f),
                    style = TvMaterialTheme.typography.titleMedium.copy(fontFeatureSettings = TABULAR_FIGURES)
                )
            }
            TvOverlayIconButton(
                icon = R.drawable.ic_add,
                label = R.string.subtitle_sync_later,
                onClick = { onShift(true) },
                modifier = Modifier.focusRequester(focus)
            )
            TvOverlayIconButton(
                icon = R.drawable.ic_restart_alt,
                label = R.string.subtitle_sync_reset,
                onClick = {
                    focus.requestFocusSafely()
                    onReset()
                },
                enabled = delayMs != 0L
            )
            TvOverlayIconButton(
                icon = R.drawable.ic_close,
                label = R.string.close,
                onClick = onClose
            )
        }
    }
}

@Composable
internal fun TvNextVideo(
    name: String,
    remaining: Int,
    focus: FocusRequester,
    onPlay: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.widthIn(min = TvDialogMinWidth, max = TvDialogMaxWidth),
        shape = TvMaterialTheme.shapes.large,
        colors = SurfaceDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = TvMaterialTheme.colorScheme.onSurface
        ),
        border = Border(
            border = BorderStroke(1.dp, TvMaterialTheme.colorScheme.borderVariant),
            shape = TvMaterialTheme.shapes.large
        )
    ) {
        Column(
            modifier = Modifier.padding(TvDialogPadding),
            verticalArrangement = Arrangement.spacedBy(SmallSpacing)
        ) {
            Text(
                text = stringResource(R.string.next_video),
                style = TvMaterialTheme.typography.labelLarge,
                color = TvMaterialTheme.colorScheme.primary
            )
            Text(
                text = name,
                style = TvMaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = pluralStringResource(R.plurals.next_video_in, remaining, remaining),
                style = TvMaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = TABULAR_FIGURES),
                color = TvMaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.padding(top = SmallSpacing),
                horizontalArrangement = Arrangement.spacedBy(TvItemSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onPlay,
                    modifier = Modifier
                        .heightIn(min = TvMinTouchTarget)
                        .focusRequester(focus),
                    colors = tvPrimaryButtonColors(),
                    scale = TvButtonScale
                ) {
                    Text(text = stringResource(R.string.play))
                }
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.heightIn(min = TvMinTouchTarget),
                    colors = tvOutlinedButtonColors(),
                    border = tvOutlinedButtonBorder(),
                    scale = TvOutlinedButtonScale
                ) {
                    Text(text = stringResource(R.string.cancel))
                }
            }
        }
    }
}

@Composable
internal fun TvFrameRateNotice(
    focus: FocusRequester,
    onPlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.widthIn(min = TvDialogMinWidth, max = TvDialogMaxWidth),
        shape = TvMaterialTheme.shapes.large,
        colors = SurfaceDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = TvMaterialTheme.colorScheme.onSurface
        ),
        border = Border(
            border = BorderStroke(1.dp, TvMaterialTheme.colorScheme.borderVariant),
            shape = TvMaterialTheme.shapes.large
        )
    ) {
        Column(
            modifier = Modifier.padding(TvDialogPadding),
            verticalArrangement = Arrangement.spacedBy(TvListHorizontalPadding)
        ) {
            Text(
                text = stringResource(R.string.refresh_rate_changing),
                style = TvMaterialTheme.typography.titleMedium
            )
            Button(
                onClick = onPlay,
                modifier = Modifier
                    .heightIn(min = TvMinTouchTarget)
                    .focusRequester(focus),
                colors = tvPrimaryButtonColors(),
                scale = TvButtonScale
            ) {
                Text(text = stringResource(R.string.play))
            }
        }
    }
}

@Composable
internal fun TvPlaybackError(
    insets: WindowInsets,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocusSafely() }
    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(insets.asPaddingValues())
        ) {
            val scrollState = rememberScrollState()
            TvEmptyState(
                symbol = R.drawable.ic_warning_large,
                title = stringResource(R.string.playback_failed),
                modifier = Modifier
                    .verticalScroll(scrollState, enabled = scrollState.canScrollForward || scrollState.canScrollBackward)
                    .heightIn(min = maxHeight)
            ) {
                Button(
                    onClick = onRetry,
                    modifier = Modifier
                        .heightIn(min = TvMinTouchTarget)
                        .focusRequester(focus),
                    colors = tvPrimaryButtonColors(),
                    scale = TvButtonScale
                ) {
                    Text(text = stringResource(R.string.try_again))
                }
            }
        }
        TvOverlayIconButton(
            icon = R.drawable.ic_arrow_back,
            label = R.string.back,
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(insets.only(WindowInsetsSides.Top + WindowInsetsSides.Start))
                .padding(2.dp)
        )
    }
}

@Composable
internal fun TvSnackbarHost(
    hostState: SnackbarHostState,
    actionFocus: FocusRequester,
    upFocus: FocusRequester
) {
    SnackbarHost(hostState = hostState) { data ->
        val actionLabel = data.visuals.actionLabel
        Surface(
            modifier = Modifier.widthIn(max = TvMaxPaneWidth),
            shape = TvMaterialTheme.shapes.medium,
            colors = SurfaceDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = TvMaterialTheme.colorScheme.onSurface
            ),
            border = Border(
                border = BorderStroke(1.dp, TvMaterialTheme.colorScheme.borderVariant),
                shape = TvMaterialTheme.shapes.medium
            )
        ) {
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = TvMinTouchTarget)
                    .padding(
                        start = 16.dp,
                        top = 8.dp,
                        end = if (actionLabel != null) 8.dp else 16.dp,
                        bottom = 8.dp
                    ),
                horizontalArrangement = Arrangement.spacedBy(TvItemSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = data.visuals.message,
                    style = TvMaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (actionLabel != null) {
                    Button(
                        onClick = {
                            upFocus.requestFocusSafely()
                            data.performAction()
                        },
                        modifier = Modifier
                            .heightIn(min = TvMinTouchTarget)
                            .focusRequester(actionFocus)
                            .focusProperties { up = upFocus },
                        colors = tvPrimaryButtonColors(),
                        scale = TvButtonScale
                    ) {
                        Text(text = actionLabel, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
internal fun <T> TvOptionDialog(
    title: String,
    options: List<T>,
    current: T,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    extraActionLabel: String? = null,
    extraActionEnabled: Boolean = true,
    onExtraAction: (() -> Unit)? = null
) {
    val focus = remember { FocusRequester() }
    val scrollState = rememberScrollState()
    val focusedIndex = options.indexOf(current).takeIf { it >= 0 } ?: 0

    Dialog(onDismissRequest = onDismiss, properties = dialogProperties()) {
        val windowInfo = LocalWindowInfo.current
        var focusedOnWindow by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { focus.requestFocusSafely() }
        LaunchedEffect(windowInfo.isWindowFocused) {
            if (windowInfo.isWindowFocused && !focusedOnWindow) {
                focusedOnWindow = true
                focus.requestFocusSafely()
            }
        }
        Surface(
            modifier = Modifier.widthIn(min = TvDialogMinWidth, max = TvDialogMaxWidth),
            shape = MaterialTheme.shapes.extraLarge,
            colors = SurfaceDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = TvMaterialTheme.colorScheme.onSurface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(TvDialogPadding),
                verticalArrangement = Arrangement.spacedBy(TvListHorizontalPadding)
            ) {
                Text(
                    text = title,
                    style = TvMaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(scrollState, enabled = scrollState.canScrollForward || scrollState.canScrollBackward)
                        .padding(vertical = 4.dp)
                        .selectableGroup(),
                    verticalArrangement = Arrangement.spacedBy(SmallSpacing)
                ) {
                    options.forEachIndexed { index, option ->
                        val selected = option == current
                        val interactionSource = remember { MutableInteractionSource() }
                        val focused by interactionSource.collectIsFocusedAsState()
                        ListItem(
                            selected = selected,
                            onClick = { onSelect(option) },
                            interactionSource = interactionSource,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(if (index == focusedIndex) Modifier.focusRequester(focus) else Modifier),
                            leadingContent = {
                                RadioButton(
                                    selected = selected,
                                    onClick = null,
                                    colors = tvRadioButtonColors(focused = focused)
                                )
                            },
                            headlineContent = { Text(text = label(option)) },
                            colors = tvDialogOptionColors(),
                            scale = TvCardScale,
                            shape = ListItemDefaults.shape(shape = TvMaterialTheme.shapes.medium)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(TvItemSpacing, Alignment.End)
                ) {
                    if (extraActionLabel != null && onExtraAction != null) {
                        OutlinedButton(
                            onClick = onExtraAction,
                            enabled = extraActionEnabled,
                            modifier = Modifier
                                .heightIn(min = TvMinTouchTarget)
                                .focusProperties { canFocus = extraActionEnabled },
                            colors = tvOutlinedButtonColors(),
                            border = tvOutlinedButtonBorder(),
                            scale = TvOutlinedButtonScale
                        ) {
                            Text(text = extraActionLabel)
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = TvMinTouchTarget)
                            .then(if (options.isEmpty()) Modifier.focusRequester(focus) else Modifier),
                        colors = tvPrimaryButtonColors(),
                        scale = TvButtonScale
                    ) {
                        Text(text = stringResource(R.string.ok))
                    }
                }
            }
        }
    }
}

@Composable
private fun TvConfirmRemoveDialog(
    title: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val focus = remember { FocusRequester() }

    Dialog(onDismissRequest = onDismiss, properties = dialogProperties()) {
        val windowInfo = LocalWindowInfo.current
        var focusedOnWindow by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { focus.requestFocusSafely() }
        LaunchedEffect(windowInfo.isWindowFocused) {
            if (windowInfo.isWindowFocused && !focusedOnWindow) {
                focusedOnWindow = true
                focus.requestFocusSafely()
            }
        }
        Surface(
            modifier = Modifier.widthIn(min = TvDialogMinWidth, max = TvDialogMaxWidth),
            shape = MaterialTheme.shapes.extraLarge,
            colors = SurfaceDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = TvMaterialTheme.colorScheme.onSurface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(TvDialogPadding),
                verticalArrangement = Arrangement.spacedBy(TvListHorizontalPadding)
            ) {
                Text(
                    text = title,
                    style = TvMaterialTheme.typography.headlineSmall,
                    modifier = Modifier.semantics { heading() }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(TvItemSpacing, Alignment.End)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = TvMinTouchTarget),
                        colors = tvOutlinedButtonColors(),
                        border = tvOutlinedButtonBorder(),
                        scale = TvOutlinedButtonScale
                    ) {
                        Text(text = stringResource(R.string.cancel))
                    }
                    Button(
                        onClick = onConfirm,
                        modifier = Modifier
                            .heightIn(min = TvMinTouchTarget)
                            .focusRequester(focus),
                        colors = tvPrimaryButtonColors(),
                        scale = TvButtonScale
                    ) {
                        Text(text = stringResource(R.string.ok))
                    }
                }
            }
        }
    }
}

@Composable
private fun TvTopBar(
    activeTab: TvTopTab,
    showBrand: Boolean,
    homeFocus: FocusRequester? = null,
    downFocus: FocusRequester? = null,
    onFocusTab: (TvTopTab) -> Unit,
    onClickTab: (TvTopTab) -> Unit
) {
    val localHomeFocus = remember { FocusRequester() }
    val resolvedHomeFocus = homeFocus ?: localHomeFocus
    val settingsFocus = remember { FocusRequester() }
    val activeFocus = if (activeTab == TvTopTab.Settings) settingsFocus else resolvedHomeFocus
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
            selectedTabIndex = activeTab.ordinal,
            modifier = Modifier
                .focusProperties {
                    onEnter = { activeFocus.requestFocusSafely() }
                }
                .focusGroup(),
            indicator = { tabPositions, doesTabRowHaveFocus ->
                TabRowDefaults.PillIndicator(
                    currentTabPosition = tabPositions[activeTab.ordinal],
                    doesTabRowHaveFocus = doesTabRowHaveFocus,
                    activeColor = TvMaterialTheme.colorScheme.inverseSurface,
                    inactiveColor = TvMaterialTheme.colorScheme.secondaryContainer
                )
            }
        ) {
            TvTopTab.entries.forEach { tab ->
                val tabRequester = if (tab == TvTopTab.Home) resolvedHomeFocus else settingsFocus
                Tab(
                    selected = tab == activeTab,
                    onFocus = { onFocusTab(tab) },
                    onClick = { onClickTab(tab) },
                    colors = tabColors,
                    modifier = Modifier
                        .heightIn(min = TvMinTouchTarget)
                        .focusRequester(tabRequester)
                        .then(if (tab == activeTab && downFocus != null) Modifier.focusProperties { down = downFocus } else Modifier)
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
            TvBrandBadge()
        }
    }
}

@Composable
private fun TvBrandBadge() {
    Row(verticalAlignment = Alignment.CenterVertically) {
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
            scale = TvCardScale,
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
                horizontalArrangement = Arrangement.spacedBy(SmallSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_warning),
                    contentDescription = null,
                    tint = TvMaterialTheme.colorScheme.error
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.all_files_access),
                        style = TvMaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = description,
                        style = TvMaterialTheme.typography.bodySmall,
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
            .padding(bottom = TvHeaderSpacing)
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
            .padding(horizontal = 16.dp, vertical = 24.dp),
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
private fun tvDialogOptionColors(): ListItemColors = ListItemDefaults.colors(
    containerColor = Color.Transparent,
    contentColor = TvMaterialTheme.colorScheme.onSurface,
    focusedContainerColor = TvMaterialTheme.colorScheme.inverseSurface,
    focusedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface,
    selectedContainerColor = Color.Transparent,
    selectedContentColor = TvMaterialTheme.colorScheme.onSurface,
    focusedSelectedContainerColor = TvMaterialTheme.colorScheme.inverseSurface,
    focusedSelectedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface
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
private fun tvOutlinedButtonColors(): ButtonColors = OutlinedButtonDefaults.colors(
    containerColor = Color.Transparent,
    contentColor = TvMaterialTheme.colorScheme.onSurface,
    focusedContainerColor = TvMaterialTheme.colorScheme.inverseSurface,
    focusedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface,
    pressedContainerColor = TvMaterialTheme.colorScheme.inverseSurface,
    pressedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface,
    disabledContainerColor = Color.Transparent,
    disabledContentColor = TvMaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
)

@Composable
private fun tvOutlinedButtonBorder() = OutlinedButtonDefaults.border(
    border = Border(
        border = BorderStroke(1.dp, TvMaterialTheme.colorScheme.border),
        shape = CircleShape
    ),
    focusedBorder = Border.None
)

// Explicit colors also bypass tv-material 1.1.0 ColorScheme.defaultRadioButtonColorsCached across theme switches.
@Composable
private fun tvRadioButtonColors(focused: Boolean) = RadioButtonDefaults.colors(
    selectedColor = if (focused) TvMaterialTheme.colorScheme.inverseOnSurface else TvMaterialTheme.colorScheme.primary,
    unselectedColor = if (focused) TvMaterialTheme.colorScheme.inverseOnSurface else TvMaterialTheme.colorScheme.onSurfaceVariant,
    disabledSelectedColor = TvMaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
    disabledUnselectedColor = TvMaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
)

@Composable
private fun tvIconButtonColors(): ButtonColors = IconButtonDefaults.colors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor = TvMaterialTheme.colorScheme.onSurface,
    focusedContainerColor = TvMaterialTheme.colorScheme.inverseSurface,
    focusedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface,
    pressedContainerColor = TvMaterialTheme.colorScheme.inverseSurface,
    pressedContentColor = TvMaterialTheme.colorScheme.inverseOnSurface,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.38f),
    disabledContentColor = TvMaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
)

private fun FocusRequester.tryFocus(): Boolean = runCatching { requestFocus() }.getOrDefault(false)

private fun FocusRequester.requestFocusSafely() {
    val _ = tryFocus()
}
