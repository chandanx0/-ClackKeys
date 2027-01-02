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
import androidx.compose.material.icons.rounded.CloudSync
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import com.example.ui.theme.NeuButtonStyle
import com.example.ui.theme.NeuTheme
import com.example.ui.theme.NeumorphicButton
import com.example.ui.theme.NeumorphicCard
import com.example.ui.theme.NeumorphicIconBadge
import com.example.ui.theme.NeumorphicInsetWell
import com.example.ui.theme.NeumorphicPillChip
import com.example.ui.theme.NeumorphicProgressRing
import com.example.ui.theme.NeumorphicRockerSwitch
import com.example.ui.theme.NeumorphicSlider
import com.example.ui.theme.NeumorphicTextField
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.neumorphicInset
import com.example.ui.theme.neumorphicRaised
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
    var previewTranslateInput by remember { mutableStateOf("") }
    var previewTranslateSource by remember { mutableStateOf(TranslateLanguage.ENGLISH) }
    var previewTranslateTarget by remember { mutableStateOf(TranslateLanguage.HINDI) }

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
                if (previewPanel == ActivePanel.TRANSLATE) {
                    previewTranslateInput += action.value
                } else {
                    playgroundText += action.value
                    previewUndo.recordCommit(action.value)
                }
                if (action.isLetter && previewShift == ShiftState.SHIFT_ONCE) {
                    previewShift = ShiftState.LOWERCASE
                }
            }
            KeyAction.Space -> {
                soundEngine.playKeystroke(TypewriterSoundType.SPACE_CLUNK, settings.soundPack, settings.volume)
                hapticManager.performKeyTap(settings.hapticStrength)
                if (previewPanel == ActivePanel.TRANSLATE) {
                    previewTranslateInput += " "
                } else {
                    playgroundText += " "
                    previewUndo.recordCommit(" ", forceNewEntry = true)
                }
            }
            KeyAction.Backspace -> {
                soundEngine.playKeystroke(TypewriterSoundType.BACKSPACE_TICK, settings.soundPack, settings.volume)
                hapticManager.performModifierTap(settings.hapticStrength)
                if (previewPanel == ActivePanel.TRANSLATE) {
                    if (previewTranslateInput.isNotEmpty()) {
                        previewTranslateInput = previewTranslateInput.dropLast(1)
                    }
                } else if (playgroundText.isNotEmpty()) {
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
                if (previewPanel == ActivePanel.TRANSLATE && previewTranslateInput.isNotBlank()) {
                    val src = previewTranslateInput.trim()
                    previewTranslateInput = ""
                    previewPanel = ActivePanel.KEYBOARD
                    scope.launch {
                        val res = translatorRepository.translate(src, previewTranslateSource, previewTranslateTarget)
                        playgroundText += res.translatedText.ifBlank { src }
                    }
                } else {
                    playgroundText += "\n"
                }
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

    val neu = NeuTheme.colors

    Scaffold(
        containerColor = neu.canvas,
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(neu.canvas)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(20.dp),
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
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Quick QWERTY / Numpad neumorphic switcher
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            NeumorphicPillChip(
                                label = "QWERTY",
                                selected = previewLayer != KeyboardLayer.NUMPAD,
                                onClick = {
                                    previewLayer = KeyboardLayer.LETTERS
                                    previewPanel = ActivePanel.KEYBOARD
                                },
                                useCrimsonAccent = false,
                                modifier = Modifier.testTag("preview_qwerty_chip"),
                            )
                            NeumorphicPillChip(
                                label = "Numpad 123",
                                selected = previewLayer == KeyboardLayer.NUMPAD,
                                onClick = {
                                    previewLayer = KeyboardLayer.NUMPAD
                                    previewPanel = ActivePanel.KEYBOARD
                                },
                                useCrimsonAccent = false,
                                modifier = Modifier.testTag("preview_numpad_chip"),
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .neumorphicRaised(
                                    cornerRadius = 28.dp,
                                    elevation = 7.dp,
                                    blurRadius = 18.dp,
                                )
                                .clip(RoundedCornerShape(28.dp)),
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
                                            inputText = previewTranslateInput,
                                            sourceLang = previewTranslateSource,
                                            targetLang = previewTranslateTarget,
                                            onSourceLangChange = { previewTranslateSource = it },
                                            onTargetLangChange = { previewTranslateTarget = it },
                                            onInputTextChange = { previewTranslateInput = it },
                                            onInsertTranslation = { playgroundText += it },
                                            onClose = {
                                                previewTranslateInput = ""
                                                previewPanel = ActivePanel.KEYBOARD
                                            },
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

                // Optional Cloud Backup & Sync (Preferences Only — Google Sign-In)
                SectionHeader(icon = Icons.Rounded.CloudSync, title = stringResource(R.string.section_cloud_sync))
                CloudSyncSection(
                    localSettings = settings,
                    preferences = preferences,
                )

                // Optional Mic Permission Card for Voice Typing
                VoicePermissionCard(
                    granted = micGranted,
                    onRequestPermission = {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                )

                // Privacy Badge
                NeumorphicInsetWell(
                    cornerRadius = 16.dp,
                    depth = 2.6.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = neu.muted,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.privacy_badge),
                            style = MaterialTheme.typography.labelMedium,
                            color = neu.muted,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun StudioHeader(activeTheme: TypewriterTheme) {
    val neu = NeuTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "ClackKeys",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.6).sp,
                ),
                color = neu.ink,
            )
            Spacer(modifier = Modifier.height(6.dp))
            NeumorphicInsetWell(
                cornerRadius = 12.dp,
                depth = 2.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(activeTheme.previewAccent),
                    )
                    Text(
                        text = activeTheme.displayName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = neu.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        NeumorphicIconBadge(size = 58.dp, cornerRadius = 20.dp) {
            MiniChromeKeycap(theme = activeTheme, legend = "A", size = 42.dp)
        }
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
    val neu = NeuTheme.colors

    NeumorphicCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(activeTheme.previewAccent),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.playground_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = neu.ink,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NeumorphicButton(
                        onClick = onToggleInteractivePad,
                        style = if (showInteractivePad) NeuButtonStyle.INSET_ACTIVE else NeuButtonStyle.RAISED,
                        cornerRadius = 14.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("toggle_interactive_pad"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Keyboard,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (showInteractivePad) "Hide Pad" else "Try Keys",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                    if (text.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = { onTextChange("") },
                            modifier = Modifier.testTag("clear_playground_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Clear,
                                contentDescription = stringResource(R.string.btn_clear_text),
                                tint = neu.muted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            NeumorphicTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = stringResource(R.string.playground_placeholder),
                textStyle = TextStyle(
                    fontFamily = CourierPrimeFontFamily,
                    fontSize = 14.5.sp,
                    lineHeight = 22.sp,
                ),
                minLines = 2,
                maxLines = 4,
                cornerRadius = 16.dp,
                modifier = Modifier.testTag("playground_text_field"),
            )

            // Email & Password fields to test native Android 11+ Inline Autofill chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                NeumorphicTextField(
                    value = autofillEmail,
                    onValueChange = onEmailChange,
                    placeholder = "Email",
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall,
                    leadingIcon = {
                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { contentType = ContentType.EmailAddress }
                        .testTag("autofill_email_field"),
                )
                NeumorphicTextField(
                    value = autofillPassword,
                    onValueChange = onPasswordChange,
                    placeholder = "Password",
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodySmall,
                    leadingIcon = {
                        Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    cornerRadius = 14.dp,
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
    val neu = NeuTheme.colors
    val completedCount = (if (status.isEnabled) 1 else 0) + (if (status.isSelected) 1 else 0)
    val allReady = completedCount == 2

    NeumorphicCard(
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.onboarding_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = neu.ink,
                    )
                    NeumorphicInsetWell(
                        cornerRadius = 12.dp,
                        depth = 2.dp,
                        fillColor = if (allReady) neu.mintSoft else neu.orangeSoft,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    ) {
                        Text(
                            text = if (allReady) "Ready to type • 2/2" else "$completedCount of 2 steps done",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (allReady) neu.mint else neu.orangeBottom,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                NeumorphicProgressRing(
                    completedSteps = completedCount,
                    totalSteps = 2,
                    size = 76.dp,
                )
            }

            NeuDividerLine()

            OnboardingStepRow(
                stepNumber = "1",
                title = stringResource(R.string.onboarding_step_enable),
                completed = status.isEnabled,
                buttonText = stringResource(R.string.btn_open_settings),
                buttonTag = "enable_ime_button",
                onClick = onOpenSettings,
                usePrimaryStyle = !status.isEnabled,
            )

            NeuDividerLine()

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
    val neu = NeuTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            NeumorphicIconBadge(
                size = 34.dp,
                cornerRadius = 11.dp,
                inset = !completed,
                accentTop = if (completed) neu.mintSoft else null,
                accentBottom = if (completed) neu.mintSoft else null,
            ) {
                Icon(
                    imageVector = if (completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (completed) stringResource(R.string.status_enabled) else stringResource(R.string.status_pending),
                    tint = if (completed) neu.mint else neu.muted,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "Step $stepNumber • $title",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = neu.ink,
                )
                Text(
                    text = if (completed) stringResource(R.string.status_active) else stringResource(R.string.status_pending),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (completed) neu.mint else neu.muted,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        NeumorphicButton(
            onClick = onClick,
            style = if (usePrimaryStyle) NeuButtonStyle.PRIMARY_CRIMSON else NeuButtonStyle.RAISED,
            cornerRadius = 13.dp,
            contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp),
            modifier = Modifier.testTag(buttonTag),
        ) {
            Text(text = buttonText, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
private fun NeuDividerLine() {
    val neu = NeuTheme.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(neu.divider.copy(alpha = 0.72f)),
    )
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    val neu = NeuTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 4.dp, start = 2.dp),
    ) {
        NeumorphicIconBadge(size = 34.dp, cornerRadius = 11.dp) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = neu.crimsonTop,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = neu.ink,
        )
    }
}

@Composable
private fun ThemeSelectorGrid(
    selectedThemeId: TypewriterThemeId,
    onSelectTheme: (TypewriterThemeId) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        TypewriterThemes.all.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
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
    val neu = NeuTheme.colors
    Column(
        modifier = modifier
            .neumorphicRaised(
                cornerRadius = 20.dp,
                elevation = if (isSelected) 7.dp else 5.dp,
                blurRadius = if (isSelected) 16.dp else 12.dp,
                accentBorder = if (isSelected) neu.crimsonTop else null,
                accentBorderWidth = if (isSelected) 1.8.dp else 0.dp,
                accentGlow = if (isSelected) neu.crimsonTop.copy(alpha = 0.55f) else null,
            )
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("theme_card_${theme.id.storageKey}"),
    ) {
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
                    .background(theme.combSlotBg),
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
                            .background(theme.backspaceLegend, CircleShape),
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    theme.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = neu.ink,
                    maxLines = 1,
                )
                Text(
                    theme.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = neu.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = neu.crimsonTop,
                    modifier = Modifier.size(18.dp),
                )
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
    val neu = NeuTheme.colors
    NeumorphicCard(
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        // Recessed track with floating active pill (classic Neumorphic segmented control)
        NeumorphicInsetWell(
            cornerRadius = 16.dp,
            depth = 2.8.dp,
            contentPadding = PaddingValues(4.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                HapticStrength.entries.forEach { strength ->
                    val isActive = strength == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .then(
                                if (isActive) {
                                    Modifier.neumorphicRaised(
                                        cornerRadius = 12.dp,
                                        elevation = 3.dp,
                                        blurRadius = 7.dp,
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelect(strength) }
                            .testTag("haptic_option_${strength.storageKey}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strength.label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (isActive) neu.crimsonBottom else neu.muted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        val detail = when (selected) {
            HapticStrength.OFF -> "No vibration on keystrokes."
            HapticStrength.LIGHT -> "Subtle crisp tap (8 ms) for quiet rapid typing."
            HapticStrength.MEDIUM -> "Balanced mechanical click (14 ms)."
            HapticStrength.HEAVY -> "Firm typewriter thump (22 ms) with double-pulse carriage return."
        }
        Text(
            text = detail,
            style = MaterialTheme.typography.bodyMedium,
            color = neu.muted,
        )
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
    val neu = NeuTheme.colors
    NeumorphicCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SoundPack.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { pack ->
                            val isSelected = pack == selectedPack
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (isSelected) {
                                            Modifier.neumorphicInset(
                                                cornerRadius = 15.dp,
                                                depth = 2.8.dp,
                                                fillColor = neu.crimsonSoft.copy(alpha = if (neu.isDark) 0.55f else 0.72f),
                                            )
                                        } else {
                                            Modifier.neumorphicRaised(
                                                cornerRadius = 15.dp,
                                                elevation = 3.5.dp,
                                                blurRadius = 9.dp,
                                            )
                                        }
                                    )
                                    .clip(RoundedCornerShape(15.dp))
                                    .clickable { onSelectPack(pack) }
                                    .testTag("sound_pack_${pack.storageKey}")
                                    .padding(horizontal = 13.dp, vertical = 11.dp),
                            ) {
                                Column {
                                    Text(
                                        pack.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isSelected) neu.crimsonBottom else neu.ink,
                                    )
                                    Text(
                                        pack.description,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = neu.muted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            NeuDividerLine()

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
                        tint = neu.muted,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.label_volume),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = neu.ink,
                    )
                }
                Text(
                    "${(volume * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = neu.crimsonBottom,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NeumorphicSlider(
                    value = volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("master_volume_slider"),
                )
                Spacer(modifier = Modifier.width(12.dp))
                NeumorphicButton(
                    onClick = onTestBell,
                    style = NeuButtonStyle.RAISED,
                    cornerRadius = 14.dp,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("test_bell_button"),
                ) {
                    Icon(
                        Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = neu.orangeBottom,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        stringResource(R.string.btn_test_bell),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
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
    val neu = NeuTheme.colors
    NeumorphicCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleLevers(!settings.showMechanicalLevers) },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.label_show_levers),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = neu.ink,
                    )
                    Text(
                        stringResource(R.string.label_show_levers_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = neu.muted,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                NeumorphicRockerSwitch(
                    checked = settings.showMechanicalLevers,
                    onCheckedChange = onToggleLevers,
                    contentDescriptionLabel = stringResource(R.string.label_show_levers),
                    modifier = Modifier.testTag("show_levers_switch"),
                )
            }

            NeuDividerLine()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.label_keyboard_height),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = neu.ink,
                )
                Text(
                    "${settings.keyboardHeightDp.roundToInt()} dp",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = neu.crimsonBottom,
                )
            }
            NeumorphicSlider(
                value = settings.keyboardHeightDp,
                onValueChange = onHeightChange,
                valueRange = KeyboardSettings.MIN_HEIGHT_DP..KeyboardSettings.MAX_HEIGHT_DP,
                modifier = Modifier.testTag("keyboard_height_slider"),
            )

            NeuDividerLine()

            Text(
                "Language Layout",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = neu.ink,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KeyboardLanguageLayout.entries.forEach { layout ->
                    NeumorphicPillChip(
                        label = layout.displayName,
                        selected = settings.languageLayout == layout,
                        onClick = { onSelectLanguage(layout) },
                        useCrimsonAccent = settings.languageLayout == layout,
                    )
                }
            }

            Text(
                "One-Handed Mode",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = neu.ink,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 2.dp),
            ) {
                OneHandedSide.entries.forEach { side ->
                    NeumorphicPillChip(
                        label = side.name.lowercase().replaceFirstChar { it.uppercase() },
                        selected = settings.oneHandedSide == side,
                        onClick = { onSelectOneHanded(side) },
                        useCrimsonAccent = false,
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
    val neu = NeuTheme.colors
    NeumorphicCard(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = "Choose up to ${ToolbarShortcut.MAX_PINNED_COUNT} pinned shortcuts (${pinned.size}/${ToolbarShortcut.MAX_PINNED_COUNT})",
                style = MaterialTheme.typography.bodyMedium,
                color = neu.muted,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ToolbarShortcut.customizablePool.forEach { shortcut ->
                    val selected = shortcut in pinned
                    NeumorphicPillChip(
                        label = shortcut.label,
                        selected = selected,
                        onClick = { onToggleShortcut(shortcut) },
                        useCrimsonAccent = false,
                        leadingIcon = {
                            Icon(
                                imageVector = shortcutIcon(shortcut),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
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
    val neu = NeuTheme.colors
    NeumorphicCard(
        cornerRadius = 22.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                NeumorphicIconBadge(
                    size = 42.dp,
                    cornerRadius = 14.dp,
                    accentTop = if (granted) neu.mintSoft else null,
                    accentBottom = if (granted) neu.mintSoft else null,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = null,
                        tint = if (granted) neu.mint else neu.crimsonTop,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        "Voice Typing Microphone",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = neu.ink,
                    )
                    Text(
                        text = if (granted) "Enabled for on-demand dictation" else "Optional — falls back to system voice IME",
                        style = MaterialTheme.typography.labelMedium,
                        color = neu.muted,
                    )
                }
            }
            if (!granted) {
                Spacer(modifier = Modifier.width(10.dp))
                NeumorphicButton(
                    onClick = onRequestPermission,
                    style = NeuButtonStyle.PRIMARY_ORANGE,
                    cornerRadius = 13.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text("Allow", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                }
            }
        }
    }
}
