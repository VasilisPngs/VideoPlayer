package com.vasilispngs.videoplayer.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.rememberTooltipState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.data.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal val CompactMargin = 16.dp
internal val ContentMargin = 16.dp
internal val WideMargin = 24.dp
internal val SnackbarMargin = 12.dp
internal val MaxListWidth = WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND.dp
internal val SmallSpacing = 8.dp
internal val HeaderSpacing = 20.dp
internal val EmptyPadding = 48.dp
internal val EmptyIconSize = 48.dp
internal const val TABULAR_FIGURES = "tnum"

@Composable
internal fun ListScreen(
    title: String,
    focus: FocusRequester,
    onBack: (() -> Unit)?,
    listState: LazyListState,
    barState: TopAppBarState = rememberTopAppBarState(),
    hasContent: Boolean = true,
    snackbarFocus: FocusRequester? = null,
    snackbarAction: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (contentPadding: PaddingValues, emptyMinHeight: Dp, nestedScroll: NestedScrollConnection?, canScroll: Boolean, reveal: TopReveal) -> Unit
) {
    val windowInfo = currentWindowAdaptiveInfoV2()
    val margin = if (windowInfo.windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)) {
        WideMargin
    } else {
        CompactMargin
    }
    val (scrollBehavior, canScroll) = rememberCollapsibleScrollBehavior(listState, barState)
    val reveal = rememberTopReveal(listState, barState)
    val contentInsets = ScaffoldDefaults.contentWindowInsets
    var snackbarHeight by remember { mutableIntStateOf(0) }
    BoxWithConstraints {
        val layoutDirection = LocalLayoutDirection.current
        val insets = contentInsets.asPaddingValues()
        val safeWidth = maxWidth - insets.calculateStartPadding(layoutDirection) - insets.calculateEndPadding(layoutDirection)
        val sideMargin = ((safeWidth - MaxListWidth) / 2).coerceAtLeast(margin)
        val barSidePadding = (sideMargin - CompactMargin).coerceAtLeast(0.dp)
        val backDown = when {
            hasContent -> focus
            snackbarAction && snackbarFocus != null -> snackbarFocus
            else -> FocusRequester.Default
        }
        Scaffold(
            topBar = {
                MediumFlexibleTopAppBar(
                    title = { Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    navigationIcon = {
                        if (onBack != null) {
                            BarAction(
                                icon = R.drawable.ic_arrow_back,
                                label = stringResource(R.string.back),
                                onClick = onBack,
                                modifier = Modifier.focusProperties { down = backDown }
                            )
                        }
                    },
                    actions = actions,
                    windowInsets = TopAppBarDefaults.windowInsets
                        .add(WindowInsets(left = barSidePadding, right = barSidePadding)),
                    scrollBehavior = scrollBehavior
                )
            },
            snackbarHost = {
                Box(
                    modifier = Modifier
                        .padding(horizontal = (sideMargin - SnackbarMargin).coerceAtLeast(0.dp))
                        .onSizeChanged { snackbarHeight = it.height }
                ) {
                    snackbarHost()
                }
            },
            contentWindowInsets = contentInsets
        ) { padding ->
            val density = LocalDensity.current
            val contentPadding = PaddingValues(
                start = padding.calculateStartPadding(layoutDirection) + sideMargin,
                top = padding.calculateTopPadding(),
                end = padding.calculateEndPadding(layoutDirection) + sideMargin,
                bottom = padding.calculateBottomPadding() + margin + with(density) { snackbarHeight.toDp() }
            )
            val emptyMinHeight = with(density) {
                val topPx = contentPadding.calculateTopPadding().roundToPx()
                val bottomPx = contentPadding.calculateBottomPadding().roundToPx()
                (constraints.maxHeight - topPx - bottomPx + barState.heightOffset.roundToInt()).coerceAtLeast(0).toDp()
            }
            content(contentPadding, emptyMinHeight, scrollBehavior?.nestedScrollConnection, canScroll, reveal)
        }
    }
}

@Composable
internal fun rememberInitialFocus(ready: Boolean, focus: FocusRequester) {
    val inputModeManager = LocalInputModeManager.current
    LaunchedEffect(ready) {
        if (ready && inputModeManager.inputMode == InputMode.Keyboard) focus.requestFocusSafely()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ActionTooltip(
    label: String,
    tooltipAbove: Boolean = true,
    content: @Composable () -> Unit
) {
    if (isTelevision()) {
        content()
    } else {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(
                if (tooltipAbove) TooltipAnchorPosition.Above else TooltipAnchorPosition.Below
            ),
            tooltip = { PlainTooltip { Text(text = label) } },
            state = rememberTooltipState(),
            content = content
        )
    }
}

@Composable
internal fun BarAction(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tooltipAbove: Boolean = false
) {
    ActionTooltip(label = label, tooltipAbove = tooltipAbove) {
        IconButton(onClick = onClick, shapes = IconButtonDefaults.shapes(), modifier = modifier, enabled = enabled) {
            Icon(painter = painterResource(icon), contentDescription = label)
        }
    }
}

@Composable
internal fun EmptyState(
    @DrawableRes symbol: Int,
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = ContentMargin, vertical = EmptyPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(SmallSpacing, Alignment.CenterVertically)
    ) {
        Icon(
            painter = painterResource(symbol),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(EmptyIconSize)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        if (action != null) Box(modifier = Modifier.padding(top = SmallSpacing)) { action() }
    }
}

@Composable
internal fun SectionHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(start = ContentMargin, top = HeaderSpacing, end = ContentMargin, bottom = SmallSpacing)
            .semantics { heading() }
    )
}

@Composable
internal fun listItemColors() = MaterialTheme.colorScheme.surfaceContainer.let { container ->
    ListItemDefaults.segmentedColors(containerColor = container, disabledContainerColor = container)
}

@Composable
internal fun rememberCollapsibleScrollBehavior(
    listState: LazyListState,
    barState: TopAppBarState
): Pair<TopAppBarScrollBehavior?, Boolean> {
    val canScrollState = remember(listState, barState) {
        derivedStateOf {
            listState.canScrollForward || listState.canScrollBackward || barState.heightOffset < 0f
        }
    }
    LaunchedEffect(listState, barState) {
        snapshotFlow {
            if (barState.heightOffset >= 0f || listState.isScrollInProgress ||
                listState.canScrollForward || listState.canScrollBackward
            ) {
                false
            } else {
                val info = listState.layoutInfo
                val visible = info.visibleItemsInfo
                val expandedViewport = info.viewportSize.height - info.beforeContentPadding - info.afterContentPadding + barState.heightOffset
                val contentHeight = if (visible.isEmpty()) 0 else (visible.last().offset + visible.last().size) - visible.first().offset
                visible.size == info.totalItemsCount && contentHeight <= expandedViewport
            }
        }.collect { fitsExpanded ->
            if (fitsExpanded) {
                barState.heightOffset = 0f
                barState.contentOffset = 0f
            }
        }
    }
    val canScrollLambda = remember(canScrollState) { { canScrollState.value } }
    val behavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        state = barState,
        canScroll = canScrollLambda
    )
    val canScroll = canScrollState.value
    return behavior.takeIf { canScroll } to canScroll
}

internal class TopReveal(scope: CoroutineScope, listState: LazyListState, barState: TopAppBarState) {
    val modifier = Modifier.onFocusEvent { state ->
        if (state.hasFocus) scope.reveal(listState, barState)
    }
}

@Composable
internal fun rememberTopReveal(listState: LazyListState, barState: TopAppBarState): TopReveal {
    val scope = rememberCoroutineScope()
    return remember(listState, barState, scope) { TopReveal(scope, listState, barState) }
}

private fun CoroutineScope.reveal(listState: LazyListState, barState: TopAppBarState) {
    if (listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0 && barState.heightOffset == 0f) return
    launch {
        listState.animateScrollToItem(0)
        barState.heightOffset = 0f
        barState.contentOffset = 0f
    }
}

@get:StringRes
internal val ThemeMode.labelRes: Int
    get() = when (this) {
        ThemeMode.System -> R.string.theme_system
        ThemeMode.Light -> R.string.theme_light
        ThemeMode.Dark -> R.string.theme_dark
    }
