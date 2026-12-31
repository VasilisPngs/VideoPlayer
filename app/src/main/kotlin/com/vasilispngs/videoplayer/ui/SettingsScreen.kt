package com.vasilispngs.videoplayer.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.data.ThemeMode
import com.vasilispngs.videoplayer.ui.components.ContentMargin
import com.vasilispngs.videoplayer.ui.components.ListScreen
import com.vasilispngs.videoplayer.ui.components.OptionDialog
import com.vasilispngs.videoplayer.ui.components.SectionHeader
import com.vasilispngs.videoplayer.ui.components.SmallSpacing
import com.vasilispngs.videoplayer.ui.components.TvMaxPaneWidth
import com.vasilispngs.videoplayer.ui.components.isTelevision
import com.vasilispngs.videoplayer.ui.components.labelRes
import com.vasilispngs.videoplayer.ui.components.listItemColors
import com.vasilispngs.videoplayer.ui.components.rememberInitialFocus
import com.vasilispngs.videoplayer.ui.components.requestFocusSafely
import com.vasilispngs.videoplayer.ui.components.tvFocusScale

@Composable
fun SettingsScreen(
    viewModel: HomeViewModel,
    themeMode: ThemeMode,
    onBack: () -> Unit = {},
    listState: LazyListState = rememberLazyListState(),
    barState: TopAppBarState = rememberTopAppBarState(),
    focus: FocusRequester = remember { FocusRequester() },
    snackbarHostState: SnackbarHostState? = null,
    snackbarFocus: FocusRequester? = null,
    snackbarHost: @Composable () -> Unit = {},
    embedded: Boolean = false,
    focusContent: Boolean = true,
    onFocusConsumed: () -> Unit = {},
    externalBottomPadding: Dp = 0.dp,
    railFocus: FocusRequester? = null
) {
    val context = LocalContext.current
    val captioning = remember(context) {
        Intent(Settings.ACTION_CAPTIONING_SETTINGS).takeIf {
            context.packageManager.resolveActivity(it, PackageManager.ResolveInfoFlags.of(0)) != null
        }
    }

    SettingsContent(
        themeMode = themeMode,
        listState = listState,
        barState = barState,
        focus = focus,
        onBack = onBack,
        onSubtitles = captioning?.let { intent -> { context.open(intent) } },
        onThemeMode = viewModel::setThemeMode,
        snackbarHostState = snackbarHostState,
        snackbarFocus = snackbarFocus,
        snackbarHost = snackbarHost,
        embedded = embedded,
        focusContent = focusContent,
        onFocusConsumed = onFocusConsumed,
        externalBottomPadding = externalBottomPadding,
        railFocus = railFocus
    )
}

@Composable
internal fun SettingsContent(
    themeMode: ThemeMode,
    listState: LazyListState,
    barState: TopAppBarState,
    focus: FocusRequester,
    onBack: () -> Unit = {},
    onSubtitles: (() -> Unit)?,
    onThemeMode: (ThemeMode) -> Unit,
    snackbarHostState: SnackbarHostState? = null,
    snackbarFocus: FocusRequester? = null,
    snackbarHost: @Composable () -> Unit = {},
    television: Boolean = isTelevision(),
    embedded: Boolean = false,
    focusContent: Boolean = true,
    onFocusConsumed: () -> Unit = {},
    externalBottomPadding: Dp = 0.dp,
    railFocus: FocusRequester? = null
) {
    var themeDialog by rememberSaveable { mutableStateOf(false) }
    val motion = MaterialTheme.motionScheme
    val fade = motion.defaultEffectsSpec<Float>()
    val placement = motion.defaultSpatialSpec<IntOffset>()

    if (television) {
        val canScroll by remember(listState) {
            derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
        }
        val localSnackbarFocus = remember { FocusRequester() }
        val resolvedSnackbarFocus = snackbarFocus ?: localSnackbarFocus
        val snackbarAction = snackbarHostState?.currentSnackbarData?.visuals?.actionLabel != null
        val currentFocusConsumed by rememberUpdatedState(onFocusConsumed)

        LaunchedEffect(focusContent) {
            if (focusContent) {
                focus.requestFocusSafely()
                currentFocusConsumed()
            }
        }

        val paneBody: @Composable (Dp) -> Unit = { bottomPadding ->
            Column(
                modifier = Modifier
                    .widthIn(max = TvMaxPaneWidth)
                    .fillMaxWidth()
                    .fillMaxHeight()
            ) {
                Text(
                    text = stringResource(R.string.settings),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier
                        .padding(start = ContentMargin, top = SmallSpacing, bottom = SmallSpacing)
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
                        start = ContentMargin,
                        top = SmallSpacing,
                        end = ContentMargin,
                        bottom = bottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)
                ) {
                    if (onSubtitles != null) {
                        item(key = "playback", contentType = HEADER) {
                            SectionHeader(
                                text = stringResource(R.string.playback),
                                modifier = Modifier.animateItem(fade, placement, fade)
                            )
                        }
                        item(key = "subtitles", contentType = ROW) {
                            ValueItem(
                                title = R.string.subtitles,
                                value = stringResource(R.string.subtitle_size_and_style),
                                onClick = onSubtitles,
                                modifier = Modifier
                                    .animateItem(fade, placement, fade)
                                    .then(if (railFocus != null) Modifier.focusProperties { start = railFocus } else Modifier)
                                    .tvFocusScale()
                            )
                        }
                    }

                    item(key = "appearance", contentType = HEADER) {
                        SectionHeader(
                            text = stringResource(R.string.appearance),
                            modifier = Modifier.animateItem(fade, placement, fade)
                        )
                    }
                    item(key = "theme", contentType = ROW) {
                        ValueItem(
                            title = R.string.theme,
                            value = stringResource(themeMode.labelRes),
                            modifier = Modifier
                                .animateItem(fade, placement, fade)
                                .focusProperties {
                                    if (railFocus != null) start = railFocus
                                    if (snackbarAction) down = resolvedSnackbarFocus
                                }
                                .tvFocusScale()
                        ) {
                            themeDialog = true
                        }
                    }
                }
            }
        }

        if (embedded) {
            paneBody(ContentMargin + externalBottomPadding)
        } else {
            val homeRailFocus = remember { FocusRequester() }
            TvStandaloneShell(
                activeDestination = TvDestination.Settings,
                homeRailFocus = homeRailFocus,
                contentFocus = focus,
                onSelectDestination = { destination ->
                    if (destination == TvDestination.Home) onBack()
                },
                snackbarHostState = snackbarHostState,
                snackbarFocus = resolvedSnackbarFocus,
                snackbarUpFocus = focus,
                snackbarHost = snackbarHost
            ) { bottomPadding ->
                paneBody(bottomPadding)
            }
        }
    } else {
        rememberInitialFocus(true, focus)

        ListScreen(
            title = stringResource(R.string.settings),
            focus = focus,
            onBack = onBack,
            listState = listState,
            barState = barState,
            snackbarHost = snackbarHost
        ) { contentPadding, _, nestedScroll, canScroll, reveal ->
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
                if (onSubtitles != null) {
                    item(key = "playback", contentType = HEADER) {
                        SectionHeader(text = stringResource(R.string.playback), modifier = Modifier.animateItem(fade, placement, fade))
                    }
                    item(key = "subtitles", contentType = ROW) {
                        ValueItem(
                            title = R.string.subtitles,
                            value = stringResource(R.string.subtitle_size_and_style),
                            onClick = onSubtitles,
                            modifier = reveal.modifier.animateItem(fade, placement, fade)
                        )
                    }
                }

                item(key = "appearance", contentType = HEADER) {
                    SectionHeader(text = stringResource(R.string.appearance), modifier = Modifier.animateItem(fade, placement, fade))
                }
                item(key = "theme", contentType = ROW) {
                    ValueItem(
                        title = R.string.theme,
                        value = stringResource(themeMode.labelRes),
                        modifier = (if (onSubtitles == null) reveal.modifier else Modifier).animateItem(fade, placement, fade)
                    ) {
                        themeDialog = true
                    }
                }
            }
        }
    }

    if (themeDialog) {
        OptionDialog(
            title = stringResource(R.string.theme),
            options = ThemeMode.entries,
            current = themeMode,
            label = { stringResource(it.labelRes) },
            television = television,
            onDismiss = { themeDialog = false },
            onSelect = onThemeMode
        )
    }
}

@Composable
private fun ValueItem(@StringRes title: Int, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    SegmentedListItem(
        onClick = onClick,
        shapes = ListItemDefaults.segmentedShapes(0, 1),
        modifier = modifier,
        colors = listItemColors(),
        supportingContent = { Text(text = value) }
    ) {
        Text(text = stringResource(title))
    }
}
