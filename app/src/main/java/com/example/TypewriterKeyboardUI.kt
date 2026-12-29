package com.example

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val BACKSPACE_INITIAL_DELAY_MS = 400L
private const val BACKSPACE_REPEAT_INTERVAL_MS = 55L
private const val SHIFT_DOUBLE_TAP_WINDOW_MS = 320L

data class MeasuredKeyAnchor(
    val centerInRoot: Offset,
    val widthPx: Float,
)

object ShiftDoubleTapSignal {
    @Volatile
    var pendingCapsLockToggle: Boolean = false

    val asShiftAction: KeyAction
        get() {
            pendingCapsLockToggle = true
            return KeyAction.Shift
        }
}

@Composable
fun TypewriterKeyboardUI(
    settings: KeyboardSettings,
    layer: KeyboardLayer,
    shiftState: ShiftState,
    enterAction: ImeEnterAction,
    onKeyAction: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
    applyNavigationBarInsets: Boolean = true,
    showBottomNavRow: Boolean = false,
    isVoiceListening: Boolean = false,
    onHideKeyboard: () -> Unit = {},
    onVoiceClick: () -> Unit = {},
    onGlobeLongPress: () -> Unit = { onKeyAction(KeyAction.Globe) },
    onFlipOneHanded: () -> Unit = {},
    onExitOneHanded: () -> Unit = {},
    onFloatingDragDelta: (dxDp: Float, dyDp: Float) -> Unit = { _, _ -> },
    onFloatingDragEnd: () -> Unit = {},
    onExitFloating: () -> Unit = {},
    topContent: @Composable () -> Unit = {},
) {
    val theme = settings.activeTheme
    val density = LocalDensity.current
    val outerShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

    val rootBaseModifier = modifier
        .fillMaxWidth()
        .let { base ->
            if (applyNavigationBarInsets) {
                base.windowInsetsPadding(WindowInsets.navigationBars)
            } else {
                base
            }
        }

    if (settings.floatingMode) {
        BoxWithConstraints(
            modifier = rootBaseModifier.padding(vertical = 4.dp),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val maxOffsetX = (maxWidth * 0.14f).value
            val clampedX = settings.floatingOffsetXDp.coerceIn(-maxOffsetX, maxOffsetX)
            val clampedY = settings.floatingOffsetYDp.coerceIn(-120f, 0f)
            val dxPx = with(density) { clampedX.dp.toPx() }.roundToInt()
            val dyPx = with(density) { clampedY.dp.toPx() }.roundToInt()

            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 10.dp,
                color = theme.chassisBottom,
                modifier = Modifier
                    .fillMaxWidth(settings.floatingWidthFraction)
                    .offset { IntOffset(dxPx, dyPx) }
                    .border(1.dp, theme.combSlotBorder, RoundedCornerShape(24.dp))
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                Column {
                    topContent()
                    CoreMechanicalKeyGrid(
                        settings = settings,
                        layer = layer,
                        shiftState = shiftState,
                        enterAction = enterAction,
                        onKeyAction = onKeyAction,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
                            .background(theme.toolbarBg)
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragEnd = { onFloatingDragEnd() },
                                    onDragCancel = { onFloatingDragEnd() },
                                ) { change, dragAmount ->
                                    change.consume()
                                    val dx = with(density) { dragAmount.x.toDp().value }
                                    val dy = with(density) { dragAmount.y.toDp().value }
                                    onFloatingDragDelta(dx, dy)
                                }
                            }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Spacer(modifier = Modifier.width(36.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = "Drag floating keyboard",
                                tint = theme.toolbarIcon.copy(alpha = 0.72f),
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "DRAG",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp,
                                letterSpacing = 1.sp,
                                color = theme.toolbarIcon.copy(alpha = 0.6f),
                            )
                        }
                        IconButton(
                            onClick = onExitFloating,
                            modifier = Modifier.testTag("exit_floating_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInFull,
                                contentDescription = "Dock full width",
                                tint = theme.toolbarIcon,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    } else if (settings.oneHandedSide != OneHandedSide.OFF) {
        val isLeft = settings.oneHandedSide == OneHandedSide.LEFT
        Column(
            modifier = rootBaseModifier
                .clip(outerShape)
                .background(Brush.verticalGradient(listOf(theme.chassisTop, theme.chassisBottom))),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!isLeft) {
                    OneHandedSideRail(
                        theme = theme,
                        isDockedLeft = false,
                        onFlip = onFlipOneHanded,
                        onExpand = onExitOneHanded,
                        modifier = Modifier.weight(0.22f),
                    )
                }
                Column(modifier = Modifier.weight(0.78f)) {
                    topContent()
                    CoreMechanicalKeyGrid(
                        settings = settings,
                        layer = layer,
                        shiftState = shiftState,
                        enterAction = enterAction,
                        onKeyAction = onKeyAction,
                    )
                }
                if (isLeft) {
                    OneHandedSideRail(
                        theme = theme,
                        isDockedLeft = true,
                        onFlip = onFlipOneHanded,
                        onExpand = onExitOneHanded,
                        modifier = Modifier.weight(0.22f),
                    )
                }
            }
            if (showBottomNavRow) {
                KeyboardBottomNavRow(
                    theme = theme,
                    isVoiceListening = isVoiceListening,
                    onHideKeyboard = onHideKeyboard,
                    onGlobeTap = { onKeyAction(KeyAction.Globe) },
                    onGlobeLongPress = onGlobeLongPress,
                    onVoiceClick = onVoiceClick,
                )
            }
        }
    } else {
        Column(
            modifier = rootBaseModifier
                .clip(outerShape)
                .background(Brush.verticalGradient(listOf(theme.chassisTop, theme.chassisBottom))),
        ) {
            topContent()
            CoreMechanicalKeyGrid(
                settings = settings,
                layer = layer,
                shiftState = shiftState,
                enterAction = enterAction,
                onKeyAction = onKeyAction,
            )
            if (showBottomNavRow) {
                KeyboardBottomNavRow(
                    theme = theme,
                    isVoiceListening = isVoiceListening,
                    onHideKeyboard = onHideKeyboard,
                    onGlobeTap = { onKeyAction(KeyAction.Globe) },
                    onGlobeLongPress = onGlobeLongPress,
                    onVoiceClick = onVoiceClick,
                )
            }
        }
    }
}

@Composable
private fun OneHandedSideRail(
    theme: TypewriterTheme,
    isDockedLeft: Boolean,
    onFlip: () -> Unit,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .heightIn(min = 190.dp)
            .padding(vertical = 12.dp, horizontal = 4.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconButton(
            onClick = onExpand,
            modifier = Modifier
                .clip(CircleShape)
                .background(theme.toolbarPillBg)
                .testTag("one_handed_expand_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.OpenInFull,
                contentDescription = "Expand keyboard full width",
                tint = theme.toolbarIcon,
                modifier = Modifier.size(20.dp),
            )
        }
        IconButton(
            onClick = onFlip,
            modifier = Modifier
                .clip(CircleShape)
                .background(theme.toolbarPillBg)
                .testTag("one_handed_flip_button"),
        ) {
            Icon(
                imageVector = if (isDockedLeft) {
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight
                } else {
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft
                },
                contentDescription = "Switch one-handed side",
                tint = theme.toolbarIcon,
                modifier = Modifier.size(24.dp),
            )
        }
        Icon(
            imageVector = Icons.Rounded.SwapHoriz,
            contentDescription = null,
            tint = theme.toolbarIcon.copy(alpha = 0.45f),
            modifier = Modifier.size(16.dp),
        )
    }
}

/**
 * Airy minimalist bottom navigation bar matching the reference screenshots:
 * Globe icon far left, subtle hide chevron centered, Microphone icon far right.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun KeyboardBottomNavRow(
    theme: TypewriterTheme,
    isVoiceListening: Boolean = false,
    onHideKeyboard: () -> Unit,
    onGlobeTap: () -> Unit,
    onGlobeLongPress: () -> Unit,
    onVoiceClick: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.chassisBottom),
    ) {
        // Delicate hairline separating mechanical bay from bottom navigation icons
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(theme.panelBorder.copy(alpha = 0.7f))
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = onGlobeTap,
                        onLongClick = onGlobeLongPress,
                    )
                    .testTag("bottom_globe_switcher"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = stringResource(R.string.cd_globe_key),
                    tint = theme.toolbarIcon,
                    modifier = Modifier.size(25.dp),
                )
            }

            IconButton(
                onClick = onHideKeyboard,
                modifier = Modifier.testTag("hide_keyboard_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.cd_hide_keyboard),
                    tint = theme.toolbarIcon.copy(alpha = 0.35f),
                    modifier = Modifier.size(22.dp),
                )
            }

            IconButton(
                onClick = onVoiceClick,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (isVoiceListening) theme.toolbarAccentPillBg else Color.Transparent)
                    .testTag("bottom_voice_button"),
            ) {
                Icon(
                    imageVector = if (isVoiceListening) Icons.Rounded.Mic else Icons.Outlined.Mic,
                    contentDescription = stringResource(R.string.cd_voice_typing),
                    tint = if (isVoiceListening) theme.toolbarAccentIcon else theme.toolbarIcon,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun CoreMechanicalKeyGrid(
    settings: KeyboardSettings,
    layer: KeyboardLayer,
    shiftState: ShiftState,
    enterAction: ImeEnterAction,
    onKeyAction: (KeyAction) -> Unit,
) {
    val theme = settings.activeTheme
    val isNumpad = layer == KeyboardLayer.NUMPAD

    var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val keyAnchors = remember { mutableStateMapOf<String, MeasuredKeyAnchor>() }
    val keyPressProgress = remember { mutableStateMapOf<String, Float>() }
    val rowBottomYs = remember { mutableStateMapOf<Int, Float>() }
    var lastShiftTapMs by remember { mutableStateOf(0L) }

    val leverVisibility by animateFloatAsState(
        targetValue = if (settings.showMechanicalLevers) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "leverVisibility",
    )

    val rows = remember(layer, shiftState, enterAction, settings.languageLayout) {
        buildKeyboardRows(
            layer = layer,
            shiftState = shiftState,
            enterAction = enterAction,
            languageLayout = settings.languageLayout,
        )
    }

    LaunchedEffect(layer, settings.languageLayout) {
        val validIds = rows.flatten().map { it.id }.toSet()
        keyAnchors.keys.filter { it !in validIds }.forEach { keyAnchors.remove(it) }
    }

    val handleAction: (KeyAction) -> Unit = { action ->
        if (action is KeyAction.Shift) {
            val now = android.os.SystemClock.uptimeMillis()
            val isDoubleTap = (now - lastShiftTapMs) <= SHIFT_DOUBLE_TAP_WINDOW_MS
            lastShiftTapMs = if (isDoubleTap) 0L else now
            if (isDoubleTap) {
                onKeyAction(ShiftDoubleTapSignal.asShiftAction)
            } else {
                onKeyAction(action)
            }
        } else {
            onKeyAction(action)
        }
    }

    val targetRowHeightDp = if (isNumpad) {
        ((settings.keyboardHeightDp + 24f) / 4f).coerceIn(54f, 76f).dp
    } else {
        ((settings.keyboardHeightDp - 44f) / 4f).coerceIn(48f, 72f).dp
    }

    val slotCount = if (isNumpad) 17 else 18

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(theme.chassisTop, theme.chassisBottom)))
            .onGloballyPositioned { coords ->
                rootOriginInRoot = coords.positionInRoot()
            },
    ) {
        // Bottom mechanical skeleton layer matching Screenshot 1 & 2
        Canvas(modifier = Modifier.matchParentSize()) {
            drawTypewriterSkeleton(
                theme = theme,
                isNumpad = isNumpad,
                leverVisibility = leverVisibility,
                slotCount = slotCount,
                rootOriginInRoot = rootOriginInRoot,
                keyAnchors = keyAnchors,
                keyPressProgress = keyPressProgress,
                rowBottomYs = rowBottomYs.entries.sortedBy { it.key }.map { it.value },
            )
        }

        // Top keycap grid floating cleanly above the steel skeleton
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (isNumpad) 24.dp else 5.dp,
                    end = if (isNumpad) 24.dp else 5.dp,
                    top = if (settings.showMechanicalLevers) 30.dp else 12.dp,
                    bottom = if (settings.showMechanicalLevers) 26.dp else 10.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(if (isNumpad) 10.dp else 7.dp),
        ) {
            rows.forEachIndexed { rowIndex, rowKeys ->
                val horizontalPadding: Dp = if (!isNumpad && rowIndex == 1 && rowKeys.size == 9) 16.dp else 0.dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding)
                        .onGloballyPositioned { coords ->
                            val relBottom = (coords.positionInRoot().y - rootOriginInRoot.y) + coords.size.height
                            rowBottomYs[rowIndex] = relBottom
                        },
                    horizontalArrangement = if (isNumpad) {
                        Arrangement.SpaceBetween
                    } else {
                        Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally)
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    rowKeys.forEach { key ->
                        val itemModifier = if (isNumpad) {
                            if (key.isCircular) {
                                Modifier.size(targetRowHeightDp + 2.dp)
                            } else {
                                Modifier.width((targetRowHeightDp + 2.dp) * 1.38f)
                            }
                        } else {
                            Modifier.weight(key.weight)
                        }
                        TypewriterKeycap(
                            key = key,
                            theme = theme,
                            shiftState = shiftState,
                            enterAction = enterAction,
                            languageLayout = settings.languageLayout,
                            rowHeight = if (isNumpad) targetRowHeightDp + 2.dp else targetRowHeightDp,
                            isNumpad = isNumpad,
                            onAction = handleAction,
                            onAnchorMeasured = { anchor ->
                                if (key.leverEnabled) {
                                    keyAnchors[key.id] = anchor
                                }
                            },
                            onPressProgressChanged = { progress ->
                                if (progress <= 0.001f) {
                                    keyPressProgress.remove(key.id)
                                } else {
                                    keyPressProgress[key.id] = progress
                                }
                            },
                            modifier = itemModifier,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TypewriterKeycap(
    key: KeyboardKeyModel,
    theme: TypewriterTheme,
    shiftState: ShiftState,
    enterAction: ImeEnterAction,
    languageLayout: KeyboardLanguageLayout,
    rowHeight: Dp,
    isNumpad: Boolean,
    onAction: (KeyAction) -> Unit,
    onAnchorMeasured: (MeasuredKeyAnchor) -> Unit,
    onPressProgressChanged: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val currentAction by rememberUpdatedState(key.action)
    val currentOnAction by rememberUpdatedState(onAction)
    var isPressed by remember { mutableStateOf(false) }

    val pressProgress by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = if (isPressed) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        },
        label = "keyPress_${key.id}",
    )

    LaunchedEffect(pressProgress) {
        onPressProgressChanged(pressProgress)
    }

    val density = LocalDensity.current
    val maxDepressPx = with(density) { 3.5.dp.toPx() }
    val minShadowPx = with(density) { 1.dp.toPx() }
    val maxShadowPx = with(density) { 7.dp.toPx() }

    val contentDesc = when (key.action) {
        KeyAction.Shift -> if (shiftState == ShiftState.CAPS_LOCK) {
            stringResource(R.string.cd_caps_lock)
        } else {
            stringResource(R.string.cd_shift_key)
        }
        KeyAction.Backspace -> stringResource(R.string.cd_backspace_key)
        KeyAction.OpenEmoji -> "Emoji"
        KeyAction.Globe -> stringResource(R.string.cd_globe_key)
        KeyAction.Space -> stringResource(R.string.cd_space_key)
        KeyAction.Enter -> enterAction.label
        is KeyAction.SwitchLayer -> key.label
        is KeyAction.Text -> key.label
    }

    val keyShape = if (key.isCircular) CircleShape else RoundedCornerShape(28.dp)

    // Double-bevel brushed chrome bezel matching reference screenshots
    val outerRimBrush = remember(theme) {
        Brush.linearGradient(
            colors = listOf(theme.rimDark, theme.rimLight, theme.rimMid, theme.rimDark, theme.rimLight),
            start = Offset.Zero,
            end = Offset(120f, 120f),
        )
    }

    val faceTopColor: Color
    val faceBottomColor: Color
    val facePressedColor: Color
    val legendColor: Color

    when (key.action) {
        KeyAction.Backspace -> {
            faceTopColor = theme.backspaceTop
            faceBottomColor = theme.backspaceBottom
            facePressedColor = theme.backspacePressed
            legendColor = theme.backspaceLegend
        }
        KeyAction.Enter -> {
            faceTopColor = theme.enterTop
            faceBottomColor = theme.enterBottom
            facePressedColor = theme.enterPressed
            legendColor = theme.enterLegend
        }
        KeyAction.Shift, is KeyAction.SwitchLayer, KeyAction.Globe, KeyAction.Space, KeyAction.OpenEmoji -> {
            faceTopColor = theme.specialKeyFaceTop
            faceBottomColor = theme.specialKeyFaceBottom
            facePressedColor = theme.specialKeyFacePressed
            legendColor = theme.specialKeyLegend
        }
        is KeyAction.Text -> {
            faceTopColor = theme.keyFaceTop
            faceBottomColor = theme.keyFaceBottom
            facePressedColor = theme.keyFacePressed
            legendColor = theme.keyLegend
        }
    }

    val faceBrush = if (isPressed) {
        Brush.verticalGradient(listOf(facePressedColor, faceBottomColor))
    } else {
        Brush.radialGradient(
            colors = listOf(faceTopColor, faceTopColor, faceBottomColor),
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .height(rowHeight)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                onAnchorMeasured(
                    MeasuredKeyAnchor(
                        centerInRoot = Offset(
                            x = pos.x + coords.size.width / 2f,
                            y = pos.y + coords.size.height / 2f,
                        ),
                        widthPx = coords.size.width.toFloat(),
                    )
                )
            }
            .testTag("key_${key.id}")
            .semantics {
                role = Role.Button
                contentDescription = contentDesc
            }
            .pointerInput(key.id) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true

                    val actionNow = currentAction
                    currentOnAction(actionNow)

                    var repeatJob: Job? = null
                    if (actionNow is KeyAction.Backspace) {
                        repeatJob = scope.launch {
                            delay(BACKSPACE_INITIAL_DELAY_MS)
                            while (isActive) {
                                currentOnAction(KeyAction.Backspace)
                                delay(BACKSPACE_REPEAT_INTERVAL_MS)
                            }
                        }
                    }

                    waitForUpOrCancellation()
                    repeatJob?.cancel()
                    isPressed = false
                }
            },
    ) {
        val visualModifier = if (key.isCircular) {
            Modifier
                .fillMaxSize()
                .padding(horizontal = 0.5.dp, vertical = 1.5.dp)
                .aspectRatio(1f, matchHeightConstraintsFirst = true)
        } else {
            Modifier
                .fillMaxSize()
                .padding(horizontal = 1.5.dp, vertical = 2.5.dp)
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = visualModifier
                .graphicsLayer {
                    val scale = 1f - (0.06f * pressProgress)
                    scaleX = scale
                    scaleY = scale
                    translationY = maxDepressPx * pressProgress
                    shadowElevation = maxShadowPx - ((maxShadowPx - minShadowPx) * pressProgress)
                    shape = keyShape
                    clip = true
                    ambientShadowColor = theme.keyDropShadow
                    spotShadowColor = theme.keyDropShadow
                }
                .background(outerRimBrush, keyShape)
                .padding(if (isNumpad) 3.6.dp else 3.0.dp)
                // Delicate dark concave inner groove between chrome bezel and porcelain face
                .border(0.9.dp, Color.Black.copy(alpha = 0.24f), keyShape)
                .padding(0.7.dp)
                .clip(keyShape)
                .background(faceBrush),
        ) {
            when (key.action) {
                KeyAction.Shift -> {
                    val isShiftActive = shiftState != ShiftState.LOWERCASE
                    val shiftColor = if (isShiftActive) theme.capsLedActive else legendColor
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Canvas(modifier = Modifier.size(18.dp)) {
                            val w = size.width
                            val h = size.height
                            val arrowBottom = if (shiftState == ShiftState.CAPS_LOCK) h * 0.72f else h * 0.85f
                            val path = Path().apply {
                                moveTo(w * 0.5f, h * 0.12f)
                                lineTo(w * 0.88f, h * 0.50f)
                                lineTo(w * 0.66f, h * 0.50f)
                                lineTo(w * 0.66f, arrowBottom)
                                lineTo(w * 0.34f, arrowBottom)
                                lineTo(w * 0.34f, h * 0.50f)
                                lineTo(w * 0.12f, h * 0.50f)
                                close()
                            }
                            if (isShiftActive) {
                                drawPath(path = path, color = shiftColor)
                            } else {
                                drawPath(
                                    path = path,
                                    color = shiftColor,
                                    style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round),
                                )
                            }
                            if (shiftState == ShiftState.CAPS_LOCK) {
                                drawLine(
                                    color = shiftColor,
                                    start = Offset(w * 0.30f, h * 0.90f),
                                    end = Offset(w * 0.70f, h * 0.90f),
                                    strokeWidth = 2.0.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                        }
                    }
                }
                KeyAction.Backspace -> {
                    // Crisp pointed geometric backspace outline matching Screenshots 1 & 2
                    Canvas(modifier = Modifier.size(22.dp)) {
                        val w = size.width
                        val h = size.height
                        val outline = Path().apply {
                            moveTo(w * 0.12f, h * 0.50f)
                            lineTo(w * 0.36f, h * 0.22f)
                            lineTo(w * 0.88f, h * 0.22f)
                            lineTo(w * 0.88f, h * 0.78f)
                            lineTo(w * 0.36f, h * 0.78f)
                            close()
                        }
                        val stroke = Stroke(width = 1.7.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round)
                        drawPath(path = outline, color = legendColor, style = stroke)
                        // Inner crisp X
                        val xLeft = w * 0.48f
                        val xRight = w * 0.72f
                        val yTop = h * 0.38f
                        val yBot = h * 0.62f
                        drawLine(legendColor, Offset(xLeft, yTop), Offset(xRight, yBot), strokeWidth = 1.7.dp.toPx(), cap = StrokeCap.Round)
                        drawLine(legendColor, Offset(xRight, yTop), Offset(xLeft, yBot), strokeWidth = 1.7.dp.toPx(), cap = StrokeCap.Round)
                    }
                }
                KeyAction.OpenEmoji -> {
                    Icon(
                        imageVector = Icons.Outlined.SentimentSatisfied,
                        contentDescription = null,
                        tint = legendColor,
                        modifier = Modifier.size(21.dp),
                    )
                }
                KeyAction.Globe -> {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = null,
                        tint = legendColor,
                        modifier = Modifier.size(19.dp),
                    )
                }
                KeyAction.Space -> {
                    // Reference screenshot shows a serene blank chrome-rimmed ivory bar; show subtle badge only for non-English layouts
                    if (languageLayout != KeyboardLanguageLayout.EN_QWERTY) {
                        Text(
                            text = languageLayout.spaceLabel,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            letterSpacing = 1.4.sp,
                            color = theme.spaceEmbossColor,
                            maxLines = 1,
                        )
                    }
                }
                KeyAction.Enter -> {
                    when (enterAction) {
                        ImeEnterAction.NEWLINE -> {
                            // Crisp thin carriage-return arrow (↵) matching Screenshot 1
                            Canvas(modifier = Modifier.size(20.dp)) {
                                val w = size.width
                                val h = size.height
                                val returnPath = Path().apply {
                                    moveTo(w * 0.80f, h * 0.22f)
                                    lineTo(w * 0.80f, h * 0.64f)
                                    lineTo(w * 0.18f, h * 0.64f)
                                }
                                drawPath(
                                    path = returnPath,
                                    color = legendColor,
                                    style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Round, cap = StrokeCap.Round),
                                )
                                drawLine(legendColor, Offset(w * 0.34f, h * 0.48f), Offset(w * 0.18f, h * 0.64f), 1.6.dp.toPx(), cap = StrokeCap.Round)
                                drawLine(legendColor, Offset(w * 0.34f, h * 0.80f), Offset(w * 0.18f, h * 0.64f), 1.6.dp.toPx(), cap = StrokeCap.Round)
                            }
                        }
                        ImeEnterAction.SEARCH -> Icon(Icons.Rounded.Search, null, tint = legendColor, modifier = Modifier.size(19.dp))
                        ImeEnterAction.DONE -> Icon(Icons.Rounded.Check, null, tint = legendColor, modifier = Modifier.size(19.dp))
                        ImeEnterAction.SEND -> Icon(Icons.AutoMirrored.Rounded.Send, null, tint = legendColor, modifier = Modifier.size(18.dp))
                        ImeEnterAction.GO, ImeEnterAction.NEXT -> Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = legendColor, modifier = Modifier.size(18.dp))
                    }
                }
                is KeyAction.SwitchLayer -> {
                    Text(
                        text = key.label,
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        letterSpacing = 0.2.sp,
                        color = legendColor,
                        maxLines = 1,
                    )
                }
                is KeyAction.Text -> {
                    if (key.subLabel != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = key.label,
                                fontFamily = PlayfairDisplayFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 23.sp,
                                lineHeight = 23.sp,
                                color = legendColor,
                                maxLines = 1,
                            )
                            Text(
                                text = key.subLabel,
                                fontFamily = PlayfairDisplayFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 8.5.sp,
                                letterSpacing = 0.8.sp,
                                color = legendColor.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                        }
                    } else {
                        val displayGlyph = if (key.isCircular && languageLayout in listOf(
                                KeyboardLanguageLayout.EN_QWERTY,
                                KeyboardLanguageLayout.EN_AZERTY,
                            ) && key.label.length == 1 && key.label[0].isLetter()
                        ) {
                            // Classic vintage typewriter caps engraved on every round chrome keycap
                            key.label.uppercase()
                        } else {
                            key.label
                        }
                        Text(
                            text = displayGlyph,
                            fontFamily = PlayfairDisplayFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = if (isNumpad) 24.sp else if (displayGlyph.length == 1) 18.sp else 13.sp,
                            color = legendColor,
                            maxLines = 1,
                            overflow = TextOverflow.Clip,
                        )
                    }
                }
            }
        }
    }
}

private fun buildKeyboardRows(
    layer: KeyboardLayer,
    shiftState: ShiftState,
    enterAction: ImeEnterAction,
    languageLayout: KeyboardLanguageLayout,
): List<List<KeyboardKeyModel>> {
    val isUpper = shiftState != ShiftState.LOWERCASE
    return when (layer) {
        KeyboardLayer.NUMPAD -> listOf(
            listOf(
                KeyboardKeyModel("np_1", "1", KeyAction.Text("1"), leverEnabled = true),
                KeyboardKeyModel("np_2", "2", KeyAction.Text("2"), subLabel = "ABC", leverEnabled = true),
                KeyboardKeyModel("np_3", "3", KeyAction.Text("3"), subLabel = "DEF", leverEnabled = true),
            ),
            listOf(
                KeyboardKeyModel("np_4", "4", KeyAction.Text("4"), subLabel = "GHI", leverEnabled = true),
                KeyboardKeyModel("np_5", "5", KeyAction.Text("5"), subLabel = "JKL", leverEnabled = true),
                KeyboardKeyModel("np_6", "6", KeyAction.Text("6"), subLabel = "MNO", leverEnabled = true),
            ),
            listOf(
                KeyboardKeyModel("np_7", "7", KeyAction.Text("7"), subLabel = "PQRS", leverEnabled = true),
                KeyboardKeyModel("np_8", "8", KeyAction.Text("8"), subLabel = "TUV", leverEnabled = true),
                KeyboardKeyModel("np_9", "9", KeyAction.Text("9"), subLabel = "WXYZ", leverEnabled = true),
            ),
            listOf(
                KeyboardKeyModel("np_dot", ".", KeyAction.Text("."), leverEnabled = true),
                KeyboardKeyModel("np_0", "0", KeyAction.Text("0"), leverEnabled = true),
                KeyboardKeyModel("np_del", "DEL", KeyAction.Backspace, isCircular = false, leverEnabled = true),
            ),
        )

        KeyboardLayer.LETTERS -> when (languageLayout) {
            KeyboardLanguageLayout.EN_QWERTY -> buildLetterRows(
                row1 = listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                row2 = listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                row3 = listOf("z", "x", "c", "v", "b", "n", "m"),
                isUpper = isUpper,
                enterAction = enterAction,
                idPrefix = "qw",
            )
            KeyboardLanguageLayout.EN_AZERTY -> buildLetterRows(
                row1 = listOf("a", "z", "e", "r", "t", "y", "u", "i", "o", "p"),
                row2 = listOf("q", "s", "d", "f", "g", "h", "j", "k", "l", "m"),
                row3 = listOf("w", "x", "c", "v", "b", "n", "'"),
                isUpper = isUpper,
                enterAction = enterAction,
                idPrefix = "az",
            )
            KeyboardLanguageLayout.HI_TRANSLIT -> buildIndicRows(
                row1 = listOf("अ", "आ", "इ", "ई", "उ", "ऊ", "ए", "ऐ", "ओ", "औ"),
                row2 = listOf("क", "ख", "ग", "घ", "च", "छ", "ज", "झ", "ट", "ठ"),
                row3 = listOf("त", "थ", "द", "ध", "न", "प", "म"),
                row3Secondary = isUpper,
                altRow1 = listOf("ा", "ि", "ी", "ु", "ू", "े", "ै", "ो", "ौ", "ं"),
                altRow2 = listOf("ड", "ढ", "ण", "फ", "ब", "भ", "य", "र", "ल", "व"),
                altRow3 = listOf("श", "ष", "स", "ह", "ज्ञ", "त्र", "्"),
                enterAction = enterAction,
                idPrefix = "hi",
            )
            KeyboardLanguageLayout.OR_TRANSLIT -> buildIndicRows(
                row1 = listOf("ଅ", "ଆ", "ଇ", "ଈ", "ଉ", "ଊ", "ଏ", "ଐ", "ଓ", "ଔ"),
                row2 = listOf("କ", "ଖ", "ଗ", "ଘ", "ଚ", "ଛ", "ଜ", "ଝ", "ଟ", "ଠ"),
                row3 = listOf("ତ", "ଥ", "ଦ", "ଧ", "ନ", "ପ", "ମ"),
                row3Secondary = isUpper,
                altRow1 = listOf("ା", "ି", "ୀ", "ୁ", "ୂ", "େ", "ୈ", "ୋ", "ୌ", "ଂ"),
                altRow2 = listOf("ଡ", "ଢ", "ଣ", "ଫ", "ବ", "ଭ", "ଯ", "ର", "ଲ", "ୱ"),
                altRow3 = listOf("ଶ", "ଷ", "ସ", "ହ", "ଳ", "କ୍ଷ", "୍"),
                enterAction = enterAction,
                idPrefix = "or",
            )
        }

        KeyboardLayer.SYMBOLS_PRIMARY -> listOf(
            listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0").mapIndexed { idx, sym ->
                KeyboardKeyModel(id = "num_$idx", label = sym, action = KeyAction.Text(sym))
            },
            listOf("-", "/", ":", ";", "(", ")", "$", "&", "@", "\"").mapIndexed { idx, sym ->
                KeyboardKeyModel(id = "sym1_$idx", label = sym, action = KeyAction.Text(sym))
            },
            buildList {
                add(KeyboardKeyModel("sym_secondary", "#+=", KeyAction.SwitchLayer(KeyboardLayer.SYMBOLS_SECONDARY), weight = 1.48f, isCircular = false))
                listOf(".", ",", "?", "!", "'", "-").forEachIndexed { idx, sym ->
                    add(KeyboardKeyModel("sym1b_$idx", sym, KeyAction.Text(sym)))
                }
                add(KeyboardKeyModel("backspace", "DEL", KeyAction.Backspace, weight = 1.48f, isCircular = false))
            },
            bottomControlRow("ABC", KeyboardLayer.LETTERS, enterAction),
        )

        KeyboardLayer.SYMBOLS_SECONDARY -> listOf(
            listOf("[", "]", "{", "}", "#", "%", "^", "*", "+", "=").mapIndexed { idx, sym ->
                KeyboardKeyModel(id = "sym2a_$idx", label = sym, action = KeyAction.Text(sym))
            },
            listOf("_", "\\", "|", "~", "<", ">", "€", "£", "¥", "•").mapIndexed { idx, sym ->
                KeyboardKeyModel(id = "sym2b_$idx", label = sym, action = KeyAction.Text(sym))
            },
            buildList {
                add(KeyboardKeyModel("sym_primary", "123", KeyAction.SwitchLayer(KeyboardLayer.SYMBOLS_PRIMARY), weight = 1.48f, isCircular = false))
                listOf(".", ",", "?", "!", "'", "/").forEachIndexed { idx, sym ->
                    add(KeyboardKeyModel("sym2c_$idx", sym, KeyAction.Text(sym)))
                }
                add(KeyboardKeyModel("backspace", "DEL", KeyAction.Backspace, weight = 1.48f, isCircular = false))
            },
            bottomControlRow("ABC", KeyboardLayer.LETTERS, enterAction),
        )
    }
}

private fun buildLetterRows(
    row1: List<String>,
    row2: List<String>,
    row3: List<String>,
    isUpper: Boolean,
    enterAction: ImeEnterAction,
    idPrefix: String,
): List<List<KeyboardKeyModel>> = listOf(
    row1.mapIndexed { idx, ch ->
        val out = if (isUpper) ch.uppercase() else ch
        KeyboardKeyModel("${idPrefix}_r1_$idx", out, KeyAction.Text(out, isLetter = true))
    },
    row2.mapIndexed { idx, ch ->
        val out = if (isUpper) ch.uppercase() else ch
        KeyboardKeyModel("${idPrefix}_r2_$idx", out, KeyAction.Text(out, isLetter = true))
    },
    buildList {
        add(KeyboardKeyModel("shift", "SHIFT", KeyAction.Shift, weight = 1.50f, isCircular = false, leverEnabled = true))
        row3.forEachIndexed { idx, ch ->
            val out = if (isUpper && ch[0].isLetter()) ch.uppercase() else ch
            add(KeyboardKeyModel("${idPrefix}_r3_$idx", out, KeyAction.Text(out, isLetter = ch[0].isLetter())))
        }
        add(KeyboardKeyModel("backspace", "DEL", KeyAction.Backspace, weight = 1.50f, isCircular = false, leverEnabled = true))
    },
    bottomControlRow("123", KeyboardLayer.SYMBOLS_PRIMARY, enterAction),
)

private fun buildIndicRows(
    row1: List<String>,
    row2: List<String>,
    row3: List<String>,
    row3Secondary: Boolean,
    altRow1: List<String>,
    altRow2: List<String>,
    altRow3: List<String>,
    enterAction: ImeEnterAction,
    idPrefix: String,
): List<List<KeyboardKeyModel>> {
    val activeR1 = if (row3Secondary) altRow1 else row1
    val activeR2 = if (row3Secondary) altRow2 else row2
    val activeR3 = if (row3Secondary) altRow3 else row3
    return listOf(
        activeR1.mapIndexed { idx, ch -> KeyboardKeyModel("${idPrefix}_r1_$idx", ch, KeyAction.Text(ch)) },
        activeR2.mapIndexed { idx, ch -> KeyboardKeyModel("${idPrefix}_r2_$idx", ch, KeyAction.Text(ch)) },
        buildList {
            add(KeyboardKeyModel("shift", "SHIFT", KeyAction.Shift, weight = 1.50f, isCircular = false, leverEnabled = true))
            activeR3.forEachIndexed { idx, ch -> add(KeyboardKeyModel("${idPrefix}_r3_$idx", ch, KeyAction.Text(ch))) }
            add(KeyboardKeyModel("backspace", "DEL", KeyAction.Backspace, weight = 1.50f, isCircular = false, leverEnabled = true))
        },
        bottomControlRow("123", KeyboardLayer.SYMBOLS_PRIMARY, enterAction),
    )
}

/**
 * Reference Screenshot 1 bottom key row:
 * [123 pill]  [Emoji circle]  [Long clean ivory Spacebar]  [Long Return ↵ pill]
 */
private fun bottomControlRow(
    layerToggleLabel: String,
    layerToggleTarget: KeyboardLayer,
    enterAction: ImeEnterAction,
): List<KeyboardKeyModel> = listOf(
    KeyboardKeyModel("layer_toggle", layerToggleLabel, KeyAction.SwitchLayer(layerToggleTarget), weight = 1.48f, isCircular = false, leverEnabled = false),
    KeyboardKeyModel("emoji_key", "EMOJI", KeyAction.OpenEmoji, weight = 1.05f, isCircular = true, leverEnabled = false),
    KeyboardKeyModel("space", "SPACE", KeyAction.Space, weight = 5.05f, isCircular = false, leverEnabled = false),
    KeyboardKeyModel("enter", enterAction.label, KeyAction.Enter, weight = 2.42f, isCircular = false, leverEnabled = false),
)
