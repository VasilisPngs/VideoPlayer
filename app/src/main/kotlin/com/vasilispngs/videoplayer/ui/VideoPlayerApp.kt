package com.vasilispngs.videoplayer.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalWindow
import androidx.compose.ui.unit.IntOffset
import androidx.core.net.toUri
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import com.vasilispngs.videoplayer.R
import com.vasilispngs.videoplayer.appContainer
import com.vasilispngs.videoplayer.data.SelfUpdate
import com.vasilispngs.videoplayer.data.ThemeMode
import com.vasilispngs.videoplayer.player.resetDisplayMode
import com.vasilispngs.videoplayer.ui.components.SharedAxisTransitions
import com.vasilispngs.videoplayer.ui.components.isTelevision
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer
import java.io.File

private const val NOTIFICATION_ASKED_MARKER = "notification-permission-asked"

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
    val scope = rememberCoroutineScope()
    val container = remember(context) { context.appContainer }
    val window = LocalWindow.current
    val playing = current is Screen.Player
    LifecycleEventEffect(Lifecycle.Event.ON_START) { viewModel.checkSelfUpdate() }
    SideEffect(playing) { if (!playing) window?.resetDisplayMode() }
    DisposableEffect(window, playing) {
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        if (playing) {
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (playing) controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }
    val updateConfirmation by viewModel.updateConfirmation.collectAsStateWithLifecycle()
    updateConfirmation?.let { confirmation ->
        SideEffect(confirmation) {
            viewModel.updateConfirmationShown(confirmation)
            if (runCatching { context.startActivity(confirmation) }.isFailure) {
                viewModel.updateConfirmationFailed(confirmation)
            }
        }
    }
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val navigationBars = WindowInsets.navigationBars
    val navigationBarScrim = navigationBars.getBottom(density) > 0 ||
        navigationBars.getLeft(density, layoutDirection) > 0 ||
        navigationBars.getRight(density, layoutDirection) > 0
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
        if (!needsNotificationCheck(context, activity)) {
            viewModel.updateApp()
        } else {
            scope.launch {
                val ask = withContext(Dispatchers.IO) { consumeNotificationPrompt(context) }
                if (ask) {
                    notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    viewModel.updateApp()
                }
            }
        }
    }
    val snackbarFocus = remember { FocusRequester() }

    LaunchedEffect(selfUpdate) {
        if (selfUpdate == SelfUpdate.Idle) return@LaunchedEffect
        val result = when (selfUpdate) {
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
    val television = isTelevision()
    val motion = MaterialTheme.motionScheme
    val fade = motion.defaultEffectsSpec<Float>()
    val spatial = motion.defaultSpatialSpec<IntOffset>()
    val latestThemeMode by rememberUpdatedState(themeMode)
    val homeFocus = remember { FocusRequester() }
    val settingsFocus = remember { FocusRequester() }
    val homeRailFocus = remember { FocusRequester() }
    val settingsRailFocus = remember { FocusRequester() }
    var tvFocusTarget by remember { mutableStateOf<Screen?>(Screen.Home) }
    var tvHomeHasContent by remember { mutableStateOf(true) }
    var tvFolderSnackbarUpFocus by remember { mutableStateOf<FocusRequester>(FocusRequester.Default) }
    var tvSnackbarHeight by remember { mutableIntStateOf(0) }
    val tvBottomPadding = with(density) { tvSnackbarHeight.toDp() }
    val snackbarAction = snackbarHostState.currentSnackbarData?.visuals?.actionLabel != null
    val activeRailFocus = if (current == Screen.Settings) settingsRailFocus else homeRailFocus
    val selectTvDestination: (Screen) -> Unit = { destination ->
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
                    SharedAxisTransitions.railDestination(
                        fromIndex = tvDestinationIndex(initialState.key),
                        toIndex = tvDestinationIndex(targetState.key),
                        spatial = spatial,
                        fade = fade
                    )
                } else {
                    SharedAxisTransitions.forward(spatial, fade)
                }
            },
            popTransitionSpec = {
                if (television) {
                    SharedAxisTransitions.railDestination(
                        fromIndex = tvDestinationIndex(initialState.key),
                        toIndex = tvDestinationIndex(targetState.key),
                        spatial = spatial,
                        fade = fade
                    )
                } else {
                    SharedAxisTransitions.backward(spatial, fade)
                }
            },
            predictivePopTransitionSpec = { swipeEdge ->
                SharedAxisTransitions.predictiveBack(swipeEdge, spatial, fade)
            },
            entryProvider = entryProvider {
                entry<Screen.Home>(clazzContentKey = { it.toString() }) {
                    HomeScreen(
                        viewModel = viewModel,
                        thumbnails = container.thumbnails,
                        onOpen = open,
                        onSettings = {
                            if (television) {
                                selectTvDestination(Screen.Settings)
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
                        externalHomeRailFocus = homeRailFocus,
                        onHasContentChange = { tvHomeHasContent = it }
                    )
                }
                entry<Screen.Settings>(clazzContentKey = { it.toString() }) {
                    SettingsScreen(
                        viewModel = viewModel,
                        themeMode = latestThemeMode,
                        onBack = {
                            if (television) {
                                selectTvDestination(Screen.Home)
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
                        externalBottomPadding = tvBottomPadding,
                        railFocus = settingsRailFocus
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
                        onSnackbarUpFocusChange = { tvFolderSnackbarUpFocus = it },
                        railFocus = homeRailFocus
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
        val activeContentFocus = when (current) {
            Screen.Home -> if (tvHomeHasContent) homeFocus else if (snackbarAction) snackbarFocus else FocusRequester.Default
            Screen.Settings -> settingsFocus
            is Screen.Folder -> tvFolderSnackbarUpFocus
            is Screen.Player -> FocusRequester.Default
        }
        val snackbarUpFocus = when (current) {
            Screen.Home -> if (tvHomeHasContent) homeFocus else homeRailFocus
            Screen.Settings -> settingsFocus
            is Screen.Folder -> tvFolderSnackbarUpFocus
            is Screen.Player -> FocusRequester.Default
        }
        TvVideoPlayerShell(
            current = current,
            snackbarHostState = snackbarHostState,
            snackbarFocus = snackbarFocus,
            snackbarUpFocus = snackbarUpFocus,
            homeRailFocus = homeRailFocus,
            settingsRailFocus = settingsRailFocus,
            activeRailFocus = activeRailFocus,
            activeContentFocus = activeContentFocus,
            onSelectDestination = selectTvDestination,
            onFocusDestinationContent = { tvFocusTarget = it },
            onSnackbarHeightChange = { tvSnackbarHeight = it },
            modifier = modifier
        ) {
            navDisplay(Modifier.fillMaxSize())
        }
    } else {
        navDisplay(modifier)
    }
}

private fun needsNotificationCheck(context: Context, activity: Activity?): Boolean =
    context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED &&
        activity?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) == false

private fun consumeNotificationPrompt(context: Context): Boolean {
    val marker = File(context.noBackupFilesDir, NOTIFICATION_ASKED_MARKER)
    if (marker.exists()) return false
    val _ = runCatching {
        marker.parentFile?.mkdirs()
        marker.createNewFile()
    }
    return true
}
