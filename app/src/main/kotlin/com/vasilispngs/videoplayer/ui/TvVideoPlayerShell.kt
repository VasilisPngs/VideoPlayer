package com.vasilispngs.videoplayer.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailState
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.ui.components.CompactMargin
import com.vasilispngs.videoplayer.ui.components.ContentMargin
import com.vasilispngs.videoplayer.ui.components.SmallSpacing
import com.vasilispngs.videoplayer.ui.components.TV_RAIL_ITEM_FOCUS_SCALE
import com.vasilispngs.videoplayer.ui.components.TvOverscanHorizontal
import com.vasilispngs.videoplayer.ui.components.TvOverscanVertical
import com.vasilispngs.videoplayer.ui.components.TvPivotScroll
import com.vasilispngs.videoplayer.ui.components.TvSnackbarHost
import com.vasilispngs.videoplayer.ui.components.WideMargin
import com.vasilispngs.videoplayer.ui.components.requestFocusSafely
import com.vasilispngs.videoplayer.ui.components.tvFocusScale

private val TvBrandIconSize = 20.dp
private val TvRailHeaderStartPadding = 20.dp
private val TvRailExpandedBreakpoint = WindowSizeClass.WIDTH_DP_EXPANDED_LOWER_BOUND.dp
private val TvWideBreakpoint = WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND.dp

internal enum class TvDestination(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val screen: Screen
) {
    Home(R.string.home, R.drawable.ic_play_circle, Screen.Home),
    Settings(R.string.settings, R.drawable.ic_settings, Screen.Settings)
}

@Composable
internal fun TvVideoPlayerShell(
    current: Screen,
    snackbarHostState: SnackbarHostState,
    snackbarFocus: FocusRequester,
    snackbarUpFocus: FocusRequester,
    homeRailFocus: FocusRequester,
    settingsRailFocus: FocusRequester,
    activeRailFocus: FocusRequester,
    activeContentFocus: FocusRequester,
    onSelectDestination: (Screen) -> Unit,
    onFocusDestinationContent: (Screen) -> Unit,
    onSnackbarHeightChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val playing = current is Screen.Player
    if (playing) {
        Box(modifier = modifier.fillMaxSize()) {
            content()
        }
        return
    }
    val activeDestination = if (current == Screen.Settings) TvDestination.Settings else TvDestination.Home
    val autoSwitchOnFocus = current == Screen.Home || current == Screen.Settings

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= TvWideBreakpoint
            val railExpanded = maxWidth >= TvRailExpandedBreakpoint
            val railState = rememberWideNavigationRailState(
                initialValue = if (railExpanded) WideNavigationRailValue.Expanded else WideNavigationRailValue.Collapsed
            )
            LaunchedEffect(railExpanded) {
                if (railExpanded) railState.expand() else railState.collapse()
            }
            val horizontalOverscan = if (wide) TvOverscanHorizontal else CompactMargin

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalOverscan, vertical = TvOverscanVertical)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    TvNavigationRail(
                        activeDestination = activeDestination,
                        railExpanded = railExpanded,
                        railState = railState,
                        homeRailFocus = homeRailFocus,
                        settingsRailFocus = settingsRailFocus,
                        activeRailFocus = activeRailFocus,
                        activeContentFocus = activeContentFocus,
                        onFocusDestination = { destination ->
                            if (autoSwitchOnFocus && destination != activeDestination) {
                                onSelectDestination(destination.screen)
                            }
                        },
                        onClickDestination = { destination ->
                            if (destination.screen == current) {
                                activeContentFocus.requestFocusSafely()
                            } else {
                                onSelectDestination(destination.screen)
                                onFocusDestinationContent(destination.screen)
                            }
                        }
                    )

                    Spacer(modifier = Modifier.width(if (wide) WideMargin else SmallSpacing))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        TvPivotScroll(content = content)
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .onSizeChanged { onSnackbarHeightChange(it.height) }
                ) {
                    TvSnackbarHost(
                        hostState = snackbarHostState,
                        actionFocus = snackbarFocus,
                        upFocus = snackbarUpFocus,
                        startFocus = activeRailFocus
                    )
                }
            }
        }
    }
}

@Composable
internal fun TvStandaloneShell(
    activeDestination: TvDestination,
    homeRailFocus: FocusRequester,
    contentFocus: FocusRequester,
    onSelectDestination: (TvDestination) -> Unit,
    snackbarHostState: SnackbarHostState?,
    snackbarFocus: FocusRequester,
    snackbarUpFocus: FocusRequester,
    snackbarHost: @Composable () -> Unit,
    autoSwitchOnFocus: Boolean = true,
    content: @Composable (bottomPadding: Dp) -> Unit
) {
    val settingsRailFocus = remember { FocusRequester() }
    val activeRailFocus = if (activeDestination == TvDestination.Settings) settingsRailFocus else homeRailFocus
    var snackbarHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wide = maxWidth >= TvWideBreakpoint
            val railExpanded = maxWidth >= TvRailExpandedBreakpoint
            val railState = rememberWideNavigationRailState(
                initialValue = if (railExpanded) WideNavigationRailValue.Expanded else WideNavigationRailValue.Collapsed
            )
            LaunchedEffect(railExpanded) {
                if (railExpanded) railState.expand() else railState.collapse()
            }
            val horizontalOverscan = if (wide) TvOverscanHorizontal else CompactMargin
            val bottomPadding = ContentMargin + with(density) { snackbarHeight.toDp() }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = horizontalOverscan, vertical = TvOverscanVertical)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    TvNavigationRail(
                        activeDestination = activeDestination,
                        railExpanded = railExpanded,
                        railState = railState,
                        homeRailFocus = homeRailFocus,
                        settingsRailFocus = settingsRailFocus,
                        activeRailFocus = activeRailFocus,
                        activeContentFocus = contentFocus,
                        onFocusDestination = { destination ->
                            if (autoSwitchOnFocus && destination != activeDestination) {
                                onSelectDestination(destination)
                            }
                        },
                        onClickDestination = { destination ->
                            if (destination == activeDestination) {
                                contentFocus.requestFocusSafely()
                            } else {
                                onSelectDestination(destination)
                            }
                        }
                    )

                    Spacer(modifier = Modifier.width(if (wide) WideMargin else SmallSpacing))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        TvPivotScroll { content(bottomPadding) }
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
                            actionFocus = snackbarFocus,
                            upFocus = snackbarUpFocus,
                            startFocus = activeRailFocus
                        )
                    } else {
                        snackbarHost()
                    }
                }
            }
        }
    }
}

@Composable
private fun TvNavigationRail(
    activeDestination: TvDestination,
    railExpanded: Boolean,
    railState: WideNavigationRailState,
    homeRailFocus: FocusRequester,
    settingsRailFocus: FocusRequester,
    activeRailFocus: FocusRequester,
    activeContentFocus: FocusRequester,
    onFocusDestination: (TvDestination) -> Unit,
    onClickDestination: (TvDestination) -> Unit
) {
    WideNavigationRail(
        state = railState,
        windowInsets = WindowInsets(0),
        contentPadding = PaddingValues(0.dp),
        header = if (railExpanded) {
            {
                Row(
                    modifier = Modifier.padding(
                        start = TvRailHeaderStartPadding,
                        top = SmallSpacing,
                        end = TvRailHeaderStartPadding
                    ),
                    horizontalArrangement = Arrangement.spacedBy(SmallSpacing),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_play_circle),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(TvBrandIconSize)
                    )
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            null
        },
        modifier = Modifier
            .fillMaxHeight()
            .focusProperties {
                onEnter = { activeRailFocus.requestFocusSafely() }
            }
            .focusGroup()
    ) {
        TvDestination.entries.forEach { destination ->
            val selected = destination == activeDestination
            val itemFocus = if (destination == TvDestination.Home) homeRailFocus else settingsRailFocus
            WideNavigationRailItem(
                selected = selected,
                onClick = { onClickDestination(destination) },
                icon = {
                    Icon(
                        painter = painterResource(destination.iconRes),
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        text = stringResource(destination.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                railExpanded = railExpanded,
                modifier = Modifier
                    .focusRequester(itemFocus)
                    .onFocusChanged { state ->
                        if (state.hasFocus) onFocusDestination(destination)
                    }
                    .focusProperties { end = activeContentFocus }
                    .tvFocusScale(focusedScale = TV_RAIL_ITEM_FOCUS_SCALE)
            )
        }
    }
}

internal fun tvDestinationIndex(sceneKey: Any): Int? =
    TvDestination.entries.indexOfFirst { it.screen.toString() == sceneKey }.takeIf { it >= 0 }
