package com.example

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class TypewriterThemeId(val storageKey: String) {
    MINIMAL_CHROME("minimal_chrome"),
    VINTAGE_BRASS("vintage_brass"),
    CLASSIC_NOIR("classic_noir"),
    RETRO_MINT("retro_mint");

    companion object {
        fun fromKey(key: String?): TypewriterThemeId =
            entries.firstOrNull { it.storageKey == key } ?: MINIMAL_CHROME
    }
}

@Immutable
data class TypewriterTheme(
    val id: TypewriterThemeId,
    val displayName: String,
    val subtitle: String,
    val chassisTop: Color,
    val chassisBottom: Color,
    val chassisHairline: Color,
    val chassisBevelHighlight: Color,
    val combSlotBg: Color,
    val combSlotBorder: Color,
    val combNotch: Color,
    val leverHighlight: Color,
    val leverBase: Color,
    val leverShadow: Color,
    val rimLight: Color,
    val rimMid: Color,
    val rimDark: Color,
    val keyFaceTop: Color,
    val keyFaceBottom: Color,
    val keyFacePressed: Color,
    val keyLegend: Color,
    val keyInnerShadow: Color,
    val keyDropShadow: Color,
    val specialKeyFaceTop: Color,
    val specialKeyFaceBottom: Color,
    val specialKeyFacePressed: Color,
    val specialKeyLegend: Color,
    val backspaceTop: Color,
    val backspaceBottom: Color,
    val backspacePressed: Color,
    val backspaceLegend: Color,
    val enterTop: Color,
    val enterBottom: Color,
    val enterPressed: Color,
    val enterLegend: Color,
    val capsLedActive: Color,
    val capsLedInactive: Color,
    val spaceEmbossColor: Color,
    val previewAccent: Color,
    val toolbarBg: Color,
    val toolbarPillBg: Color,
    val toolbarIcon: Color,
    val toolbarAccentPillBg: Color,
    val toolbarAccentIcon: Color,
    val panelSurface: Color,
    val panelBorder: Color,
)

object TypewriterThemes {
    val MinimalChrome = TypewriterTheme(
        id = TypewriterThemeId.MINIMAL_CHROME,
        displayName = "Minimal Chrome",
        subtitle = "Brushed steel & crimson",
        chassisTop = Color(0xFFEAECED),
        chassisBottom = Color(0xFFE4E6E8),
        chassisHairline = Color(0x0D000000),
        chassisBevelHighlight = Color(0xE6FFFFFF),
        combSlotBg = Color(0xFF3E4248),
        combSlotBorder = Color(0xFFD0D4D8),
        combNotch = Color(0xFF0A0B0D),
        leverHighlight = Color(0xFFDDE0E4),
        leverBase = Color(0xFF83878E),
        leverShadow = Color(0xFF42454A),
        rimLight = Color(0xFFFFFFFF),
        rimMid = Color(0xFFAEB2B8),
        rimDark = Color(0xFF686C73),
        keyFaceTop = Color(0xFFFAFAFB),
        keyFaceBottom = Color(0xFFEDEEF0),
        keyFacePressed = Color(0xFFD5D7DB),
        keyLegend = Color(0xFF1F2124),
        keyInnerShadow = Color(0x28000000),
        keyDropShadow = Color(0x55000000),
        specialKeyFaceTop = Color(0xFFF6F7F8),
        specialKeyFaceBottom = Color(0xFFE6E8EA),
        specialKeyFacePressed = Color(0xFFCED0D4),
        specialKeyLegend = Color(0xFF1F2124),
        backspaceTop = Color(0xFFE12647),
        backspaceBottom = Color(0xFFC21635),
        backspacePressed = Color(0xFF961028),
        backspaceLegend = Color(0xFF1D060B),
        enterTop = Color(0xFFF6F7F8),
        enterBottom = Color(0xFFE6E8EA),
        enterPressed = Color(0xFFCED0D4),
        enterLegend = Color(0xFF1F2124),
        capsLedActive = Color(0xFFC81D3B),
        capsLedInactive = Color(0x30000000),
        spaceEmbossColor = Color(0x451F2124),
        previewAccent = Color(0xFFC81D3B),
        toolbarBg = Color(0xFFEAECED),
        toolbarPillBg = Color(0xFFDCDEE1),
        toolbarIcon = Color(0xFF2B2E33),
        toolbarAccentPillBg = Color(0xFFC81D3B),
        toolbarAccentIcon = Color(0xFFFFFFFF),
        panelSurface = Color(0xFFECEEEF),
        panelBorder = Color(0xFFCACDD2),
    )

    val VintageBrass = TypewriterTheme(
        id = TypewriterThemeId.VINTAGE_BRASS,
        displayName = "Vintage Brass",
        subtitle = "Espresso & warm ivory",
        chassisTop = Color(0xFF3A2A20),
        chassisBottom = Color(0xFF241913),
        chassisHairline = Color(0x1AFFE7C2),
        chassisBevelHighlight = Color(0x55E3B96A),
        combSlotBg = Color(0xFF140D09),
        combSlotBorder = Color(0xFF8F6C32),
        combNotch = Color(0xFF0A0604),
        leverHighlight = Color(0xFFF2D48E),
        leverBase = Color(0xFFB48C46),
        leverShadow = Color(0xFF5D441B),
        rimLight = Color(0xFFF4D992),
        rimMid = Color(0xFFC69D4F),
        rimDark = Color(0xFF6B4E1F),
        keyFaceTop = Color(0xFFFAF3E6),
        keyFaceBottom = Color(0xFFEADDC4),
        keyFacePressed = Color(0xFFD5C4A6),
        keyLegend = Color(0xFF2E1E12),
        keyInnerShadow = Color(0x28432A12),
        keyDropShadow = Color(0x70000000),
        specialKeyFaceTop = Color(0xFF4F3B2D),
        specialKeyFaceBottom = Color(0xFF35261C),
        specialKeyFacePressed = Color(0xFF241912),
        specialKeyLegend = Color(0xFFF5E6C8),
        backspaceTop = Color(0xFF932436),
        backspaceBottom = Color(0xFF6D1624),
        backspacePressed = Color(0xFF4F0E18),
        backspaceLegend = Color(0xFFFBF0DA),
        enterTop = Color(0xFFC8A04E),
        enterBottom = Color(0xFF9C762F),
        enterPressed = Color(0xFF7B5B20),
        enterLegend = Color(0xFF24180F),
        capsLedActive = Color(0xFFF5C96B),
        capsLedInactive = Color(0x45F5E6C8),
        spaceEmbossColor = Color(0x70F5E6C8),
        previewAccent = Color(0xFFC69D4F),
        toolbarBg = Color(0xFF2C1F17),
        toolbarPillBg = Color(0xFF463427),
        toolbarIcon = Color(0xFFF5E6C8),
        toolbarAccentPillBg = Color(0xFFC8A04E),
        toolbarAccentIcon = Color(0xFF24180F),
        panelSurface = Color(0xFF33251C),
        panelBorder = Color(0xFF6B4E1F),
    )

    val ClassicNoir = TypewriterTheme(
        id = TypewriterThemeId.CLASSIC_NOIR,
        displayName = "Classic Noir",
        subtitle = "Matte steel & jet black",
        chassisTop = Color(0xFF27292E),
        chassisBottom = Color(0xFF17181B),
        chassisHairline = Color(0x16FFFFFF),
        chassisBevelHighlight = Color(0x40FFFFFF),
        combSlotBg = Color(0xFF0A0B0D),
        combSlotBorder = Color(0xFF565B64),
        combNotch = Color(0xFF040405),
        leverHighlight = Color(0xFFDDE1E7),
        leverBase = Color(0xFF797F88),
        leverShadow = Color(0xFF34383F),
        rimLight = Color(0xFFF2F4F7),
        rimMid = Color(0xFF9FA5AE),
        rimDark = Color(0xFF464A52),
        keyFaceTop = Color(0xFF24262A),
        keyFaceBottom = Color(0xFF121316),
        keyFacePressed = Color(0xFF08090B),
        keyLegend = Color(0xFFF5F6F8),
        keyInnerShadow = Color(0x35000000),
        keyDropShadow = Color(0x80000000),
        specialKeyFaceTop = Color(0xFF33363C),
        specialKeyFaceBottom = Color(0xFF1E2024),
        specialKeyFacePressed = Color(0xFF111316),
        specialKeyLegend = Color(0xFFE7E9ED),
        backspaceTop = Color(0xFFA92335),
        backspaceBottom = Color(0xFF7A1624),
        backspacePressed = Color(0xFF590D18),
        backspaceLegend = Color(0xFFFFFFFF),
        enterTop = Color(0xFF494D56),
        enterBottom = Color(0xFF2F3238),
        enterPressed = Color(0xFF1B1D21),
        enterLegend = Color(0xFFF5F6F8),
        capsLedActive = Color(0xFFFF556F),
        capsLedInactive = Color(0x38FFFFFF),
        spaceEmbossColor = Color(0x55E7E9ED),
        previewAccent = Color(0xFF9E2133),
        toolbarBg = Color(0xFF1B1D20),
        toolbarPillBg = Color(0xFF2C2F36),
        toolbarIcon = Color(0xFFF0F2F5),
        toolbarAccentPillBg = Color(0xFFA92335),
        toolbarAccentIcon = Color(0xFFFFFFFF),
        panelSurface = Color(0xFF212328),
        panelBorder = Color(0xFF444852),
    )

    val RetroMint = TypewriterTheme(
        id = TypewriterThemeId.RETRO_MINT,
        displayName = "1950s Mint",
        subtitle = "Pastel enamel & terracotta",
        chassisTop = Color(0xFFC8E3DA),
        chassisBottom = Color(0xFFA6C9BE),
        chassisHairline = Color(0x16243537),
        chassisBevelHighlight = Color(0xC0FFFFFF),
        combSlotBg = Color(0xFF1D2D2F),
        combSlotBorder = Color(0xFF7B9E96),
        combNotch = Color(0xFF10191B),
        leverHighlight = Color(0xFFF8FBF9),
        leverBase = Color(0xFFB5C4C0),
        leverShadow = Color(0xFF5B6F6D),
        rimLight = Color(0xFFFFFFFF),
        rimMid = Color(0xFFC2CECC),
        rimDark = Color(0xFF6B7D7B),
        keyFaceTop = Color(0xFFFFFCF5),
        keyFaceBottom = Color(0xFFEEE8DC),
        keyFacePressed = Color(0xFFDBD4C5),
        keyLegend = Color(0xFF233538),
        keyInnerShadow = Color(0x1E233538),
        keyDropShadow = Color(0x451D2D2F),
        specialKeyFaceTop = Color(0xFFDAEBE5),
        specialKeyFaceBottom = Color(0xFFBBD2CA),
        specialKeyFacePressed = Color(0xFF9FBAB1),
        specialKeyLegend = Color(0xFF1F3134),
        backspaceTop = Color(0xFFD66446),
        backspaceBottom = Color(0xFFB3492F),
        backspacePressed = Color(0xFF8C3621),
        backspaceLegend = Color(0xFFFFFAF2),
        enterTop = Color(0xFF335256),
        enterBottom = Color(0xFF21373A),
        enterPressed = Color(0xFF142426),
        enterLegend = Color(0xFFF9F6EE),
        capsLedActive = Color(0xFFC6563A),
        capsLedInactive = Color(0x401F3134),
        spaceEmbossColor = Color(0x601F3134),
        previewAccent = Color(0xFFC6563A),
        toolbarBg = Color(0xFFBBD9CF),
        toolbarPillBg = Color(0xFFFFFCF5),
        toolbarIcon = Color(0xFF203336),
        toolbarAccentPillBg = Color(0xFFC6563A),
        toolbarAccentIcon = Color(0xFFFFFAF2),
        panelSurface = Color(0xFFD3E9E1),
        panelBorder = Color(0xFF88ABA1),
    )

    val all: List<TypewriterTheme> = listOf(
        MinimalChrome,
        VintageBrass,
        ClassicNoir,
        RetroMint,
    )

    fun byId(id: TypewriterThemeId): TypewriterTheme =
        all.firstOrNull { it.id == id } ?: MinimalChrome
}

enum class HapticStrength(
    val storageKey: String,
    val label: String,
    val durationMs: Long,
    val amplitude: Int,
) {
    OFF("off", "Off", 0L, 0),
    LIGHT("light", "Light", 8L, 60),
    MEDIUM("medium", "Medium", 14L, 140),
    HEAVY("heavy", "Heavy", 22L, 230);

    companion object {
        fun fromKey(key: String?): HapticStrength =
            entries.firstOrNull { it.storageKey == key } ?: MEDIUM
    }
}

enum class SoundPack(
    val storageKey: String,
    val label: String,
    val description: String,
) {
    CLASSIC_TYPEWRITER("classic", "Classic", "Crisp steel typebar clack"),
    HEAVY_BRASS("heavy_brass", "Heavy Brass", "Deep resonant mechanical thock"),
    SOFT_RETRO("soft_retro", "Soft Retro", "Cushioned travel-key tap"),
    SILENT("silent", "Silent", "Mute all keyboard audio");

    companion object {
        fun fromKey(key: String?): SoundPack =
            entries.firstOrNull { it.storageKey == key } ?: CLASSIC_TYPEWRITER
    }
}

enum class OneHandedSide(val storageKey: String) {
    OFF("off"),
    LEFT("left"),
    RIGHT("right");

    companion object {
        fun fromKey(key: String?): OneHandedSide =
            entries.firstOrNull { it.storageKey == key } ?: OFF
    }
}

enum class KeyboardLanguageLayout(
    val storageKey: String,
    val shortBadge: String,
    val displayName: String,
    val spaceLabel: String,
) {
    EN_QWERTY("en_qwerty", "EN", "English (QWERTY)", "ENGLISH"),
    EN_AZERTY("en_azerty", "AZ", "English / French (AZERTY)", "AZERTY"),
    HI_TRANSLIT("hi_translit", "हि", "Hindi (देवनागरी)", "हिन्दी"),
    OR_TRANSLIT("or_translit", "ଓଡ଼ି", "Odia (ଓଡ଼ିଆ)", "ଓଡ଼ିଆ");

    fun next(): KeyboardLanguageLayout {
        val list = entries
        return list[(ordinal + 1) % list.size]
    }

    companion object {
        fun fromKey(key: String?): KeyboardLanguageLayout =
            entries.firstOrNull { it.storageKey == key } ?: EN_QWERTY
    }
}

enum class TranslateLanguage(
    val code: String,
    val displayName: String,
    val shortLabel: String,
) {
    ENGLISH("en", "English", "EN"),
    HINDI("hi", "Hindi", "HI"),
    ODIA("or", "Odia", "OR"),
    SPANISH("es", "Spanish", "ES"),
    FRENCH("fr", "French", "FR");
}

enum class ToolbarShortcut(
    val storageKey: String,
    val label: String,
    val drawerPage: Int,
) {
    // Pinnable utility & drawer actions (user picks 5 pinned shortcuts for top strip)
    CLIPBOARD("clipboard", "Clipboard", 0),
    FLOATING("floating", "Floating", 0),
    TRANSLATE("translate", "Translate", 0),
    UNDO("undo", "Undo", 0),
    SETTINGS("settings", "Settings", 0),
    THEME("theme", "Theme", 0),
    EMOJI("emoji", "Emoji", 0),
    STICKER("sticker", "Sticker", 0),
    GIF("gif", "GIF", 0),
    ONE_HANDED("one_handed", "One-Hand", 0),
    TEXT_EDIT("text_edit", "Text Edit", 0),
    SHARE("share", "Share", 1),
    RESIZE("resize", "Resize", 1),
    NEXT_LANGUAGE("next_language", "Language", 1),
    AUTOFILL("autofill", "Autofill", 1),
    FEEDBACK("feedback", "Feedback", 1);

    companion object {
        const val MAX_PINNED_COUNT = 5

        val defaultPinned: List<ToolbarShortcut> = listOf(
            CLIPBOARD,
            FLOATING,
            TRANSLATE,
            UNDO,
            SETTINGS,
        )

        val drawerPageOne: List<ToolbarShortcut> = listOf(
            THEME,
            EMOJI,
            STICKER,
            GIF,
            ONE_HANDED,
            TEXT_EDIT,
        )

        val drawerPageTwo: List<ToolbarShortcut> = listOf(
            SHARE,
            RESIZE,
            NEXT_LANGUAGE,
            AUTOFILL,
            FEEDBACK,
        )

        val customizablePool: List<ToolbarShortcut> = listOf(
            CLIPBOARD,
            FLOATING,
            TRANSLATE,
            UNDO,
            SETTINGS,
            THEME,
            EMOJI,
            STICKER,
            GIF,
            ONE_HANDED,
            TEXT_EDIT,
            RESIZE,
            NEXT_LANGUAGE,
            AUTOFILL,
            SHARE,
            FEEDBACK,
        )

        fun fromKey(key: String?): ToolbarShortcut? =
            entries.firstOrNull { it.storageKey == key }
    }
}

enum class ActivePanel {
    KEYBOARD,
    DRAWER,
    THEME_PICKER,
    EMOJI,
    STICKER,
    GIF,
    CLIPBOARD,
    TEXT_EDIT,
    TRANSLATE,
    RESIZE,
}

enum class EmojiCategory(val label: String, val iconGlyph: String) {
    RECENTS("Recent", "🕒"),
    SMILEYS("Smileys", "😊"),
    GESTURES("Hands", "👍"),
    OBJECTS("Vintage", "⌨️"),
    SYMBOLS("Symbols", "★"),
}

@Immutable
data class ClipboardItem(
    val id: String,
    val text: String,
    val timestampMs: Long,
    val isPinned: Boolean = false,
)

@Immutable
data class StickerItem(
    val id: String,
    val title: String,
    val caption: String,
    val badgeColorHex: Long,
    val paperColorHex: Long,
    val inkColorHex: Long,
    val symbolGlyph: String,
)

@Immutable
data class GifItem(
    val id: String,
    val title: String,
    val tag: String,
    val accentColorHex: Long,
    val previewCaption: String,
    val remoteUrl: String? = null,
)

@Immutable
data class KeyboardSettings(
    val themeId: TypewriterThemeId = TypewriterThemeId.MINIMAL_CHROME,
    val soundPack: SoundPack = SoundPack.CLASSIC_TYPEWRITER,
    val volume: Float = 0.80f,
    val hapticStrength: HapticStrength = HapticStrength.MEDIUM,
    val showMechanicalLevers: Boolean = true,
    val keyboardHeightDp: Float = 232f,
    val oneHandedSide: OneHandedSide = OneHandedSide.OFF,
    val floatingMode: Boolean = false,
    val floatingOffsetXDp: Float = 0f,
    val floatingOffsetYDp: Float = 0f,
    val floatingWidthFraction: Float = 0.88f,
    val languageLayout: KeyboardLanguageLayout = KeyboardLanguageLayout.EN_QWERTY,
    val pinnedShortcuts: List<ToolbarShortcut> = ToolbarShortcut.defaultPinned,
    val pinnedClipboardItems: List<ClipboardItem> = emptyList(),
    val recentEmojis: List<String> = emptyList(),
    val autofillStripEnabled: Boolean = true,
    val selectedSkinTone: String = "",
) {
    val activeTheme: TypewriterTheme
        get() = TypewriterThemes.byId(themeId)

    companion object {
        const val MIN_HEIGHT_DP = 180f
        const val MAX_HEIGHT_DP = 340f
        const val DEFAULT_HEIGHT_DP = 232f
    }
}

enum class KeyboardLayer {
    LETTERS,
    SYMBOLS_PRIMARY,
    SYMBOLS_SECONDARY,
    NUMPAD,
}

enum class ShiftState {
    LOWERCASE,
    SHIFT_ONCE,
    CAPS_LOCK,
}

enum class ImeEnterAction(val label: String) {
    NEWLINE("RET"),
    DONE("DONE"),
    GO("GO"),
    NEXT("NEXT"),
    SEARCH("FIND"),
    SEND("SEND"),
}

sealed class KeyAction {
    data class Text(val value: String, val isLetter: Boolean = false) : KeyAction()
    data object Shift : KeyAction()
    data object Backspace : KeyAction()
    data class SwitchLayer(val target: KeyboardLayer) : KeyAction()
    data object OpenEmoji : KeyAction()
    data object Space : KeyAction()
    data object Globe : KeyAction()
    data object Enter : KeyAction()
}

@Immutable
data class KeyboardKeyModel(
    val id: String,
    val label: String,
    val action: KeyAction,
    val weight: Float = 1f,
    val isCircular: Boolean = true,
    val leverEnabled: Boolean = true,
    val subLabel: String? = null,
)
