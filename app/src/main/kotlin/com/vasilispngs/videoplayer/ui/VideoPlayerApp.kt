package com.vasilispngs.videoplayer.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalSharedAxisNavigationTransitions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.ScrimDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindow
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.isCrossWindowBlurEnabled
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.window.core.layout.WindowSizeClass
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.appContainer
import com.vasilispngs.videoplayer.data.SelfUpdate
import com.vasilispngs.videoplayer.data.ThemeMode
import com.vasilispngs.videoplayer.player.resetDisplayMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer
import kotlin.math.roundToInt

private val CompactMargin = 16.dp
internal val ContentMargin = 16.dp
private val WideMargin = 24.dp
private val SnackbarMargin = 12.dp
private val MaxListWidth = WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND.dp
internal val SmallSpacing = 8.dp
private val HeaderSpacing = 20.dp
private val EmptyPadding = 48.dp
internal val EmptyIconSize = 48.dp
internal val TvOverscanHorizontal = 48.dp
internal val TvOverscanVertical = 27.dp
private val DialogBlurRadius = 15.dp
private const val BLURRED_SCRIM_ALPHA = 0.2f
internal const val TABULAR_FIGURES = "tnum"

@Serializable
sealed interface Screen : NavKey {
    @Serializable
    data object Home : Screen

    @Serializable
    data object Settings : Screen

    @Serializable
    data class Folder(val uri: String, val title: String) : Screen

    @Serializable
    data class Player(val uri: String) : Screen
}

@Composable
fun VideoPlayerApp(viewModel: HomeViewModel, themeMode: ThemeMode, modifier: Modifier = Modifier) {
    val backStack = rememberSerializable(serializer = serializer()) { NavBackStack<Screen>(Screen.Home) }
    val current = backStack.last()
    val context = LocalContext.current
    val activity = LocalActivity.current
    val resources = LocalResources.current
    val container = remember(context) { context.appContainer }
    val window = LocalWindow.current
    val playing = current is Screen.Player
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.checkSelfUpdate() }
    SideEffect(playing) { if (!playing) window?.resetDisplayMode() }
    val updateConfirmation by viewModel.updateConfirmation.collectAsStateWithLifecycle()
    updateConfirmation?.let { confirmation ->
        SideEffect(confirmation) {
            viewModel.updateConfirmationShown(confirmation)
            if (runCatching { context.startActivity(confirmation) }.isFailure) {
                viewModel.updateConfirmationFailed(confirmation)
            }
        }
    }
    val navigationBarScrim = WindowInsets.navigationBars.getBottom(LocalDensity.current) > 0
    SideEffect(window, navigationBarScrim) { window?.isNavigationBarContrastEnforced = navigationBarScrim }
    val lightSystemBars = !playing && resources.getBoolean(R.bool.light_system_bars)
    SideEffect(window, lightSystemBars) {
        window?.let { currentWindow ->
            WindowCompat.getInsetsController(currentWindow, currentWindow.decorView).run {
                isAppearanceLightStatusBars = lightSystemBars
                isAppearanceLightNavigationBars = lightSystemBars
            }
        }
    }

    val selfUpdate by viewModel.selfUpdate.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { viewModel.updateApp() }
    val onUpdateApp = {
        if (askForNotifications(context, activity)) {
            notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.updateApp()
        }
    }
    val snackbarFocus = remember { FocusRequester() }

    LaunchedEffect(selfUpdate) {
        if (selfUpdate == SelfUpdate.Idle) return@LaunchedEffect
        val result = when (val status = selfUpdate) {
            SelfUpdate.Available -> snackbarHostState.showSnackbar(
                message = resources.getString(R.string.self_update_available),
                actionLabel = resources.getString(R.string.self_update_action),
                duration = SnackbarDuration.Indefinite
            )
            SelfUpdate.Downloading -> snackbarHostState.showSnackbar(
                message = resources.getString(R.string.self_update_downloading),
                duration = SnackbarDuration.Indefinite
            )
            SelfUpdate.Installing -> snackbarHostState.showSnackbar(
                message = resources.getString(R.string.self_update_installing),
                duration = SnackbarDuration.Indefinite
            )
            SelfUpdate.Failed -> snackbarHostState.showSnackbar(
                message = resources.getString(R.string.self_update_failed),
                actionLabel = resources.getString(R.string.try_again),
                duration = SnackbarDuration.Indefinite
            )
            SelfUpdate.Idle -> return@LaunchedEffect
        }
        if (result == SnackbarResult.ActionPerformed) onUpdateApp()
    }

    var returnedUri by rememberSaveable { mutableStateOf<String?>(null) }
    val open: (Screen) -> Unit = { screen ->
        if (backStack.last() != screen) {
            returnedUri = null
            backStack.add(screen)
        }
    }
    val goBack: () -> Unit = {
        if (backStack.size > 1) {
            returnedUri = (backStack.lastOrNull() as? Screen.Player)?.uri
            val _ = backStack.removeLastOrNull()
        }
    }
    val consumeReturnedUri: () -> Unit = { returnedUri = null }
    val density = LocalDensity.current
    val scrimColor = HorizontalSharedAxisNavigationTransitions.scrimColor
    val television = isTelevision()
    val motion = MaterialTheme.motionScheme
    val fade = motion.defaultEffectsSpec<Float>()
    val spatial = motion.defaultSpatialSpec<IntOffset>()
    val latestThemeMode by rememberUpdatedState(themeMode)
    val homeFocus = remember { FocusRequester() }
    val settingsFocus = remember { FocusRequester() }
    val homeTabFocus = remember { FocusRequester() }
    var tvFocusTarget by remember { mutableStateOf<Screen?>(Screen.Home) }
    var tvHomeHasContent by remember { mutableStateOf(true) }
    var tvFolderSnackbarUpFocus by remember { mutableStateOf<FocusRequester>(FocusRequester.Default) }
    var tvSnackbarHeight by remember { mutableIntStateOf(0) }
    val tvBottomPadding = with(density) { tvSnackbarHeight.toDp() }
    val snackbarAction = snackbarHostState.currentSnackbarData?.visuals?.actionLabel != null
    val selectTvTab: (Screen) -> Unit = { destination ->
        returnedUri = null
        tvFocusTarget = null
        when (destination) {
            Screen.Home -> while (backStack.size > 1) {
                val _ = backStack.removeLastOrNull()
            }
            Screen.Settings -> {
                while (backStack.size > 1) {
                    val _ = backStack.removeLastOrNull()
                }
                if (backStack.last() != Screen.Settings) backStack.add(Screen.Settings)
            }
            else -> Unit
        }
    }
    val tvGoBack: () -> Unit = {
        goBack()
        tvFocusTarget = backStack.lastOrNull()
    }
    val pop: (Screen) -> Unit = { screen ->
        if (backStack.lastOrNull() == screen) {
            if (television) tvGoBack() else goBack()
        }
    }

    val navDisplay: @Composable (Modifier) -> Unit = { navModifier ->
        NavDisplay(
            backStack = backStack,
            modifier = navModifier,
            onBack = if (television) tvGoBack else goBack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator()
            ),
            transitionSpec = {
                if (television) {
                    tvTabTransition(initialState.key, targetState.key, spatial, fade)
                } else {
                    HorizontalSharedAxisNavigationTransitions.forwardTransform()
                }
            },
            popTransitionSpec = {
                if (television) {
                    tvTabTransition(initialState.key, targetState.key, spatial, fade)
                } else {
                    HorizontalSharedAxisNavigationTransitions.backwardTransform()
                }
            },
            predictivePopTransformSpec = { backEvent ->
                HorizontalSharedAxisNavigationTransitions.predictiveBackTransform(backEvent, density, scrimColor)
            },
            entryProvider = entryProvider {
                entry<Screen.Home>(clazzContentKey = { it.toString() }) {
                    HomeScreen(
                        viewModel = viewModel,
                        thumbnails = container.thumbnails,
                        onOpen = open,
                        onSettings = {
                            if (television) {
                                selectTvTab(Screen.Settings)
                                tvFocusTarget = Screen.Settings
                            } else {
                                open(Screen.Settings)
                            }
                        },
                        focus = homeFocus,
                        returnedUri = returnedUri,
                        onReturnedUriConsumed = consumeReturnedUri,
                        snackbarHostState = snackbarHostState.takeIf { backStack.last() == Screen.Home },
                        snackbarFocus = snackbarFocus,
                        snackbarAction = snackbarAction,
                        snackbarHost = {
                            if (backStack.last() == Screen.Home) {
                                SnackbarHost(hostState = snackbarHostState, modifier = Modifier.focusRequester(snackbarFocus))
                            }
                        },
                        embedded = television,
                        focusContent = tvFocusTarget == Screen.Home,
                        onFocusConsumed = { if (tvFocusTarget == Screen.Home) tvFocusTarget = null },
                        externalBottomPadding = tvBottomPadding,
                        externalHomeTabFocus = homeTabFocus,
                        onHasContentChange = { tvHomeHasContent = it }
                    )
                }
                entry<Screen.Settings>(clazzContentKey = { it.toString() }) {
                    SettingsScreen(
                        viewModel = viewModel,
                        themeMode = latestThemeMode,
                        onBack = {
                            if (television) {
                                selectTvTab(Screen.Home)
                                tvFocusTarget = Screen.Home
                            } else {
                                pop(Screen.Settings)
                            }
                        },
                        focus = settingsFocus,
                        snackbarHostState = snackbarHostState.takeIf { backStack.last() == Screen.Settings },
                        snackbarFocus = snackbarFocus,
                        snackbarHost = {
                            if (backStack.last() == Screen.Settings) {
                                SnackbarHost(hostState = snackbarHostState)
                            }
                        },
                        embedded = television,
                        focusContent = tvFocusTarget == Screen.Settings,
                        onFocusConsumed = { if (tvFocusTarget == Screen.Settings) tvFocusTarget = null },
                        externalBottomPadding = tvBottomPadding
                    )
                }
                entry<Screen.Folder> { key ->
                    val folder = viewModel { FolderViewModel(key.uri.toUri(), container.library, container.progress) }
                    val entryFocus = remember { FocusRequester() }
                    FolderScreen(
                        title = key.title,
                        viewModel = folder,
                        thumbnails = container.thumbnails,
                        onOpen = open,
                        onBack = { pop(key) },
                        focus = entryFocus,
                        returnedUri = returnedUri,
                        onReturnedUriConsumed = consumeReturnedUri,
                        snackbarHostState = snackbarHostState.takeIf { backStack.last() == key },
                        snackbarFocus = snackbarFocus,
                        snackbarAction = snackbarAction,
                        snackbarHost = {
                            if (backStack.last() == key) {
                                SnackbarHost(hostState = snackbarHostState, modifier = Modifier.focusRequester(snackbarFocus))
                            }
                        },
                        embedded = television,
                        externalBottomPadding = tvBottomPadding,
                        snackbarUpActive = backStack.lastOrNull() == key,
                        onSnackbarUpFocusChange = { tvFolderSnackbarUpFocus = it }
                    )
                }
                entry<Screen.Player> { key ->
                    val player = viewModel {
                        PlayerViewModel(key.uri.toUri(), container.library, container.playback, container.scope)
                    }
                    PlayerScreen(
                        viewModel = player,
                        onExit = { pop(key) },
                        onNext = { next ->
                            if (backStack.lastOrNull() is Screen.Player) {
                                backStack[backStack.lastIndex] = Screen.Player(next.toString())
                            }
                        }
                    )
                }
            }
        )
    }

    if (television) {
        val snackbarUpFocus = when (current) {
            Screen.Home -> if (tvHomeHasContent) homeFocus else homeTabFocus
            Screen.Settings -> settingsFocus
            is Screen.Folder -> tvFolderSnackbarUpFocus
            is Screen.Player -> FocusRequester.Default
        }
        TvAppShell(
            current = current,
            snackbarHostState = snackbarHostState,
            snackbarFocus = snackbarFocus,
            snackbarUpFocus = snackbarUpFocus,
            homeTabFocus = homeTabFocus,
            snackbarDownOnTopBar = current == Screen.Home && !tvHomeHasContent && snackbarAction,
            onSelectTab = selectTvTab,
            onFocusTabContent = { tvFocusTarget = it },
            onSnackbarHeightChange = { tvSnackbarHeight = it },
            modifier = modifier
        ) {
            navDisplay(Modifier.fillMaxSize())
        }
    } else {
        navDisplay(modifier)
    }
}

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
internal fun isTelevision(): Boolean {
    val context = LocalContext.current
    return remember(context) { context.packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) }
}

@Composable
internal fun tvOverscan(): WindowInsets = if (isTelevision()) {
    WindowInsets(TvOverscanHorizontal, TvOverscanVertical, TvOverscanHorizontal, TvOverscanVertical)
} else {
    WindowInsets(0)
}

@Composable
internal fun rememberInitialFocus(ready: Boolean, focus: FocusRequester) {
    val inputModeManager = LocalInputModeManager.current
    LaunchedEffect(ready) {
        if (ready && inputModeManager.inputMode == InputMode.Keyboard) focus.requestFocus()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ActionTooltip(
    label: String,
    position: TooltipAnchorPosition = TooltipAnchorPosition.Above,
    content: @Composable () -> Unit
) {
    if (isTelevision()) {
        content()
    } else {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberTooltipPositionProvider(position),
            tooltip = { PlainTooltip { Text(text = label) } },
            state = rememberTooltipState(),
            content = content
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BarAction(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    ActionTooltip(label = label, position = TooltipAnchorPosition.Below) {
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
internal fun <T> OptionDialog(
    title: String,
    options: List<T>,
    current: T,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    extraButton: (@Composable () -> Unit)? = null
) {
    val parentInput = LocalInputModeManager.current
    val focus = remember { FocusRequester() }
    val scrollState = rememberScrollState()
    val focusedIndex = options.indexOf(current).takeIf { it >= 0 } ?: 0
    val colors = ListItemDefaults.colors(
        containerColor = Color.Transparent,
        selectedContainerColor = Color.Transparent,
        selectedContentColor = MaterialTheme.colorScheme.onSurface,
        selectedLeadingContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    )
    val rowPadding = PaddingValues(
        top = ListItemDefaults.ContentPadding.calculateTopPadding(),
        bottom = ListItemDefaults.ContentPadding.calculateBottomPadding()
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            val dialogInput = LocalInputModeManager.current
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes(),
                modifier = if (options.isEmpty()) Modifier.focusRequester(focus) else Modifier
            ) {
                Text(text = stringResource(R.string.ok))
            }
            LaunchedEffect(Unit) {
                if (parentInput.inputMode == InputMode.Keyboard || dialogInput.inputMode == InputMode.Keyboard) {
                    focus.requestFocus()
                }
            }
        },
        dismissButton = extraButton,
        title = { Text(text = title) },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(scrollState, enabled = scrollState.canScrollForward || scrollState.canScrollBackward)
                    .selectableGroup()
            ) {
                options.forEachIndexed { index, option ->
                    val selected = option == current
                    ListItem(
                        selected = selected,
                        onClick = { onSelect(option) },
                        colors = colors,
                        contentPadding = rowPadding,
                        modifier = if (index == focusedIndex) Modifier.focusRequester(focus) else Modifier,
                        leadingContent = { RadioButton(selected = selected, onClick = null) }
                    ) {
                        Text(text = label(option))
                    }
                }
            }
        },
        properties = dialogProperties()
    )
}

@Composable
internal fun dialogProperties() = DialogProperties(
    blurBehindRadius = DialogBlurRadius,
    scrimAlpha = if (LocalWindowInfo.current.isCrossWindowBlurEnabled) BLURRED_SCRIM_ALPHA else ScrimDefaults.color.alpha
)

@Composable
private fun rememberCollapsibleScrollBehavior(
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

@Composable
internal fun listItemColors() = MaterialTheme.colorScheme.surfaceContainer.let { container ->
    ListItemDefaults.segmentedColors(containerColor = container, disabledContainerColor = container)
}

private fun askForNotifications(context: Context, activity: Activity?): Boolean =
    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
        activity?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == false

internal class TopReveal(scope: CoroutineScope, listState: LazyListState, barState: TopAppBarState) {
    val modifier = Modifier.onFocusEvent { state ->
        if (state.hasFocus) scope.reveal(listState, barState)
    }
}

@Composable
private fun rememberTopReveal(listState: LazyListState, barState: TopAppBarState): TopReveal {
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
