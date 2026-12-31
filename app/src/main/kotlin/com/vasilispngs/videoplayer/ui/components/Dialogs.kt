package com.vasilispngs.videoplayer.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.ScrimDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.isCrossWindowBlurEnabled
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.vasilispngs.videoplayer.R

private val DialogBlurRadius = 15.dp
private const val BLURRED_SCRIM_ALPHA = 0.2f

@Composable
internal fun dialogProperties(): DialogProperties = DialogProperties(
    blurBehindRadius = DialogBlurRadius,
    scrimAlpha = if (LocalWindowInfo.current.isCrossWindowBlurEnabled) BLURRED_SCRIM_ALPHA else ScrimDefaults.color.alpha
)

@Composable
internal fun DialogInitialFocus(
    focus: FocusRequester,
    parentInputMode: InputMode,
    television: Boolean,
    alwaysFocus: Boolean = false
) {
    val dialogInput = LocalInputModeManager.current
    val windowInfo = LocalWindowInfo.current
    val shouldFocus = alwaysFocus ||
        television ||
        parentInputMode == InputMode.Keyboard ||
        dialogInput.inputMode == InputMode.Keyboard
    LaunchedEffect(shouldFocus) {
        if (shouldFocus) focus.requestFocusSafely()
    }
    var focusedOnWindow by remember { mutableStateOf(false) }
    LaunchedEffect(windowInfo.isWindowFocused, shouldFocus) {
        if (shouldFocus && windowInfo.isWindowFocused && !focusedOnWindow) {
            focusedOnWindow = true
            focus.requestFocusSafely()
        }
    }
}

@Composable
internal fun <T> OptionDialog(
    title: String,
    options: List<T>,
    current: T,
    onDismiss: () -> Unit,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    television: Boolean = isTelevision(),
    extraButton: (@Composable () -> Unit)? = null
) {
    val parentInput = LocalInputModeManager.current.inputMode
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
        horizontal = if (television) SmallSpacing else 0.dp,
        vertical = ListItemDefaults.ContentPadding.calculateTopPadding()
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .then(if (options.isEmpty()) Modifier.focusRequester(focus) else Modifier)
                    .tvFocusScale(enabled = television, focusedScale = TV_BUTTON_FOCUS_SCALE)
            ) {
                Text(text = stringResource(R.string.ok))
            }
            DialogInitialFocus(focus = focus, parentInputMode = parentInput, television = television)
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
                        modifier = Modifier
                            .then(if (index == focusedIndex) Modifier.focusRequester(focus) else Modifier)
                            .tvFocusScale(enabled = television),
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
internal fun ConfirmRemoveDialog(
    title: String,
    television: Boolean = isTelevision(),
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    val parentInput = LocalInputModeManager.current.inputMode
    val focus = remember { FocusRequester() }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier
                    .focusRequester(focus)
                    .tvFocusScale(enabled = television, focusedScale = TV_BUTTON_FOCUS_SCALE)
            ) {
                Text(text = stringResource(R.string.ok))
            }
            DialogInitialFocus(focus = focus, parentInputMode = parentInput, television = television)
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.tvFocusScale(enabled = television, focusedScale = TV_BUTTON_FOCUS_SCALE)
            ) {
                Text(text = stringResource(R.string.cancel))
            }
        },
        title = { Text(text = title) },
        properties = dialogProperties()
    )
}
