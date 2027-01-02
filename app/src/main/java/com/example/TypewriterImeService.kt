package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Size
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InlineSuggestionsRequest
import android.view.inputmethod.InlineSuggestionsResponse
import android.view.inputmethod.InputMethodManager
import android.widget.inline.InlinePresentationSpec
import androidx.annotation.RequiresApi
import androidx.autofill.inline.UiVersions
import androidx.autofill.inline.common.ImageViewStyle
import androidx.autofill.inline.common.TextViewStyle
import androidx.autofill.inline.common.ViewStyle
import androidx.autofill.inline.v1.InlineSuggestionUi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

class TypewriterImeService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val serviceViewModelStore = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var preferences: KeyboardPreferences
    private lateinit var hapticManager: HapticManager
    private lateinit var soundEngine: TypewriterSoundEngine
    private lateinit var clipboardRepository: ClipboardRepository
    private lateinit var undoManager: UndoManager
    private lateinit var stickerRepository: StickerRepository
    private lateinit var gifRepository: GifRepository
    private lateinit var translatorRepository: TranslatorRepository

    private var speechRecognizer: SpeechRecognizer? = null
    private var currentEditorInfoRef: EditorInfo? = null

    private val settingsFlow = MutableStateFlow(KeyboardSettings())
    private val inlineSuggestionViewsFlow = MutableStateFlow<List<View>>(emptyList())
    private val voiceListeningFlow = MutableStateFlow(false)
    private val voiceStatusMessageFlow = MutableStateFlow<String?>(null)
    private val statusToastFlow = MutableStateFlow<String?>(null)

    private var activeLayer by mutableStateOf(KeyboardLayer.LETTERS)
    private var shiftState by mutableStateOf(ShiftState.LOWERCASE)
    private var currentEnterAction by mutableStateOf(ImeEnterAction.NEWLINE)
    private var rawImeAction: Int = EditorInfo.IME_ACTION_UNSPECIFIED
    private var activePanel by mutableStateOf(ActivePanel.KEYBOARD)
    private var isShiftSelectActive by mutableStateOf(false)
    private var currentWord by mutableStateOf("")
    private var showShortcutsBar by mutableStateOf(false)
    private var translateInputText by mutableStateOf("")
    private var translateSourceLang by mutableStateOf(TranslateLanguage.ENGLISH)
    private var translateTargetLang by mutableStateOf(TranslateLanguage.HINDI)

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val viewModelStore: ViewModelStore
        get() = serviceViewModelStore

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performAttach()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        preferences = KeyboardPreferences(applicationContext)
        hapticManager = HapticManager(applicationContext)
        soundEngine = TypewriterSoundEngine(applicationContext)
        clipboardRepository = ClipboardRepository(applicationContext, preferences, serviceScope)
        undoManager = UndoManager()
        stickerRepository = StickerRepository(applicationContext)
        gifRepository = OfflineFallbackGifRepository(applicationContext)
        translatorRepository = OfflineTranslatorRepository()

        clipboardRepository.start(emptyList())

        preferences.settingsFlow
            .onEach { updated ->
                settingsFlow.value = updated
                clipboardRepository.mergePinnedFromPreferences(updated.pinnedClipboardItems)
            }
            .launchIn(serviceScope)
    }

    override fun onCreateInputView(): View {
        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val settings by settingsFlow.collectAsState()
                val clipboardItems by clipboardRepository.items.collectAsState()
                val canUndo by undoManager.canUndo.collectAsState()
                val isVoiceListening by voiceListeningFlow.collectAsState()
                val voiceStatus by voiceStatusMessageFlow.collectAsState()
                val toast by statusToastFlow.collectAsState()
                val inlineViews by inlineSuggestionViewsFlow.collectAsState()

                // Auto-dismiss transient toast banner cleanly.
                LaunchedEffect(toast) {
                    if (toast != null) {
                        delay(1800L)
                        statusToastFlow.value = null
                    }
                }

                MyApplicationTheme {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        val handleShortcut: (ToolbarShortcut) -> Unit = { shortcut ->
                            handleShortcutAction(shortcut, settings)
                        }

                        val topBarContent: @androidx.compose.runtime.Composable () -> Unit = {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                val suggestions = WordSuggester.suggest(currentWord)
                                ToolbarUtilityStrip(
                                    settings = settings,
                                    activePanel = activePanel,
                                    canUndo = canUndo,
                                    isVoiceListening = isVoiceListening,
                                    voiceStatusMessage = voiceStatus,
                                    statusToast = toast,
                                    inlineSuggestionViews = inlineViews,
                                    suggestions = suggestions,
                                    showShortcutsBar = showShortcutsBar,
                                    onSuggestionClick = ::commitSuggestion,
                                    onToggleShortcutsBar = {
                                        showShortcutsBar = !showShortcutsBar
                                        hapticManager.performModifierTap(settings.hapticStrength)
                                    },
                                    onToggleDrawer = {
                                        activePanel = if (activePanel == ActivePanel.KEYBOARD) {
                                            ActivePanel.DRAWER
                                        } else {
                                            ActivePanel.KEYBOARD
                                        }
                                        hapticManager.performModifierTap(settings.hapticStrength)
                                    },
                                    onShortcutClick = handleShortcut,
                                    onVoiceClick = ::toggleVoiceTyping,
                                )

                                if (activePanel == ActivePanel.TRANSLATE) {
                                    TranslateBarPanel(
                                        settings = settings,
                                        translatorRepository = translatorRepository,
                                        inputText = translateInputText,
                                        sourceLang = translateSourceLang,
                                        targetLang = translateTargetLang,
                                        onSourceLangChange = { translateSourceLang = it },
                                        onTargetLangChange = { translateTargetLang = it },
                                        onInputTextChange = { translateInputText = it },
                                        onInsertTranslation = { translated ->
                                            commitTextFromPanel(translated)
                                            emitStatusToast("Translated")
                                        },
                                        onPasteFromClipboard = {
                                            val cm = getSystemService(ClipboardManager::class.java)
                                            val clip = cm?.primaryClip?.getItemAt(0)
                                                ?.coerceToText(this@TypewriterImeService)
                                                ?.toString()
                                                ?.trim()
                                                .orEmpty()
                                            if (clip.isNotEmpty()) {
                                                translateInputText = if (translateInputText.isEmpty()) clip else "$translateInputText $clip"
                                            }
                                        },
                                        onClose = {
                                            translateInputText = ""
                                            activePanel = ActivePanel.KEYBOARD
                                        },
                                    )
                                }

                                if (activePanel == ActivePanel.RESIZE) {
                                    ResizeOverlayPanel(
                                        settings = settings,
                                        onHeightPreviewChange = { previewH ->
                                            settingsFlow.value = settingsFlow.value.copy(keyboardHeightDp = previewH)
                                        },
                                        onCommitHeight = { finalH ->
                                            serviceScope.launch { preferences.setKeyboardHeightDp(finalH) }
                                        },
                                        onReset = {
                                            settingsFlow.value = settingsFlow.value.copy(
                                                keyboardHeightDp = KeyboardSettings.DEFAULT_HEIGHT_DP
                                            )
                                            serviceScope.launch {
                                                preferences.setKeyboardHeightDp(KeyboardSettings.DEFAULT_HEIGHT_DP)
                                            }
                                        },
                                        onDone = { activePanel = ActivePanel.KEYBOARD },
                                    )
                                }
                            }
                        }

                        val nonKeyboardPanelContent: (@androidx.compose.runtime.Composable () -> Unit)? =
                            when (activePanel) {
                                ActivePanel.DRAWER -> {
                                    {
                                        FeatureDrawerPanel(
                                            settings = settings,
                                            onShortcutClick = handleShortcut,
                                            onUpdatePinnedShortcuts = { updated ->
                                                serviceScope.launch { preferences.setPinnedShortcuts(updated) }
                                            },
                                        )
                                    }
                                }

                                ActivePanel.THEME_PICKER -> {
                                    {
                                        InlineThemePickerPanel(
                                            settings = settings,
                                            onSelectTheme = { themeId ->
                                                hapticManager.performModifierTap(settings.hapticStrength)
                                                soundEngine.playKeystroke(
                                                    TypewriterSoundType.KEY_CLACK,
                                                    settings.soundPack,
                                                    settings.volume * 0.7f,
                                                )
                                                serviceScope.launch { preferences.setTheme(themeId) }
                                            },
                                            onBack = { activePanel = ActivePanel.DRAWER },
                                        )
                                    }
                                }

                                ActivePanel.CLIPBOARD -> {
                                    {
                                        ClipboardPanel(
                                            settings = settings,
                                            items = clipboardItems,
                                            onPaste = { item ->
                                                commitTextFromPanel(item.text)
                                                activePanel = ActivePanel.KEYBOARD
                                            },
                                            onTogglePin = { item -> clipboardRepository.togglePin(item.id) },
                                            onDelete = { item -> clipboardRepository.deleteItem(item.id) },
                                            onClearUnpinned = { clipboardRepository.clearUnpinned() },
                                            onBack = { activePanel = ActivePanel.KEYBOARD },
                                        )
                                    }
                                }

                                ActivePanel.EMOJI -> {
                                    {
                                        EmojiPanel(
                                            settings = settings,
                                            onEmojiSelected = { emoji ->
                                                commitTextFromPanel(emoji)
                                                val updatedRecents = (listOf(emoji) + settings.recentEmojis)
                                                    .distinct()
                                                    .take(32)
                                                serviceScope.launch { preferences.setRecentEmojis(updatedRecents) }
                                            },
                                            onSkinToneSelected = { tone ->
                                                serviceScope.launch { preferences.setSelectedSkinTone(tone) }
                                            },
                                            onBackspace = { handleKeyAction(KeyAction.Backspace) },
                                            onBack = { activePanel = ActivePanel.KEYBOARD },
                                        )
                                    }
                                }

                                ActivePanel.STICKER -> {
                                    {
                                        StickerPanel(
                                            settings = settings,
                                            stickers = stickerRepository.catalog,
                                            onSelectSticker = { sticker ->
                                                commitSticker(sticker)
                                                activePanel = ActivePanel.KEYBOARD
                                            },
                                            onBack = { activePanel = ActivePanel.DRAWER },
                                        )
                                    }
                                }

                                ActivePanel.GIF -> {
                                    {
                                        GifPanel(
                                            settings = settings,
                                            gifRepository = gifRepository,
                                            onSelectGif = { gif ->
                                                commitGif(gif)
                                                activePanel = ActivePanel.KEYBOARD
                                            },
                                            onBack = { activePanel = ActivePanel.DRAWER },
                                        )
                                    }
                                }

                                ActivePanel.TEXT_EDIT -> {
                                    {
                                        TextEditPanel(
                                            settings = settings,
                                            isSelectActive = isShiftSelectActive,
                                            onToggleSelect = { isShiftSelectActive = !isShiftSelectActive },
                                            onMoveKey = ::performTextEditMove,
                                            onSelectAll = ::performSelectAll,
                                            onCut = ::performCut,
                                            onCopy = ::performCopy,
                                            onPaste = ::performPaste,
                                            onBack = { activePanel = ActivePanel.DRAWER },
                                        )
                                    }
                                }

                                ActivePanel.KEYBOARD, ActivePanel.TRANSLATE, ActivePanel.RESIZE -> null
                            }

                        if (nonKeyboardPanelContent != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(settings.activeTheme.toolbarBg)
                                    .windowInsetsPadding(WindowInsets.navigationBars),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                                        .background(settings.activeTheme.panelSurface),
                                ) {
                                    topBarContent()
                                    nonKeyboardPanelContent()
                                    KeyboardBottomNavRow(
                                        theme = settings.activeTheme,
                                        isVoiceListening = isVoiceListening,
                                        onHideKeyboard = { requestHideSelf(0) },
                                        onGlobeTap = { cycleLanguageLayout() },
                                        onGlobeLongPress = {
                                            getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
                                        },
                                        onVoiceClick = ::toggleVoiceTyping,
                                    )
                                }
                            }
                        } else {
                            when (activePanel) {

                            ActivePanel.KEYBOARD, ActivePanel.TRANSLATE, ActivePanel.RESIZE -> {
                                TypewriterKeyboardUI(
                                    settings = settings,
                                    layer = activeLayer,
                                    shiftState = shiftState,
                                    enterAction = currentEnterAction,
                                    onKeyAction = ::handleKeyAction,
                                    applyNavigationBarInsets = true,
                                    showBottomNavRow = true,
                                    isVoiceListening = isVoiceListening,
                                    onHideKeyboard = { requestHideSelf(0) },
                                    onVoiceClick = ::toggleVoiceTyping,
                                    onGlobeLongPress = {
                                        getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
                                    },
                                    onFlipOneHanded = {
                                        val nextSide = if (settings.oneHandedSide == OneHandedSide.LEFT) {
                                            OneHandedSide.RIGHT
                                        } else {
                                            OneHandedSide.LEFT
                                        }
                                        serviceScope.launch { preferences.setOneHandedSide(nextSide) }
                                    },
                                    onExitOneHanded = {
                                        serviceScope.launch { preferences.setOneHandedSide(OneHandedSide.OFF) }
                                    },
                                    onFloatingDragDelta = { dx, dy ->
                                        val curr = settingsFlow.value
                                        settingsFlow.value = curr.copy(
                                            floatingOffsetXDp = (curr.floatingOffsetXDp + dx).coerceIn(-60f, 60f),
                                            floatingOffsetYDp = (curr.floatingOffsetYDp + dy).coerceIn(-120f, 0f),
                                        )
                                    },
                                    onFloatingDragEnd = {
                                        val curr = settingsFlow.value
                                        serviceScope.launch {
                                            preferences.setFloatingTransform(
                                                offsetXDp = curr.floatingOffsetXDp,
                                                offsetYDp = curr.floatingOffsetYDp,
                                                widthFraction = curr.floatingWidthFraction,
                                            )
                                        }
                                    },
                                    onExitFloating = {
                                        serviceScope.launch { preferences.setFloatingMode(false) }
                                    },
                                    topContent = if (activeLayer == KeyboardLayer.NUMPAD && activePanel == ActivePanel.KEYBOARD) {
                                        ({})
                                    } else {
                                        topBarContent
                                    },
                                )
                            }
                            else -> Unit
                        }
                        }
                    }
                }
            }
        }

        // Attach lifecycle/store/saved-state owners to BOTH the IME window decorView and ComposeView.
        window?.window?.decorView?.let { decorView ->
            decorView.setViewTreeLifecycleOwner(this)
            decorView.setViewTreeViewModelStoreOwner(this)
            decorView.setViewTreeSavedStateRegistryOwner(this)
        }
        composeView.setViewTreeLifecycleOwner(this)
        composeView.setViewTreeViewModelStoreOwner(this)
        composeView.setViewTreeSavedStateRegistryOwner(this)

        return composeView
    }

    private fun handleShortcutAction(shortcut: ToolbarShortcut, settings: KeyboardSettings) {
        hapticManager.performModifierTap(settings.hapticStrength)
        when (shortcut) {
            ToolbarShortcut.CLIPBOARD -> {
                clipboardRepository.captureCurrentPrimaryClip()
                activePanel = if (activePanel == ActivePanel.CLIPBOARD) ActivePanel.KEYBOARD else ActivePanel.CLIPBOARD
            }
            ToolbarShortcut.FLOATING -> {
                serviceScope.launch { preferences.setFloatingMode(!settings.floatingMode) }
                activePanel = ActivePanel.KEYBOARD
            }
            ToolbarShortcut.TRANSLATE -> {
                if (activePanel == ActivePanel.TRANSLATE) {
                    translateInputText = ""
                    activePanel = ActivePanel.KEYBOARD
                } else {
                    val selected = currentInputConnection?.getSelectedText(0)?.toString()?.trim().orEmpty()
                    translateInputText = selected
                    activePanel = ActivePanel.TRANSLATE
                }
            }
            ToolbarShortcut.UNDO -> performUndo()
            ToolbarShortcut.SETTINGS -> openAppSettings()
            ToolbarShortcut.THEME -> activePanel = ActivePanel.THEME_PICKER
            ToolbarShortcut.EMOJI -> activePanel = ActivePanel.EMOJI
            ToolbarShortcut.STICKER -> activePanel = ActivePanel.STICKER
            ToolbarShortcut.GIF -> activePanel = ActivePanel.GIF
            ToolbarShortcut.ONE_HANDED -> {
                val nextSide = if (settings.oneHandedSide == OneHandedSide.OFF) {
                    OneHandedSide.RIGHT
                } else {
                    OneHandedSide.OFF
                }
                serviceScope.launch { preferences.setOneHandedSide(nextSide) }
                activePanel = ActivePanel.KEYBOARD
            }
            ToolbarShortcut.TEXT_EDIT -> activePanel = ActivePanel.TEXT_EDIT
            ToolbarShortcut.SHARE -> openShareApp()
            ToolbarShortcut.RESIZE -> activePanel = ActivePanel.RESIZE
            ToolbarShortcut.NEXT_LANGUAGE -> {
                cycleLanguageLayout()
                activePanel = ActivePanel.KEYBOARD
            }
            ToolbarShortcut.AUTOFILL -> {
                val nextEnabled = !settings.autofillStripEnabled
                serviceScope.launch { preferences.setAutofillStripEnabled(nextEnabled) }
                if (nextEnabled) {
                    emitStatusToast("Inline Autofill enabled")
                } else {
                    openAutofillSettings()
                }
            }
            ToolbarShortcut.FEEDBACK -> openFeedback()
        }
    }

    private fun cycleLanguageLayout() {
        val next = settingsFlow.value.languageLayout.next()
        settingsFlow.value = settingsFlow.value.copy(languageLayout = next)
        serviceScope.launch { preferences.setLanguageLayout(next) }
        emitStatusToast(next.displayName)
    }

    override fun onStartInputView(editorInfo: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(editorInfo, restarting)
        if (lifecycleRegistry.currentState < Lifecycle.State.STARTED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        }
        if (lifecycleRegistry.currentState < Lifecycle.State.RESUMED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        }

        currentEditorInfoRef = editorInfo
        val inputClass = (editorInfo?.inputType ?: 0) and android.text.InputType.TYPE_MASK_CLASS
        activeLayer = if (
            inputClass == android.text.InputType.TYPE_CLASS_NUMBER ||
            inputClass == android.text.InputType.TYPE_CLASS_PHONE
        ) {
            KeyboardLayer.NUMPAD
        } else {
            KeyboardLayer.LETTERS
        }
        activePanel = ActivePanel.KEYBOARD
        isShiftSelectActive = false
        currentWord = ""
        translateInputText = ""
        currentEnterAction = resolveEnterAction(editorInfo)
        rawImeAction = resolveRawImeAction(editorInfo)
        if (shiftState == ShiftState.SHIFT_ONCE) {
            shiftState = ShiftState.LOWERCASE
        }
        undoManager.reset()
        clipboardRepository.captureCurrentPrimaryClip()
        inlineSuggestionViewsFlow.value = emptyList()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        stopVoiceTyping()
        inlineSuggestionViewsFlow.value = emptyList()
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    @SuppressLint("RestrictedApi")
    @RequiresApi(Build.VERSION_CODES.R)
    override fun onCreateInlineSuggestionsRequest(uiExtras: Bundle): InlineSuggestionsRequest? {
        if (!settingsFlow.value.autofillStripEnabled) return null
        val theme = settingsFlow.value.activeTheme
        val density = resources.displayMetrics.density
        val stylesBundle = UiVersions.newStylesBuilder()
            .addStyle(
                InlineSuggestionUi.newStyleBuilder()
                    .setSingleIconChipStyle(
                        ViewStyle.Builder()
                            .setBackgroundColor(theme.toolbarPillBg.toArgb())
                            .setPadding((10 * density).toInt(), 0, (10 * density).toInt(), 0)
                            .build()
                    )
                    .setChipStyle(
                        ViewStyle.Builder()
                            .setBackgroundColor(theme.toolbarPillBg.toArgb())
                            .setPadding((12 * density).toInt(), 0, (12 * density).toInt(), 0)
                            .build()
                    )
                    .setTitleStyle(
                        TextViewStyle.Builder()
                            .setTextColor(theme.toolbarIcon.toArgb())
                            .setTextSize(13f)
                            .build()
                    )
                    .setSubtitleStyle(
                        TextViewStyle.Builder()
                            .setTextColor(theme.toolbarIcon.copy(alpha = 0.7f).toArgb())
                            .setTextSize(11f)
                            .build()
                    )
                    .setStartIconStyle(
                        ImageViewStyle.Builder()
                            .setTintList(android.content.res.ColorStateList.valueOf(theme.toolbarIcon.toArgb()))
                            .build()
                    )
                    .build()
            )
            .build()

        val spec = InlinePresentationSpec.Builder(
            Size((48 * density).toInt(), (36 * density).toInt()),
            Size((240 * density).toInt(), (44 * density).toInt()),
        )
            .setStyle(stylesBundle)
            .build()

        return InlineSuggestionsRequest.Builder(listOf(spec))
            .setMaxSuggestionCount(5)
            .build()
    }

    @RequiresApi(Build.VERSION_CODES.R)
    override fun onInlineSuggestionsResponse(response: InlineSuggestionsResponse): Boolean {
        val suggestions = response.inlineSuggestions
        if (suggestions.isEmpty()) {
            inlineSuggestionViewsFlow.value = emptyList()
            return false
        }

        val inflatedViews = mutableListOf<View>()
        val mainExecutor = ContextCompat.getMainExecutor(this)
        val expected = suggestions.size
        var received = 0
        val targetSize = Size(
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT,
            (36 * resources.displayMetrics.density).toInt(),
        )

        suggestions.forEach { suggestion ->
            suggestion.inflate(this, targetSize, mainExecutor) { view ->
                received++
                if (view != null) inflatedViews.add(view)
                if (received >= expected) {
                    inlineSuggestionViewsFlow.value = inflatedViews.toList()
                }
            }
        }
        return true
    }

    private fun commitSticker(item: StickerItem) {
        val ic = currentInputConnection ?: return
        val editorInfo = currentEditorInfoRef ?: currentInputEditorInfo ?: return
        serviceScope.launch {
            val uri = try {
                stickerRepository.getOrCreateStickerUri(item)
            } catch (_: Throwable) {
                emitStatusToast("Could not prepare sticker")
                return@launch
            }
            val committed = commitImageContent(uri, item.title, "image/png", editorInfo, ic)
            if (!committed) {
                ic.commitText("[${item.caption}] ", 1)
                undoManager.recordCommit("[${item.caption}] ", forceNewEntry = true)
                emitStatusToast("Inserted sticker label")
            }
        }
    }

    private fun commitGif(item: GifItem) {
        val ic = currentInputConnection ?: return
        val editorInfo = currentEditorInfoRef ?: currentInputEditorInfo ?: return
        serviceScope.launch {
            val uri = try {
                gifRepository.getShareableUri(item)
            } catch (_: Throwable) {
                emitStatusToast("Could not prepare card")
                return@launch
            }
            val committed = commitImageContent(uri, item.title, "image/png", editorInfo, ic)
            if (!committed) {
                ic.commitText(item.previewCaption, 1)
                undoManager.recordCommit(item.previewCaption, forceNewEntry = true)
                emitStatusToast("Inserted card caption")
            }
        }
    }

    private fun commitImageContent(
        uri: Uri,
        description: String,
        mimeType: String,
        editorInfo: EditorInfo,
        ic: android.view.inputmethod.InputConnection,
    ): Boolean {
        val acceptedMimeTypes = EditorInfoCompat.getContentMimeTypes(editorInfo)
        val supportsImage = acceptedMimeTypes.any { accepted ->
            accepted == mimeType || accepted == "image/*" || accepted == "*/*"
        }
        if (!supportsImage) return false

        val targetPackage = editorInfo.packageName
        if (!targetPackage.isNullOrBlank()) {
            grantUriPermission(targetPackage, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val info = InputContentInfoCompat(
            uri,
            android.content.ClipDescription(description, arrayOf(mimeType)),
            null,
        )
        return InputConnectionCompat.commitContent(
            ic,
            editorInfo,
            info,
            InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
            null,
        )
    }

    private fun toggleVoiceTyping() {
        if (voiceListeningFlow.value) {
            stopVoiceTyping()
            return
        }

        val hasAudioPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasAudioPermission || !SpeechRecognizer.isRecognitionAvailable(this)) {
            emitStatusToast(
                if (!hasAudioPermission) "Allow mic in Settings" else "Using system voice picker"
            )
            getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
            return
        }

        try {
            speechRecognizer?.destroy()
            val recognizer = SpeechRecognizer.createSpeechRecognizer(this)
            speechRecognizer = recognizer
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    voiceListeningFlow.value = true
                    voiceStatusMessageFlow.value = "Listening…"
                }

                override fun onBeginningOfSpeech() {
                    voiceStatusMessageFlow.value = "Speaking…"
                }

                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    voiceStatusMessageFlow.value = "Processing…"
                }

                override fun onError(error: Int) {
                    currentInputConnection?.finishComposingText()
                    voiceListeningFlow.value = false
                    voiceStatusMessageFlow.value = null
                }

                override fun onResults(results: Bundle?) {
                    val finalText = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    if (finalText.isNotEmpty()) {
                        val toCommit = "$finalText "
                        currentInputConnection?.commitText(toCommit, 1)
                        undoManager.recordCommit(toCommit, forceNewEntry = true)
                    } else {
                        currentInputConnection?.finishComposingText()
                    }
                    voiceListeningFlow.value = false
                    voiceStatusMessageFlow.value = null
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    if (partial.isNotEmpty()) {
                        currentInputConnection?.setComposingText(partial, 1)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
            }
            recognizer.startListening(intent)
        } catch (_: Throwable) {
            voiceListeningFlow.value = false
            voiceStatusMessageFlow.value = null
            getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
        }
    }

    private fun stopVoiceTyping() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.cancel()
            speechRecognizer?.destroy()
        } catch (_: Throwable) {
        }
        speechRecognizer = null
        voiceListeningFlow.value = false
        voiceStatusMessageFlow.value = null
    }

    private fun performTextEditMove(keyCode: Int) {
        val ic = currentInputConnection ?: return
        val meta = if (isShiftSelectActive) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0
        val now = SystemClock.uptimeMillis()
        if (isShiftSelectActive) {
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_SHIFT_LEFT, 0))
        }
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta))
        if (isShiftSelectActive) {
            ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_SHIFT_LEFT, 0))
        }
        hapticManager.performModifierTap(settingsFlow.value.hapticStrength)
    }

    private fun performSelectAll() {
        currentInputConnection?.performContextMenuAction(android.R.id.selectAll)
        hapticManager.performModifierTap(settingsFlow.value.hapticStrength)
    }

    private fun performCopy() {
        currentInputConnection?.performContextMenuAction(android.R.id.copy)
        clipboardRepository.captureCurrentPrimaryClip()
        hapticManager.performModifierTap(settingsFlow.value.hapticStrength)
        emitStatusToast("Copied")
    }

    private fun performCut() {
        val selected = currentInputConnection?.getSelectedText(0)?.toString().orEmpty()
        currentInputConnection?.performContextMenuAction(android.R.id.cut)
        if (selected.isNotEmpty()) undoManager.recordDelete(selected)
        clipboardRepository.captureCurrentPrimaryClip()
        hapticManager.performModifierTap(settingsFlow.value.hapticStrength)
        emitStatusToast("Cut")
    }

    private fun performPaste() {
        val ic = currentInputConnection ?: return
        val cm = getSystemService(ClipboardManager::class.java)
        val clipText = cm?.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()
        if (!clipText.isNullOrEmpty()) {
            val selected = ic.getSelectedText(0)?.toString().orEmpty()
            ic.commitText(clipText, 1)
            if (selected.isNotEmpty()) {
                undoManager.recordReplace(selected, clipText)
            } else {
                undoManager.recordCommit(clipText, forceNewEntry = true)
            }
        } else {
            ic.performContextMenuAction(android.R.id.paste)
        }
        hapticManager.performKeyTap(settingsFlow.value.hapticStrength)
    }

    private fun commitTextFromPanel(text: String) {
        val ic = currentInputConnection ?: return
        val selected = ic.getSelectedText(0)?.toString().orEmpty()
        ic.commitText(text, 1)
        if (selected.isNotEmpty()) {
            undoManager.recordReplace(selected, text)
        } else {
            undoManager.recordCommit(text, forceNewEntry = true)
        }
        soundEngine.playKeystroke(
            TypewriterSoundType.KEY_CLACK,
            settingsFlow.value.soundPack,
            settingsFlow.value.volume * 0.7f,
        )
        hapticManager.performKeyTap(settingsFlow.value.hapticStrength)
    }

    private fun performUndo() {
        val performed = undoManager.undo(currentInputConnection)
        hapticManager.performModifierTap(settingsFlow.value.hapticStrength)
        if (performed) emitStatusToast("Undone")
    }

    private fun openAppSettings() {
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
        )
    }

    private fun openShareApp() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
            putExtra(Intent.EXTRA_TEXT, getString(R.string.share_app_message))
        }
        val chooser = Intent.createChooser(intent, "Share ClackKeys").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(chooser)
        } catch (_: Throwable) {
            emitStatusToast("No share app available")
        }
    }

    private fun openAutofillSettings() {
        val intent = Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE).apply {
            data = Uri.parse("package:$packageName")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(intent)
        } catch (_: Throwable) {
            startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    private fun openFeedback() {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:")
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.feedback_email_subject))
            putExtra(Intent.EXTRA_TEXT, "Device: ${Build.MODEL} (API ${Build.VERSION.SDK_INT})\n\nFeedback:\n")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            startActivity(intent)
        } catch (_: Throwable) {
            openAppSettings()
        }
    }

    private fun emitStatusToast(message: String) {
        statusToastFlow.value = message
    }

    override fun onDestroy() {
        stopVoiceTyping()
        clipboardRepository.stop()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        serviceViewModelStore.clear()
        serviceScope.cancel()
        soundEngine.release()
        super.onDestroy()
    }

    private fun commitSuggestion(rawSuggestion: String) {
        val clean = rawSuggestion.trim().removeSurrounding("\"")
        val ic = currentInputConnection ?: return
        if (currentWord.isNotEmpty()) {
            ic.deleteSurroundingText(currentWord.length, 0)
        }
        val toCommit = "$clean "
        ic.commitText(toCommit, 1)
        undoManager.recordCommit(toCommit, forceNewEntry = true)
        currentWord = ""
        soundEngine.playKeystroke(
            TypewriterSoundType.KEY_CLACK,
            settingsFlow.value.soundPack,
            settingsFlow.value.volume * 0.7f,
        )
        hapticManager.performKeyTap(settingsFlow.value.hapticStrength)
    }

    private fun refreshCurrentWordFromEditor() {
        val before = currentInputConnection?.getTextBeforeCursor(32, 0)?.toString().orEmpty()
        currentWord = before.takeLastWhile { it.isLetterOrDigit() || it == '\'' || it == '-' }
    }

    private fun handleKeyAction(action: KeyAction) {
        val currentSettings = settingsFlow.value
        val ic = currentInputConnection

        val isTranslating = activePanel == ActivePanel.TRANSLATE

        when (action) {
            is KeyAction.Text -> {
                soundEngine.playKeystroke(
                    TypewriterSoundType.KEY_CLACK,
                    currentSettings.soundPack,
                    currentSettings.volume,
                )
                hapticManager.performKeyTap(currentSettings.hapticStrength)
                if (isTranslating) {
                    translateInputText += action.value
                } else {
                    val selected = ic?.getSelectedText(0)?.toString().orEmpty()
                    ic?.commitText(action.value, 1)
                    if (selected.isNotEmpty()) {
                        undoManager.recordReplace(selected, action.value)
                    } else {
                        undoManager.recordCommit(action.value)
                    }
                    if (action.value.length == 1 && (action.value[0].isLetterOrDigit() || action.value[0] == '\'')) {
                        currentWord += action.value
                    } else {
                        currentWord = ""
                    }
                }
                if (action.isLetter && shiftState == ShiftState.SHIFT_ONCE) {
                    shiftState = ShiftState.LOWERCASE
                }
            }

            KeyAction.OpenEmoji -> {
                soundEngine.playKeystroke(
                    TypewriterSoundType.BACKSPACE_TICK,
                    currentSettings.soundPack,
                    currentSettings.volume * 0.75f,
                )
                hapticManager.performModifierTap(currentSettings.hapticStrength)
                activePanel = ActivePanel.EMOJI
            }

            KeyAction.Space -> {
                soundEngine.playKeystroke(
                    TypewriterSoundType.SPACE_CLUNK,
                    currentSettings.soundPack,
                    currentSettings.volume,
                )
                hapticManager.performKeyTap(currentSettings.hapticStrength)
                if (isTranslating) {
                    translateInputText += " "
                } else {
                    ic?.commitText(" ", 1)
                    undoManager.recordCommit(" ", forceNewEntry = true)
                    currentWord = ""
                }
            }

            KeyAction.Backspace -> {
                soundEngine.playKeystroke(
                    type = TypewriterSoundType.BACKSPACE_TICK,
                    soundPack = currentSettings.soundPack,
                    volume = currentSettings.volume,
                )
                hapticManager.performModifierTap(currentSettings.hapticStrength)
                if (isTranslating) {
                    if (translateInputText.isNotEmpty()) {
                        val cpCount = translateInputText.codePointCount(0, translateInputText.length)
                        val endIdx = translateInputText.offsetByCodePoints(0, cpCount - 1)
                        translateInputText = translateInputText.substring(0, endIdx)
                    }
                } else {
                    val selected = ic?.getSelectedText(0)?.toString()
                    if (!selected.isNullOrEmpty()) {
                        ic.commitText("", 1)
                        undoManager.recordDelete(selected)
                        currentWord = ""
                    } else {
                        val before = ic?.getTextBeforeCursor(1, 0)?.toString().orEmpty()
                        ic?.deleteSurroundingTextInCodePoints(1, 0)
                        if (before.isNotEmpty()) undoManager.recordDelete(before)
                        refreshCurrentWordFromEditor()
                    }
                }
            }

            KeyAction.Shift -> {
                soundEngine.playKeystroke(
                    TypewriterSoundType.BACKSPACE_TICK,
                    currentSettings.soundPack,
                    currentSettings.volume * 0.85f,
                )
                hapticManager.performModifierTap(currentSettings.hapticStrength)
                val promoteCaps = ShiftDoubleTapSignal.pendingCapsLockToggle
                ShiftDoubleTapSignal.pendingCapsLockToggle = false
                shiftState = if (promoteCaps) {
                    if (shiftState == ShiftState.CAPS_LOCK) ShiftState.LOWERCASE else ShiftState.CAPS_LOCK
                } else {
                    when (shiftState) {
                        ShiftState.LOWERCASE -> ShiftState.SHIFT_ONCE
                        ShiftState.SHIFT_ONCE -> ShiftState.LOWERCASE
                        ShiftState.CAPS_LOCK -> ShiftState.LOWERCASE
                    }
                }
            }

            is KeyAction.SwitchLayer -> {
                soundEngine.playKeystroke(
                    TypewriterSoundType.BACKSPACE_TICK,
                    currentSettings.soundPack,
                    currentSettings.volume * 0.8f,
                )
                hapticManager.performModifierTap(currentSettings.hapticStrength)
                activeLayer = action.target
            }

            KeyAction.Globe -> {
                soundEngine.playKeystroke(
                    TypewriterSoundType.BACKSPACE_TICK,
                    currentSettings.soundPack,
                    currentSettings.volume * 0.7f,
                )
                hapticManager.performModifierTap(currentSettings.hapticStrength)
                getSystemService(InputMethodManager::class.java)?.showInputMethodPicker()
            }

            KeyAction.Enter -> {
                soundEngine.playKeystroke(
                    TypewriterSoundType.CARRIAGE_RETURN_BELL,
                    currentSettings.soundPack,
                    currentSettings.volume,
                )
                hapticManager.performCarriageReturn(currentSettings.hapticStrength)
                if (isTranslating && translateInputText.isNotBlank()) {
                    val source = translateInputText.trim()
                    val srcLang = translateSourceLang
                    val dstLang = translateTargetLang
                    translateInputText = ""
                    activePanel = ActivePanel.KEYBOARD
                    serviceScope.launch {
                        val res = translatorRepository.translate(source, srcLang, dstLang)
                        commitTextFromPanel(res.translatedText.ifBlank { source })
                        emitStatusToast("Translated")
                    }
                } else if (currentEnterAction == ImeEnterAction.NEWLINE || rawImeAction == EditorInfo.IME_ACTION_NONE) {
                    ic?.commitText("\n", 1)
                    undoManager.recordCommit("\n", forceNewEntry = true)
                } else {
                    val handled = ic?.performEditorAction(rawImeAction) ?: false
                    if (!handled) {
                        ic?.commitText("\n", 1)
                        undoManager.recordCommit("\n", forceNewEntry = true)
                    }
                }
            }
        }
    }

    private fun resolveRawImeAction(editorInfo: EditorInfo?): Int {
        if (editorInfo == null) return EditorInfo.IME_ACTION_NONE
        if ((editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) {
            return EditorInfo.IME_ACTION_NONE
        }
        return editorInfo.imeOptions and EditorInfo.IME_MASK_ACTION
    }

    private fun resolveEnterAction(editorInfo: EditorInfo?): ImeEnterAction {
        return when (resolveRawImeAction(editorInfo)) {
            EditorInfo.IME_ACTION_SEARCH -> ImeEnterAction.SEARCH
            EditorInfo.IME_ACTION_DONE -> ImeEnterAction.DONE
            EditorInfo.IME_ACTION_SEND -> ImeEnterAction.SEND
            EditorInfo.IME_ACTION_GO -> ImeEnterAction.GO
            EditorInfo.IME_ACTION_NEXT -> ImeEnterAction.NEXT
            else -> ImeEnterAction.NEWLINE
        }
    }
}
