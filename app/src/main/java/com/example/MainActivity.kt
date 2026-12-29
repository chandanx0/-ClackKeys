package com.example

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.theme.CourierPrimeFontFamily
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.PlayfairDisplayFontFamily
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var preferences: KeyboardPreferences
    private lateinit var hapticManager: HapticManager
    private lateinit var soundEngine: TypewriterSoundEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        preferences = KeyboardPreferences(applicationContext)
        hapticManager = HapticManager(applicationContext)
        soundEngine = TypewriterSoundEngine(applicationContext)

        setContent {
            MyApplicationTheme {
                val settings by preferences.settingsFlow.collectAsStateWithLifecycle(
                    initialValue = KeyboardSettings()
                )
                ClackKeysCompanionScreen(
                    settings = settings,
                    preferences = preferences,
                    hapticManager = hapticManager,
                    soundEngine = soundEngine,
                )
            }
        }
    }

    override fun onDestroy() {
        soundEngine.release()
        super.onDestroy()
    }
}

private data class ImeStatus(
    val isEnabled: Boolean,
    val isSelected: Boolean,
)

private fun readImeStatus(context: Context): ImeStatus {
    val imm = context.getSystemService(InputMethodManager::class.java)
    val expectedComponent = ComponentName(context, TypewriterImeService::class.java)
    val enabled = imm?.enabledInputMethodList?.any {
        it.packageName == context.packageName && it.serviceName == TypewriterImeService::class.java.name
    } ?: false

    val defaultImeId = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.DEFAULT_INPUT_METHOD,
    )
    val selected = defaultImeId != null && (
        defaultImeId == expectedComponent.flattenToShortString() ||
            defaultImeId == expectedComponent.flattenToString()
        )
    return ImeStatus(isEnabled = enabled, isSelected = selected)
}

@Composable
private fun ClackKeysCompanionScreen(
    settings: KeyboardSettings,
    preferences: KeyboardPreferences,
    hapticManager: HapticManager,
    soundEngine: TypewriterSoundEngine,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val clipboardRepository = remember { ClipboardRepository(context, preferences, scope) }
    val stickerRepository = remember { StickerRepository(context) }
    val gifRepository = remember { OfflineFallbackGifRepository(context) }
    val translatorRepository = remember { OfflineTranslatorRepository() }
    val previewUndo = remember { UndoManager() }

    DisposableEffect(Unit) {
        clipboardRepository.start(settings.pinnedClipboardItems)
        onDispose { clipboardRepository.stop() }
    }

    val previewClips by clipboardRepository.items.collectAsState()
    val canPreviewUndo by previewUndo.canUndo.collectAsState()

    var imeStatus by remember { mutableStateOf(readImeStatus(context)) }
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        micGranted = granted
    }

    var playgroundText by rememberSaveable { mutableStateOf("") }
    var autofillEmail by rememberSaveable { mutableStateOf("") }
    var autofillPassword by rememberSaveable { mutableStateOf("") }

    var showInteractivePad by rememberSaveable { mutableStateOf(true) }
    var previewLayer by remember { mutableStateOf(KeyboardLayer.LETTERS) }
    var previewShift by remember { mutableStateOf(ShiftState.LOWERCASE) }
    var previewPanel by remember { mutableStateOf(ActivePanel.KEYBOARD) }
    var previewToast by remember { mutableStateOf<String?>(null) }
    var previewShowShortcuts by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                imeStatus = readImeStatus(context)
                micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val handlePreviewAction: (KeyAction) -> Unit = { action ->
        when (action) {
            is KeyAction.Text -> {
                soundEngine.playKeystroke(TypewriterSoundType.KEY_CLACK, settings.soundPack, settings.volume)
                hapticManager.performKeyTap(settings.hapticStrength)
                playgroundText += action.value
                previewUndo.recordCommit(action.value)
                if (action.isLetter && previewShift == ShiftState.SHIFT_ONCE) {
                    previewShift = ShiftState.LOWERCASE
                }
            }
            KeyAction.Space -> {
                soundEngine.playKeystroke(TypewriterSoundType.SPACE_CLUNK, settings.soundPack, settings.volume)
                hapticManager.performKeyTap(settings.hapticStrength)
                playgroundText += " "
                previewUndo.recordCommit(" ", forceNewEntry = true)
            }
            KeyAction.Backspace -> {
                soundEngine.playKeystroke(TypewriterSoundType.BACKSPACE_TICK, settings.soundPack, settings.volume)
                hapticManager.performModifierTap(settings.hapticStrength)
                if (playgroundText.isNotEmpty()) {
                    previewUndo.recordDelete(playgroundText.takeLast(1))
                    playgroundText = playgroundText.dropLast(1)
                }
            }
            KeyAction.Shift -> {
                soundEngine.playKeystroke(TypewriterSoundType.BACKSPACE_TICK, settings.soundPack, settings.volume * 0.85f)
                hapticManager.performModifierTap(settings.hapticStrength)
                val promoteCaps = ShiftDoubleTapSignal.pendingCapsLockToggle
                ShiftDoubleTapSignal.pendingCapsLockToggle = false
                previewShift = if (promoteCaps) {
                    if (previewShift == ShiftState.CAPS_LOCK) ShiftState.LOWERCASE else ShiftState.CAPS_LOCK
                } else {
                    when (previewShift) {
                        ShiftState.LOWERCASE -> ShiftState.SHIFT_ONCE
                        ShiftState.SHIFT_ONCE -> ShiftState.LOWERCASE
                        ShiftState.CAPS_LOCK -> ShiftState.LOWERCASE
                    }
                }
            }
            is KeyAction.SwitchLayer -> {
                soundEngine.playKeystroke(TypewriterSoundType.BACKSPACE_TICK, settings.soundPack, settings.volume * 0.8f)
                hapticManager.performModifierTap(settings.hapticStrength)
                previewLayer = action.target
            }
            KeyAction.OpenEmoji -> {
                soundEngine.playKeystroke(TypewriterSoundType.BACKSPACE_TICK, settings.soundPack, settings.volume * 0.75f)
                hapticManager.performModifierTap(settings.hapticStrength)
                previewPanel = ActivePanel.EMOJI
            }
            KeyAction.Globe -> {
                soundEngine.playKeystroke(TypewriterSoundType.BACKSPACE_TICK, settings.soundPack, settings.volume * 0.7f)
                hapticManager.performModifierTap(settings.hapticStrength)
                scope.launch { preferences.setLanguageLayout(settings.languageLayout.next()) }
            }
            KeyAction.Enter -> {
                soundEngine.playKeystroke(TypewriterSoundType.CARRIAGE_RETURN_BELL, settings.soundPack, settings.volume)
                hapticManager.performCarriageReturn(settings.hapticStrength)
                playgroundText += "\n"
            }
        }
    }

    val handlePreviewShortcut: (ToolbarShortcut) -> Unit = { shortcut ->
        hapticManager.performModifierTap(settings.hapticStrength)
        when (shortcut) {
            ToolbarShortcut.CLIPBOARD -> {
                clipboardRepository.captureCurrentPrimaryClip()
                previewPanel = if (previewPanel == ActivePanel.CLIPBOARD) ActivePanel.KEYBOARD else ActivePanel.CLIPBOARD
            }
            ToolbarShortcut.FLOATING -> {
                scope.launch { preferences.setFloatingMode(!settings.floatingMode) }
                previewPanel = ActivePanel.KEYBOARD
            }
            ToolbarShortcut.TRANSLATE -> {
                previewPanel = if (previewPanel == ActivePanel.TRANSLATE) ActivePanel.KEYBOARD else ActivePanel.TRANSLATE
            }
            ToolbarShortcut.UNDO -> {
                if (playgroundText.isNotEmpty()) {
                    playgroundText = playgroundText.dropLast(1)
                    previewToast = "Undone"
                }
            }
            ToolbarShortcut.SETTINGS -> previewToast = "Already in ClackKeys Settings"
            ToolbarShortcut.THEME -> previewPanel = ActivePanel.THEME_PICKER
            ToolbarShortcut.EMOJI -> previewPanel = ActivePanel.EMOJI
            ToolbarShortcut.STICKER -> previewPanel = ActivePanel.STICKER
            ToolbarShortcut.GIF -> previewPanel = ActivePanel.GIF
            ToolbarShortcut.ONE_HANDED -> {
                val next = if (settings.oneHandedSide == OneHandedSide.OFF) OneHandedSide.RIGHT else OneHandedSide.OFF
                scope.launch { preferences.setOneHandedSide(next) }
                previewPanel = ActivePanel.KEYBOARD
            }
            ToolbarShortcut.TEXT_EDIT -> previewPanel = ActivePanel.TEXT_EDIT
            ToolbarShortcut.RESIZE -> previewPanel = ActivePanel.RESIZE
            ToolbarShortcut.NEXT_LANGUAGE -> {
                scope.launch { preferences.setLanguageLayout(settings.languageLayout.next()) }
                previewPanel = ActivePanel.KEYBOARD
            }
            ToolbarShortcut.AUTOFILL -> {
                scope.launch { preferences.setAutofillStripEnabled(!settings.autofillStripEnabled) }
            }
            ToolbarShortcut.SHARE -> {
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, context.getString(R.string.share_app_message))
                }
                context.startActivity(Intent.createChooser(share, "Share ClackKeys"))
            }
            ToolbarShortcut.FEEDBACK -> {
                previewToast = "Feedback ready inside IME drawer"
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StudioHeader(activeTheme = settings.activeTheme)

                // Live Test Playground + Autofill Test Fields
                TestPlaygroundCard(
                    text = playgroundText,
                    onTextChange = { playgroundText = it },
                    autofillEmail = autofillEmail,
                    onEmailChange = { autofillEmail = it },
                    autofillPassword = autofillPassword,
                    onPasswordChange = { autofillPassword = it },
                    activeTheme = settings.activeTheme,
                    showInteractivePad = showInteractivePad,
                    onToggleInteractivePad = { showInteractivePad = !showInteractivePad },
                )

                // Live Interactive In-App Mechanical Keyboard + Full Toolbar & Numpad Preview
                AnimatedVisibility(
                    visible = showInteractivePad,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Quick QWERTY / Numpad view switcher matching both reference screenshots
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                selected = previewLayer != KeyboardLayer.NUMPAD,
                                onClick = {
                                    previewLayer = KeyboardLayer.LETTERS
                                    previewPanel = ActivePanel.KEYBOARD
                                },
                                label = { Text("QWERTY") },
                                modifier = Modifier.testTag("preview_qwerty_chip"),
                            )
                            FilterChip(
                                selected = previewLayer == KeyboardLayer.NUMPAD,
                                onClick = {
                                    previewLayer = KeyboardLayer.NUMPAD
                                    previewPanel = ActivePanel.KEYBOARD
                                },
                                label = { Text("Numpad 123") },
                                modifier = Modifier.testTag("preview_numpad_chip"),
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shadowElevation = 6.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                val currentWord = remember(playgroundText) {
                                    playgroundText.takeLastWhile { it.isLetterOrDigit() || it == '\'' || it == '-' }
                                }
                                val previewSuggestions = remember(currentWord) {
                                    WordSuggester.suggest(currentWord)
                                }
                                val topStrip: @Composable () -> Unit = {
                                    Column {
                                        ToolbarUtilityStrip(
                                            settings = settings,
                                            activePanel = previewPanel,
                                            canUndo = canPreviewUndo || playgroundText.isNotEmpty(),
                                            isVoiceListening = false,
                                            voiceStatusMessage = null,
                                            statusToast = previewToast,
                                            inlineSuggestionViews = emptyList(),
                                            suggestions = previewSuggestions,
                                            showShortcutsBar = previewShowShortcuts,
                                            onSuggestionClick = { raw ->
                                                val word = raw.removeSurrounding("\"")
                                                val base = if (currentWord.isNotEmpty()) {
                                                    playgroundText.dropLast(currentWord.length)
                                                } else {
                                                    playgroundText
                                                }
                                                playgroundText = "$base$word "
                                            },
                                            onToggleShortcutsBar = {
                                                previewShowShortcuts = !previewShowShortcuts
                                            },
                                            onToggleDrawer = {
                                                previewPanel = if (previewPanel == ActivePanel.KEYBOARD) {
                                                    ActivePanel.DRAWER
                                                } else {
                                                    ActivePanel.KEYBOARD
                                                }
                                                previewToast = null
                                            },
                                            onShortcutClick = handlePreviewShortcut,
                                            onVoiceClick = {
                                                if (!micGranted) {
                                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                } else {
                                                    previewToast = "Mic ready for Voice Typing"
                                                }
                                            },
                                        )
                                    if (previewPanel == ActivePanel.TRANSLATE) {
                                        TranslateBarPanel(
                                            settings = settings,
                                            translatorRepository = translatorRepository,
                                            onInsertTranslation = { playgroundText += it },
                                            onClose = { previewPanel = ActivePanel.KEYBOARD },
                                        )
                                    }
                                    if (previewPanel == ActivePanel.RESIZE) {
                                        ResizeOverlayPanel(
                                            settings = settings,
                                            onHeightPreviewChange = { h ->
                                                scope.launch { preferences.setKeyboardHeightDp(h) }
                                            },
                                            onCommitHeight = { h ->
                                                scope.launch { preferences.setKeyboardHeightDp(h) }
                                            },
                                            onReset = {
                                                scope.launch {
                                                    preferences.setKeyboardHeightDp(KeyboardSettings.DEFAULT_HEIGHT_DP)
                                                }
                                            },
                                            onDone = { previewPanel = ActivePanel.KEYBOARD },
                                        )
                                    }
                                }
                            }

                            when (previewPanel) {
                                ActivePanel.DRAWER -> {
                                    topStrip()
                                    FeatureDrawerPanel(
                                        settings = settings,
                                        onShortcutClick = handlePreviewShortcut,
                                        onUpdatePinnedShortcuts = { list ->
                                            scope.launch { preferences.setPinnedShortcuts(list) }
                                        },
                                    )
                                }
                                ActivePanel.THEME_PICKER -> {
                                    topStrip()
                                    InlineThemePickerPanel(
                                        settings = settings,
                                        onSelectTheme = { id -> scope.launch { preferences.setTheme(id) } },
                                        onBack = { previewPanel = ActivePanel.DRAWER },
                                    )
                                }
                                ActivePanel.CLIPBOARD -> {
                                    topStrip()
                                    ClipboardPanel(
                                        settings = settings,
                                        items = previewClips,
                                        onPaste = {
                                            playgroundText += it.text
                                            previewPanel = ActivePanel.KEYBOARD
                                        },
                                        onTogglePin = { clipboardRepository.togglePin(it.id) },
                                        onDelete = { clipboardRepository.deleteItem(it.id) },
                                        onClearUnpinned = { clipboardRepository.clearUnpinned() },
                                        onBack = { previewPanel = ActivePanel.KEYBOARD },
                                    )
                                }
                                ActivePanel.EMOJI -> {
                                    topStrip()
                                    EmojiPanel(
                                        settings = settings,
                                        onEmojiSelected = { emoji ->
                                            playgroundText += emoji
                                            val updated = (listOf(emoji) + settings.recentEmojis).distinct().take(32)
                                            scope.launch { preferences.setRecentEmojis(updated) }
                                        },
                                        onSkinToneSelected = { tone ->
                                            scope.launch { preferences.setSelectedSkinTone(tone) }
                                        },
                                        onBackspace = { handlePreviewAction(KeyAction.Backspace) },
                                        onBack = { previewPanel = ActivePanel.KEYBOARD },
                                    )
                                }
                                ActivePanel.STICKER -> {
                                    topStrip()
                                    StickerPanel(
                                        settings = settings,
                                        stickers = stickerRepository.catalog,
                                        onSelectSticker = {
                                            playgroundText += "[${it.caption}] "
                                            previewPanel = ActivePanel.KEYBOARD
                                        },
                                        onBack = { previewPanel = ActivePanel.DRAWER },
                                    )
                                }
                                ActivePanel.GIF -> {
                                    topStrip()
                                    GifPanel(
                                        settings = settings,
                                        gifRepository = gifRepository,
                                        onSelectGif = {
                                            playgroundText += "${it.previewCaption} "
                                            previewPanel = ActivePanel.KEYBOARD
                                        },
                                        onBack = { previewPanel = ActivePanel.DRAWER },
                                    )
                                }
                                ActivePanel.TEXT_EDIT -> {
                                    topStrip()
                                    TextEditPanel(
                                        settings = settings,
                                        isSelectActive = false,
                                        onToggleSelect = {},
                                        onMoveKey = {},
                                        onSelectAll = {},
                                        onCut = {},
                                        onCopy = {},
                                        onPaste = {},
                                        onBack = { previewPanel = ActivePanel.DRAWER },
                                    )
                                }
                                ActivePanel.KEYBOARD, ActivePanel.TRANSLATE, ActivePanel.RESIZE -> {
                                    TypewriterKeyboardUI(
                                        settings = settings,
                                        layer = previewLayer,
                                        shiftState = previewShift,
                                        enterAction = ImeEnterAction.NEWLINE,
                                        onKeyAction = handlePreviewAction,
                                        applyNavigationBarInsets = false,
                                        showBottomNavRow = true,
                                        onVoiceClick = {
                                            if (!micGranted) {
                                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                            } else {
                                                previewToast = "Mic ready for Voice Typing"
                                            }
                                        },
                                        onFlipOneHanded = {
                                            val next = if (settings.oneHandedSide == OneHandedSide.LEFT) {
                                                OneHandedSide.RIGHT
                                            } else {
                                                OneHandedSide.LEFT
                                            }
                                            scope.launch { preferences.setOneHandedSide(next) }
                                        },
                                        onExitOneHanded = {
                                            scope.launch { preferences.setOneHandedSide(OneHandedSide.OFF) }
                                        },
                                        onExitFloating = {
                                            scope.launch { preferences.setFloatingMode(false) }
                                        },
                                        topContent = if (previewLayer == KeyboardLayer.NUMPAD) ({}) else topStrip,
                                    )
                                }
                            }
                        }
                    }
                    }
                }

                // 2-Step Onboarding Banner
                OnboardingStatusCard(
                    status = imeStatus,
                    onOpenSettings = {
                        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                    },
                    onOpenPicker = {
                        context.getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
                    },
                )

                // Keycap Finish Theme Gallery
                SectionHeader(icon = Icons.Rounded.Keyboard, title = stringResource(R.string.section_themes))
                ThemeSelectorGrid(
                    selectedThemeId = settings.themeId,
                    onSelectTheme = { themeId ->
                        hapticManager.performModifierTap(settings.hapticStrength)
                        soundEngine.playKeystroke(TypewriterSoundType.KEY_CLACK, settings.soundPack, settings.volume * 0.75f)
                        scope.launch { preferences.setTheme(themeId) }
                    },
                )

                // Haptic Feedback Strength Segmented Control
                SectionHeader(icon = Icons.Rounded.Vibration, title = stringResource(R.string.section_haptics))
                HapticStrengthCard(
                    selected = settings.hapticStrength,
                    onSelect = { strength ->
                        hapticManager.performKeyTap(strength)
                        scope.launch { preferences.setHapticStrength(strength) }
                    },
                )

                // Sound Engine Pack Selector + Volume Slider + Bell Tester
                SectionHeader(icon = Icons.AutoMirrored.Rounded.VolumeUp, title = stringResource(R.string.section_sound))
                SoundEngineCard(
                    selectedPack = settings.soundPack,
                    volume = settings.volume,
                    onSelectPack = { pack ->
                        scope.launch { preferences.setSoundPack(pack) }
                        if (pack != SoundPack.SILENT) {
                            soundEngine.playKeystroke(TypewriterSoundType.KEY_CLACK, pack, settings.volume)
                        }
                    },
                    onVolumeChange = { newVolume -> scope.launch { preferences.setVolume(newVolume) } },
                    onTestBell = {
                        val effectivePack = if (settings.soundPack == SoundPack.SILENT) {
                            SoundPack.CLASSIC_TYPEWRITER
                        } else {
                            settings.soundPack
                        }
                        soundEngine.playKeystroke(
                            TypewriterSoundType.CARRIAGE_RETURN_BELL,
                            effectivePack,
                            settings.volume.coerceAtLeast(0.5f),
                        )
                        hapticManager.performCarriageReturn(settings.hapticStrength)
                    },
                )

                // Mechanism, Height Slider, Language Layout & One-Handed Controls
                SectionHeader(icon = Icons.Rounded.Tune, title = stringResource(R.string.section_mechanics))
                MechanismAndLayoutCard(
                    settings = settings,
                    onToggleLevers = { show ->
                        hapticManager.performModifierTap(settings.hapticStrength)
                        scope.launch { preferences.setShowMechanicalLevers(show) }
                    },
                    onHeightChange = { h -> scope.launch { preferences.setKeyboardHeightDp(h) } },
                    onSelectLanguage = { lang -> scope.launch { preferences.setLanguageLayout(lang) } },
                    onSelectOneHanded = { side -> scope.launch { preferences.setOneHandedSide(side) } },
                )

                // Toolbar Shortcut Customizer Card
                SectionHeader(icon = Icons.Rounded.GridView, title = stringResource(R.string.section_toolbar))
                ToolbarCustomizerCard(
                    pinned = settings.pinnedShortcuts,
                    onToggleShortcut = { shortcut ->
                        val current = settings.pinnedShortcuts.toMutableList()
                        if (shortcut in current) {
                            if (current.size > 1) current.remove(shortcut)
                        } else if (current.size < ToolbarShortcut.MAX_PINNED_COUNT) {
                            current.add(shortcut)
                        }
                        scope.launch { preferences.setPinnedShortcuts(current) }
                    },
                )

                // Optional Mic Permission Card for Voice Typing
                VoicePermissionCard(
                    granted = micGranted,
                    onRequestPermission = {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                )

                // Privacy Badge
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.privacy_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun StudioHeader(activeTheme: TypewriterTheme) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "ClackKeys",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Mechanical Keyboard & Toolbar • ${activeTheme.displayName}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        MiniChromeKeycap(theme = activeTheme, legend = "A", size = 46.dp)
    }
}

@Composable
private fun TestPlaygroundCard(
    text: String,
    onTextChange: (String) -> Unit,
    autofillEmail: String,
    onEmailChange: (String) -> Unit,
    autofillPassword: String,
    onPasswordChange: (String) -> Unit,
    activeTheme: TypewriterTheme,
    showInteractivePad: Boolean,
    onToggleInteractivePad: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(activeTheme.previewAccent)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.playground_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (showInteractivePad) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onToggleInteractivePad)
                            .testTag("toggle_interactive_pad"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Keyboard,
                                contentDescription = null,
                                tint = if (showInteractivePad) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (showInteractivePad) "Hide Pad" else "Try Keys",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (showInteractivePad) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                    if (text.isNotEmpty()) {
                        IconButton(
                            onClick = { onTextChange("") },
                            modifier = Modifier.testTag("clear_playground_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = stringResource(R.string.btn_clear_text),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                textStyle = TextStyle(
                    fontFamily = CourierPrimeFontFamily,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                placeholder = {
                    Text(
                        text = stringResource(R.string.playground_placeholder),
                        fontFamily = CourierPrimeFontFamily,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("playground_text_field"),
            )

            // Email & Password fields to test native Android 11+ Inline Autofill chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = autofillEmail,
                    onValueChange = onEmailChange,
                    label = { Text("Email", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentType = ContentType.EmailAddress }
                        .testTag("autofill_email_field"),
                )
                OutlinedTextField(
                    value = autofillPassword,
                    onValueChange = onPasswordChange,
                    label = { Text("Password", fontSize = 11.sp) },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentType = ContentType.Password }
                        .testTag("autofill_password_field"),
                )
            }
        }
    }
}

@Composable
private fun OnboardingStatusCard(
    status: ImeStatus,
    onOpenSettings: () -> Unit,
    onOpenPicker: () -> Unit,
) {
    val allReady = status.isEnabled && status.isSelected
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (allReady) Color(0xFF1F6E54).copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (allReady) Color(0xFFDFF2EB) else Color(0xFFFEF0DC),
                ) {
                    Text(
                        text = if (allReady) "Ready to type" else "2 quick steps",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (allReady) Color(0xFF1F6E54) else Color(0xFF9A5608),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            OnboardingStepRow(
                stepNumber = "1",
                title = stringResource(R.string.onboarding_step_enable),
                completed = status.isEnabled,
                buttonText = stringResource(R.string.btn_open_settings),
                buttonTag = "enable_ime_button",
                onClick = onOpenSettings,
                usePrimaryStyle = !status.isEnabled,
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            OnboardingStepRow(
                stepNumber = "2",
                title = stringResource(R.string.onboarding_step_select),
                completed = status.isSelected,
                buttonText = stringResource(R.string.btn_switch_keyboard),
                buttonTag = "select_ime_button",
                onClick = onOpenPicker,
                usePrimaryStyle = status.isEnabled && !status.isSelected,
            )
        }
    }
}

@Composable
private fun OnboardingStepRow(
    stepNumber: String,
    title: String,
    completed: Boolean,
    buttonText: String,
    buttonTag: String,
    onClick: () -> Unit,
    usePrimaryStyle: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (completed) stringResource(R.string.status_enabled) else stringResource(R.string.status_pending),
                tint = if (completed) Color(0xFF1F6E54) else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(text = "Step $stepNumber • $title", style = MaterialTheme.typography.titleSmall)
                Text(
                    text = if (completed) stringResource(R.string.status_active) else stringResource(R.string.status_pending),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (completed) Color(0xFF1F6E54) else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        if (usePrimaryStyle) {
            Button(
                onClick = onClick,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag(buttonTag),
            ) {
                Text(text = buttonText, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        } else {
            FilledTonalButton(
                onClick = onClick,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.testTag(buttonTag),
            ) {
                Text(text = buttonText, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            }
        }
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 4.dp, start = 2.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
private fun ThemeSelectorGrid(
    selectedThemeId: TypewriterThemeId,
    onSelectTheme: (TypewriterThemeId) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        TypewriterThemes.all.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { theme ->
                    ThemePreviewCard(
                        theme = theme,
                        isSelected = theme.id == selectedThemeId,
                        onClick = { onSelectTheme(theme.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    theme: TypewriterTheme,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val borderColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 4.dp else 1.dp),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("theme_card_${theme.id.storageKey}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .background(Brush.verticalGradient(listOf(theme.chassisTop, theme.chassisBottom))),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .align(Alignment.TopCenter)
                        .background(theme.combSlotBg)
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    MiniChromeKeycap(theme = theme, legend = "Q", size = 34.dp)
                    MiniChromeKeycap(theme = theme, legend = "W", size = 34.dp)
                    Box(
                        modifier = Modifier
                            .size(width = 34.dp, height = 28.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(theme.rimLight, theme.rimDark)))
                            .padding(2.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.verticalGradient(listOf(theme.backspaceTop, theme.backspaceBottom))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 12.dp, height = 2.5.dp)
                                .background(theme.backspaceLegend, CircleShape)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(theme.displayName, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    Text(
                        theme.subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniChromeKeycap(theme: TypewriterTheme, legend: String, size: Dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(theme.rimDark, theme.rimLight, theme.rimMid, theme.rimDark, theme.rimLight)))
            .padding(2.6.dp)
            .border(0.75.dp, Color.Black.copy(alpha = 0.24f), CircleShape)
            .padding(0.5.dp)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(theme.keyFaceTop, theme.keyFaceBottom))),
    ) {
        Text(
            text = legend,
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = (size.value * 0.46f).sp,
            color = theme.keyLegend,
        )
    }
}

@Composable
private fun HapticStrengthCard(selected: HapticStrength, onSelect: (HapticStrength) -> Unit) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                HapticStrength.entries.forEachIndexed { index, strength ->
                    SegmentedButton(
                        selected = strength == selected,
                        onClick = { onSelect(strength) },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = HapticStrength.entries.size),
                        modifier = Modifier.testTag("haptic_option_${strength.storageKey}"),
                    ) {
                        Text(text = strength.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            val detail = when (selected) {
                HapticStrength.OFF -> "No vibration on keystrokes."
                HapticStrength.LIGHT -> "Subtle crisp tap (8 ms) for quiet rapid typing."
                HapticStrength.MEDIUM -> "Balanced mechanical click (14 ms)."
                HapticStrength.HEAVY -> "Firm typewriter thump (22 ms) with double-pulse carriage return."
            }
            Text(text = detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SoundEngineCard(
    selectedPack: SoundPack,
    volume: Float,
    onSelectPack: (SoundPack) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onTestBell: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SoundPack.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { pack ->
                            val isSelected = pack == selectedPack
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background,
                                border = BorderStroke(
                                    if (isSelected) 1.5.dp else 1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onSelectPack(pack) }
                                    .testTag("sound_pack_${pack.storageKey}"),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                    Text(
                                        pack.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        pack.description,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (selectedPack == SoundPack.SILENT || volume <= 0.01f) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.label_volume), style = MaterialTheme.typography.titleSmall)
                }
                Text(
                    "${(volume * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Slider(
                    value = volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                    ),
                    modifier = Modifier.weight(1f).testTag("master_volume_slider"),
                )
                Spacer(modifier = Modifier.width(10.dp))
                FilledTonalButton(
                    onClick = onTestBell,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.testTag("test_bell_button"),
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(stringResource(R.string.btn_test_bell), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun MechanismAndLayoutCard(
    settings: KeyboardSettings,
    onToggleLevers: (Boolean) -> Unit,
    onHeightChange: (Float) -> Unit,
    onSelectLanguage: (KeyboardLanguageLayout) -> Unit,
    onSelectOneHanded: (OneHandedSide) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleLevers(!settings.showMechanicalLevers) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.label_show_levers), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.label_show_levers_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = settings.showMechanicalLevers,
                    onCheckedChange = onToggleLevers,
                    colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.testTag("show_levers_switch"),
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.label_keyboard_height), style = MaterialTheme.typography.titleSmall)
                Text(
                    "${settings.keyboardHeightDp.roundToInt()} dp",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Slider(
                value = settings.keyboardHeightDp,
                onValueChange = onHeightChange,
                valueRange = KeyboardSettings.MIN_HEIGHT_DP..KeyboardSettings.MAX_HEIGHT_DP,
                modifier = Modifier.testTag("keyboard_height_slider"),
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Text("Language Layout", style = MaterialTheme.typography.titleSmall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KeyboardLanguageLayout.entries.forEach { layout ->
                    FilterChip(
                        selected = settings.languageLayout == layout,
                        onClick = { onSelectLanguage(layout) },
                        label = { Text(layout.displayName, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }

            Text("One-Handed Mode", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OneHandedSide.entries.forEach { side ->
                    FilterChip(
                        selected = settings.oneHandedSide == side,
                        onClick = { onSelectOneHanded(side) },
                        label = { Text(side.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ToolbarCustomizerCard(
    pinned: List<ToolbarShortcut>,
    onToggleShortcut: (ToolbarShortcut) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Choose up to ${ToolbarShortcut.MAX_PINNED_COUNT} pinned shortcuts (${pinned.size}/${ToolbarShortcut.MAX_PINNED_COUNT})",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ToolbarShortcut.customizablePool.forEach { shortcut ->
                    val selected = shortcut in pinned
                    FilterChip(
                        selected = selected,
                        onClick = { onToggleShortcut(shortcut) },
                        leadingIcon = {
                            Icon(
                                imageVector = shortcutIcon(shortcut),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        label = { Text(shortcut.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun VoicePermissionCard(
    granted: Boolean,
    onRequestPermission: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = null,
                    tint = if (granted) Color(0xFF1F6E54) else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Voice Typing Microphone", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (granted) "Enabled for on-demand dictation" else "Optional — falls back to system voice IME",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!granted) {
                FilledTonalButton(onClick = onRequestPermission) {
                    Text("Allow")
                }
            }
        }
    }
}
