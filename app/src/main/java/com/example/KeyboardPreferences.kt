package com.example

import android.content.Context
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.typewriterDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "typewriter_keyboard_settings"
)

class KeyboardPreferences(private val context: Context) {

    private object Keys {
        val THEME_ID = stringPreferencesKey("theme_id")
        val SOUND_PACK = stringPreferencesKey("sound_pack")
        val VOLUME = floatPreferencesKey("master_volume")
        val HAPTIC_STRENGTH = stringPreferencesKey("haptic_strength")
        val SHOW_LEVERS = booleanPreferencesKey("show_mechanical_levers")
        val KEYBOARD_HEIGHT_DP = floatPreferencesKey("keyboard_height_dp")
        val ONE_HANDED_SIDE = stringPreferencesKey("one_handed_side")
        val FLOATING_MODE = booleanPreferencesKey("floating_mode")
        val FLOATING_OFFSET_X = floatPreferencesKey("floating_offset_x_dp")
        val FLOATING_OFFSET_Y = floatPreferencesKey("floating_offset_y_dp")
        val FLOATING_WIDTH_FRACTION = floatPreferencesKey("floating_width_fraction")
        val LANGUAGE_LAYOUT = stringPreferencesKey("language_layout")
        val PINNED_SHORTCUTS = stringPreferencesKey("pinned_toolbar_shortcuts")
        val PINNED_CLIPBOARD = stringPreferencesKey("pinned_clipboard_items")
        val RECENT_EMOJIS = stringPreferencesKey("recent_emojis")
        val AUTOFILL_STRIP_ENABLED = booleanPreferencesKey("autofill_strip_enabled")
        val SELECTED_SKIN_TONE = stringPreferencesKey("selected_skin_tone")
    }

    val settingsFlow: Flow<KeyboardSettings> = context.typewriterDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            KeyboardSettings(
                themeId = TypewriterThemeId.fromKey(prefs[Keys.THEME_ID]),
                soundPack = SoundPack.fromKey(prefs[Keys.SOUND_PACK]),
                volume = (prefs[Keys.VOLUME] ?: 0.80f).coerceIn(0f, 1f),
                hapticStrength = HapticStrength.fromKey(prefs[Keys.HAPTIC_STRENGTH]),
                showMechanicalLevers = prefs[Keys.SHOW_LEVERS] ?: true,
                keyboardHeightDp = (prefs[Keys.KEYBOARD_HEIGHT_DP] ?: KeyboardSettings.DEFAULT_HEIGHT_DP)
                    .coerceIn(KeyboardSettings.MIN_HEIGHT_DP, KeyboardSettings.MAX_HEIGHT_DP),
                oneHandedSide = OneHandedSide.fromKey(prefs[Keys.ONE_HANDED_SIDE]),
                floatingMode = prefs[Keys.FLOATING_MODE] ?: false,
                floatingOffsetXDp = prefs[Keys.FLOATING_OFFSET_X] ?: 0f,
                floatingOffsetYDp = prefs[Keys.FLOATING_OFFSET_Y] ?: 0f,
                floatingWidthFraction = (prefs[Keys.FLOATING_WIDTH_FRACTION] ?: 0.88f).coerceIn(0.68f, 0.98f),
                languageLayout = KeyboardLanguageLayout.fromKey(prefs[Keys.LANGUAGE_LAYOUT]),
                pinnedShortcuts = decodeShortcuts(prefs[Keys.PINNED_SHORTCUTS]),
                pinnedClipboardItems = decodeClipboardItems(prefs[Keys.PINNED_CLIPBOARD]),
                recentEmojis = decodeStringList(prefs[Keys.RECENT_EMOJIS]),
                autofillStripEnabled = prefs[Keys.AUTOFILL_STRIP_ENABLED] ?: true,
                selectedSkinTone = prefs[Keys.SELECTED_SKIN_TONE] ?: "",
            )
        }

    suspend fun setTheme(themeId: TypewriterThemeId) {
        context.typewriterDataStore.edit { it[Keys.THEME_ID] = themeId.storageKey }
    }

    suspend fun setSoundPack(soundPack: SoundPack) {
        context.typewriterDataStore.edit { it[Keys.SOUND_PACK] = soundPack.storageKey }
    }

    suspend fun setVolume(volume: Float) {
        context.typewriterDataStore.edit { it[Keys.VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setHapticStrength(strength: HapticStrength) {
        context.typewriterDataStore.edit { it[Keys.HAPTIC_STRENGTH] = strength.storageKey }
    }

    suspend fun setShowMechanicalLevers(show: Boolean) {
        context.typewriterDataStore.edit { it[Keys.SHOW_LEVERS] = show }
    }

    suspend fun setKeyboardHeightDp(heightDp: Float) {
        context.typewriterDataStore.edit {
            it[Keys.KEYBOARD_HEIGHT_DP] = heightDp.coerceIn(
                KeyboardSettings.MIN_HEIGHT_DP,
                KeyboardSettings.MAX_HEIGHT_DP,
            )
        }
    }

    suspend fun setOneHandedSide(side: OneHandedSide) {
        context.typewriterDataStore.edit { prefs ->
            prefs[Keys.ONE_HANDED_SIDE] = side.storageKey
            if (side != OneHandedSide.OFF) {
                prefs[Keys.FLOATING_MODE] = false
            }
        }
    }

    suspend fun setFloatingMode(enabled: Boolean) {
        context.typewriterDataStore.edit { prefs ->
            prefs[Keys.FLOATING_MODE] = enabled
            if (enabled) {
                prefs[Keys.ONE_HANDED_SIDE] = OneHandedSide.OFF.storageKey
            }
        }
    }

    suspend fun setFloatingTransform(
        offsetXDp: Float,
        offsetYDp: Float,
        widthFraction: Float,
    ) {
        context.typewriterDataStore.edit { prefs ->
            prefs[Keys.FLOATING_OFFSET_X] = offsetXDp
            prefs[Keys.FLOATING_OFFSET_Y] = offsetYDp
            prefs[Keys.FLOATING_WIDTH_FRACTION] = widthFraction.coerceIn(0.68f, 0.98f)
        }
    }

    suspend fun setLanguageLayout(layout: KeyboardLanguageLayout) {
        context.typewriterDataStore.edit { it[Keys.LANGUAGE_LAYOUT] = layout.storageKey }
    }

    suspend fun setPinnedShortcuts(shortcuts: List<ToolbarShortcut>) {
        val sanitized = shortcuts.distinct().take(ToolbarShortcut.MAX_PINNED_COUNT)
        val finalList = if (sanitized.isEmpty()) ToolbarShortcut.defaultPinned else sanitized
        context.typewriterDataStore.edit {
            it[Keys.PINNED_SHORTCUTS] = finalList.joinToString(",") { item -> item.storageKey }
        }
    }

    suspend fun setPinnedClipboardItems(items: List<ClipboardItem>) {
        val encoded = encodeClipboardItems(items.filter { it.isPinned }.take(25))
        context.typewriterDataStore.edit { it[Keys.PINNED_CLIPBOARD] = encoded }
    }

    suspend fun setRecentEmojis(emojis: List<String>) {
        context.typewriterDataStore.edit {
            it[Keys.RECENT_EMOJIS] = encodeStringList(emojis.distinct().take(32))
        }
    }

    suspend fun setAutofillStripEnabled(enabled: Boolean) {
        context.typewriterDataStore.edit { it[Keys.AUTOFILL_STRIP_ENABLED] = enabled }
    }

    suspend fun setSelectedSkinTone(tone: String) {
        context.typewriterDataStore.edit { it[Keys.SELECTED_SKIN_TONE] = tone }
    }

    suspend fun applyCloudSettings(cloud: CloudKeyboardSettings) {
        val themeId = TypewriterThemeId.fromKey(cloud.themeId)
        val soundPack = SoundPack.fromKey(cloud.soundPack)
        val haptic = HapticStrength.fromKey(cloud.hapticStrength)
        val oneHanded = OneHandedSide.fromKey(cloud.oneHandedSide)
        val layout = KeyboardLanguageLayout.fromKey(cloud.languageLayout)
        val shortcuts = cloud.pinnedShortcuts
            .mapNotNull { ToolbarShortcut.fromKey(it) }
            .distinct()
            .take(ToolbarShortcut.MAX_PINNED_COUNT)
            .ifEmpty { ToolbarShortcut.defaultPinned }

        context.typewriterDataStore.edit { prefs ->
            prefs[Keys.THEME_ID] = themeId.storageKey
            prefs[Keys.SOUND_PACK] = soundPack.storageKey
            prefs[Keys.VOLUME] = cloud.volume.toFloat().coerceIn(0f, 1f)
            prefs[Keys.HAPTIC_STRENGTH] = haptic.storageKey
            prefs[Keys.SHOW_LEVERS] = cloud.showMechanicalLevers
            prefs[Keys.KEYBOARD_HEIGHT_DP] = cloud.keyboardHeightDp.toFloat().coerceIn(
                KeyboardSettings.MIN_HEIGHT_DP,
                KeyboardSettings.MAX_HEIGHT_DP,
            )
            prefs[Keys.ONE_HANDED_SIDE] = oneHanded.storageKey
            prefs[Keys.FLOATING_MODE] = if (oneHanded != OneHandedSide.OFF) false else cloud.floatingMode
            prefs[Keys.LANGUAGE_LAYOUT] = layout.storageKey
            prefs[Keys.PINNED_SHORTCUTS] = shortcuts.joinToString(",") { it.storageKey }
            prefs[Keys.AUTOFILL_STRIP_ENABLED] = cloud.autofillStripEnabled
        }
    }

    private fun decodeShortcuts(raw: String?): List<ToolbarShortcut> {
        if (raw.isNullOrBlank()) return ToolbarShortcut.defaultPinned
        val parsed = raw.split(",")
            .mapNotNull { ToolbarShortcut.fromKey(it.trim()) }
            .distinct()
            .take(ToolbarShortcut.MAX_PINNED_COUNT)
        return if (parsed.isEmpty()) ToolbarShortcut.defaultPinned else parsed
    }

    private fun encodeClipboardItems(items: List<ClipboardItem>): String {
        return items.joinToString("\n") { item ->
            val b64Text = Base64.encodeToString(item.text.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            "${item.id}|${item.timestampMs}|$b64Text"
        }
    }

    private fun decodeClipboardItems(raw: String?): List<ClipboardItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .mapNotNull { line ->
                val parts = line.split("|", limit = 3)
                if (parts.size != 3) return@mapNotNull null
                val id = parts[0]
                val ts = parts[1].toLongOrNull() ?: return@mapNotNull null
                val text = try {
                    String(Base64.decode(parts[2], Base64.NO_WRAP), Charsets.UTF_8)
                } catch (_: Throwable) {
                    return@mapNotNull null
                }
                ClipboardItem(id = id, text = text, timestampMs = ts, isPinned = true)
            }
            .toList()
    }

    private fun encodeStringList(items: List<String>): String {
        return items.joinToString("\n") { value ->
            Base64.encodeToString(value.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        }
    }

    private fun decodeStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .mapNotNull { token ->
                if (token.isBlank()) return@mapNotNull null
                try {
                    String(Base64.decode(token, Base64.NO_WRAP), Charsets.UTF_8)
                } catch (_: Throwable) {
                    null
                }
            }
            .toList()
    }
}
