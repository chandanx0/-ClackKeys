package com.example

import android.view.KeyEvent
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Feedback
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Height
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.ViewSidebar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.CourierPrimeFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun shortcutIcon(shortcut: ToolbarShortcut): ImageVector = when (shortcut) {
    ToolbarShortcut.CLIPBOARD -> Icons.Rounded.ContentPaste
    ToolbarShortcut.FLOATING -> Icons.Rounded.PictureInPictureAlt
    ToolbarShortcut.TRANSLATE -> Icons.Rounded.Translate
    ToolbarShortcut.UNDO -> Icons.AutoMirrored.Rounded.Undo
    ToolbarShortcut.SETTINGS -> Icons.Rounded.Settings
    ToolbarShortcut.THEME -> Icons.Rounded.Palette
    ToolbarShortcut.EMOJI -> Icons.Rounded.Mood
    ToolbarShortcut.STICKER -> Icons.Rounded.StickyNote2
    ToolbarShortcut.GIF -> Icons.Rounded.GifBox
    ToolbarShortcut.ONE_HANDED -> Icons.Rounded.ViewSidebar
    ToolbarShortcut.TEXT_EDIT -> Icons.Rounded.OpenWith
    ToolbarShortcut.SHARE -> Icons.Rounded.Share
    ToolbarShortcut.RESIZE -> Icons.Rounded.Height
    ToolbarShortcut.NEXT_LANGUAGE -> Icons.Rounded.Language
    ToolbarShortcut.AUTOFILL -> Icons.Rounded.Password
    ToolbarShortcut.FEEDBACK -> Icons.Rounded.Feedback
}

@Composable
fun ToolbarUtilityStrip(
    settings: KeyboardSettings,
    activePanel: ActivePanel,
    canUndo: Boolean,
    isVoiceListening: Boolean,
    voiceStatusMessage: String?,
    statusToast: String?,
    inlineSuggestionViews: List<View>,
    suggestions: List<String> = emptyList(),
    showShortcutsBar: Boolean = false,
    onSuggestionClick: (String) -> Unit = {},
    onToggleShortcutsBar: () -> Unit = {},
    onToggleDrawer: () -> Unit,
    onShortcutClick: (ToolbarShortcut) -> Unit,
    onVoiceClick: () -> Unit,
) {
    val theme = settings.activeTheme
    val isPanelOpen = activePanel != ActivePanel.KEYBOARD

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.toolbarBg),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left: Minimal drawer / close button
            IconButton(
                onClick = onToggleDrawer,
                modifier = Modifier
                    .testTag("toolbar_menu_button")
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isPanelOpen) theme.toolbarAccentPillBg else Color.Transparent),
            ) {
                Icon(
                    imageVector = if (isPanelOpen) Icons.Rounded.Close else Icons.Rounded.GridView,
                    contentDescription = if (isPanelOpen) {
                        stringResource(R.string.cd_close_drawer)
                    } else {
                        stringResource(R.string.cd_open_drawer)
                    },
                    tint = if (isPanelOpen) theme.toolbarAccentIcon else theme.toolbarIcon,
                    modifier = Modifier.size(19.dp),
                )
            }

            // Center: Voice status OR Inline Autofill Chips OR Pinned Shortcuts OR Screenshot-style 3-column word predictions
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    isVoiceListening -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .clip(RoundedCornerShape(17.dp))
                                .background(theme.toolbarAccentPillBg.copy(alpha = 0.16f))
                                .padding(horizontal = 12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(theme.toolbarAccentPillBg)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = voiceStatusMessage ?: "Listening…",
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = theme.toolbarIcon,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    !statusToast.isNullOrBlank() -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = theme.toolbarPillBg,
                            border = BorderStroke(0.8.dp, theme.panelBorder),
                        ) {
                            Text(
                                text = statusToast,
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                                color = theme.toolbarIcon,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }

                    inlineSuggestionViews.isNotEmpty() && settings.autofillStripEnabled && !isPanelOpen -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            inlineSuggestionViews.forEachIndexed { idx, view ->
                                AndroidView(
                                    factory = {
                                        (view.parent as? android.view.ViewGroup)?.removeView(view)
                                        view
                                    },
                                    modifier = Modifier
                                        .height(36.dp)
                                        .testTag("autofill_chip_$idx"),
                                )
                            }
                        }
                    }

                    !showShortcutsBar && suggestions.isNotEmpty() && !isPanelOpen -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            suggestions.take(3).forEachIndexed { idx, word ->
                                if (idx > 0) {
                                    Box(
                                        modifier = Modifier
                                            .width(0.8.dp)
                                            .height(18.dp)
                                            .background(theme.panelBorder.copy(alpha = 0.85f))
                                    )
                                }
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSuggestionClick(word) }
                                        .testTag("suggestion_chip_$idx"),
                                ) {
                                    Text(
                                        text = word,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = if (idx == 0) FontWeight.Medium else FontWeight.Normal,
                                        fontSize = 14.sp,
                                        color = theme.toolbarIcon,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            settings.pinnedShortcuts.take(ToolbarShortcut.MAX_PINNED_COUNT).forEach { shortcut ->
                                val isHighlighted = isShortcutActive(shortcut, settings, activePanel)
                                val iconAlpha = if (shortcut == ToolbarShortcut.UNDO && !canUndo) 0.38f else 1f
                                IconButton(
                                    onClick = { onShortcutClick(shortcut) },
                                    modifier = Modifier
                                        .testTag("toolbar_${shortcut.storageKey}")
                                        .clip(CircleShape)
                                        .background(if (isHighlighted) theme.toolbarPillBg else Color.Transparent),
                                ) {
                                    Icon(
                                        imageVector = shortcutIcon(shortcut),
                                        contentDescription = shortcut.label,
                                        tint = (if (isHighlighted) theme.previewAccent else theme.toolbarIcon)
                                            .copy(alpha = iconAlpha),
                                        modifier = Modifier.size(19.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Right: Rounded-square mode pill matching the reference screenshot (switches Predictions ↔ Pinned Shortcuts)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (showShortcutsBar) theme.toolbarAccentPillBg else theme.toolbarPillBg)
                    .clickable(onClick = onToggleShortcutsBar)
                    .testTag("toolbar_mode_toggle"),
            ) {
                Icon(
                    imageVector = if (showShortcutsBar) Icons.Rounded.TextFields else Icons.Rounded.AutoAwesome,
                    contentDescription = if (showShortcutsBar) "Show word suggestions" else "Show pinned shortcuts",
                    tint = if (showShortcutsBar) theme.toolbarAccentIcon else theme.toolbarIcon,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(0.8.dp)
                .background(theme.panelBorder.copy(alpha = 0.72f))
        )
    }
}

private fun isShortcutActive(
    shortcut: ToolbarShortcut,
    settings: KeyboardSettings,
    activePanel: ActivePanel,
): Boolean = when (shortcut) {
    ToolbarShortcut.CLIPBOARD -> activePanel == ActivePanel.CLIPBOARD
    ToolbarShortcut.FLOATING -> settings.floatingMode
    ToolbarShortcut.TRANSLATE -> activePanel == ActivePanel.TRANSLATE
    ToolbarShortcut.THEME -> activePanel == ActivePanel.THEME_PICKER
    ToolbarShortcut.EMOJI -> activePanel == ActivePanel.EMOJI
    ToolbarShortcut.STICKER -> activePanel == ActivePanel.STICKER
    ToolbarShortcut.GIF -> activePanel == ActivePanel.GIF
    ToolbarShortcut.ONE_HANDED -> settings.oneHandedSide != OneHandedSide.OFF
    ToolbarShortcut.TEXT_EDIT -> activePanel == ActivePanel.TEXT_EDIT
    ToolbarShortcut.RESIZE -> activePanel == ActivePanel.RESIZE
    ToolbarShortcut.AUTOFILL -> settings.autofillStripEnabled
    else -> false
}

// -------------------------------------------------------------------------------------------------
// 2-Page HorizontalPager Feature Drawer + Shortcut Edit Mode
// -------------------------------------------------------------------------------------------------

@Composable
fun FeatureDrawerPanel(
    settings: KeyboardSettings,
    onShortcutClick: (ToolbarShortcut) -> Unit,
    onUpdatePinnedShortcuts: (List<ToolbarShortcut>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = settings.activeTheme
    val pagerState = rememberPagerState(pageCount = { 2 })
    var isEditMode by remember { mutableStateOf(false) }

    val panelHeight = settings.keyboardHeightDp.dp.coerceIn(210.dp, 310.dp)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(theme.panelSurface)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        if (isEditMode) {
            ShortcutCustomizerContent(
                theme = theme,
                pinned = settings.pinnedShortcuts,
                onTogglePin = { shortcut ->
                    val current = settings.pinnedShortcuts.toMutableList()
                    if (shortcut in current) {
                        if (current.size > 1) current.remove(shortcut)
                    } else if (current.size < ToolbarShortcut.MAX_PINNED_COUNT) {
                        current.add(shortcut)
                    }
                    onUpdatePinnedShortcuts(current)
                },
                onDone = { isEditMode = false },
                modifier = Modifier.weight(1f),
            )
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                val items = if (page == 0) ToolbarShortcut.drawerPageOne else ToolbarShortcut.drawerPageTwo
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { shortcut ->
                                DrawerPillButton(
                                    theme = theme,
                                    shortcut = shortcut,
                                    isActive = when (shortcut) {
                                        ToolbarShortcut.ONE_HANDED -> settings.oneHandedSide != OneHandedSide.OFF
                                        ToolbarShortcut.AUTOFILL -> settings.autofillStripEnabled
                                        else -> false
                                    },
                                    onClick = { onShortcutClick(shortcut) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Bottom row: centered pagination dots + Edit (Pencil) button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(modifier = Modifier.width(48.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(2) { dotIndex ->
                        val active = pagerState.currentPage == dotIndex
                        Box(
                            modifier = Modifier
                                .size(width = if (active) 16.dp else 6.dp, height = 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) theme.previewAccent else theme.toolbarIcon.copy(alpha = 0.25f)
                                )
                        )
                    }
                }
                IconButton(
                    onClick = { isEditMode = true },
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(theme.toolbarPillBg)
                        .testTag("drawer_edit_shortcuts_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit pinned shortcuts",
                        tint = theme.toolbarIcon,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerPillButton(
    theme: TypewriterTheme,
    shortcut: ToolbarShortcut,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = if (isActive) theme.toolbarAccentPillBg else theme.toolbarPillBg,
        border = BorderStroke(1.dp, if (isActive) theme.toolbarAccentPillBg else theme.panelBorder.copy(alpha = 0.7f)),
        shadowElevation = 1.dp,
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .testTag("drawer_pill_${shortcut.storageKey}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start,
        ) {
            Icon(
                imageVector = shortcutIcon(shortcut),
                contentDescription = null,
                tint = if (isActive) theme.toolbarAccentIcon else theme.toolbarIcon,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = shortcut.label,
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = if (isActive) theme.toolbarAccentIcon else theme.toolbarIcon,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ShortcutCustomizerContent(
    theme: TypewriterTheme,
    pinned: List<ToolbarShortcut>,
    onTogglePin: (ToolbarShortcut) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Pin Toolbar Shortcuts (${pinned.size}/${ToolbarShortcut.MAX_PINNED_COUNT})",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = theme.toolbarIcon,
            )
            TextButton(onClick = onDone) {
                Text(
                    text = "Done",
                    fontWeight = FontWeight.Bold,
                    color = theme.previewAccent,
                )
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f),
        ) {
            items(ToolbarShortcut.customizablePool) { shortcut ->
                val isPinned = shortcut in pinned
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isPinned) theme.toolbarAccentPillBg else theme.toolbarPillBg,
                    border = BorderStroke(1.dp, theme.panelBorder.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onTogglePin(shortcut) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = shortcutIcon(shortcut),
                            contentDescription = null,
                            tint = if (isPinned) theme.toolbarAccentIcon else theme.toolbarIcon,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = shortcut.label,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isPinned) theme.toolbarAccentIcon else theme.toolbarIcon,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Inline Theme Picker Panel (live switch without leaving current app)
// -------------------------------------------------------------------------------------------------

@Composable
fun InlineThemePickerPanel(
    settings: KeyboardSettings,
    onSelectTheme: (TypewriterThemeId) -> Unit,
    onBack: () -> Unit,
) {
    val activeTheme = settings.activeTheme
    val panelHeight = settings.keyboardHeightDp.dp.coerceIn(210.dp, 300.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(activeTheme.panelSurface)
            .padding(12.dp),
    ) {
        PanelHeader(theme = activeTheme, title = "Keycap Themes", onBack = onBack)
        Spacer(modifier = Modifier.height(8.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TypewriterThemes.all.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    pair.forEach { t ->
                        val selected = t.id == settings.themeId
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = t.chassisBottom,
                            border = BorderStroke(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) activeTheme.previewAccent else t.combSlotBorder,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(72.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectTheme(t.id) }
                                .testTag("inline_theme_${t.id.storageKey}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(t.rimLight, t.rimDark)))
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(t.keyFaceTop),
                                ) {
                                    Text(
                                        text = "A",
                                        fontFamily = CourierPrimeFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = t.keyLegend,
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = t.displayName,
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (t.id == TypewriterThemeId.VINTAGE_BRASS || t.id == TypewriterThemeId.CLASSIC_NOIR) {
                                            Color.White
                                        } else {
                                            Color(0xFF1A1B1E)
                                        },
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = if (selected) "Active" else t.subtitle,
                                        fontSize = 10.sp,
                                        color = if (t.id == TypewriterThemeId.VINTAGE_BRASS || t.id == TypewriterThemeId.CLASSIC_NOIR) {
                                            Color.White.copy(alpha = 0.72f)
                                        } else {
                                            Color(0xFF42464D)
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Local Clipboard History Panel
// -------------------------------------------------------------------------------------------------

@Composable
fun ClipboardPanel(
    settings: KeyboardSettings,
    items: List<ClipboardItem>,
    onPaste: (ClipboardItem) -> Unit,
    onTogglePin: (ClipboardItem) -> Unit,
    onDelete: (ClipboardItem) -> Unit,
    onClearUnpinned: () -> Unit,
    onBack: () -> Unit,
) {
    val theme = settings.activeTheme
    val panelHeight = settings.keyboardHeightDp.dp.coerceIn(220.dp, 310.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(theme.panelSurface)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PanelHeader(theme = theme, title = "Clipboard", onBack = onBack)
            if (items.any { !it.isPinned }) {
                TextButton(
                    onClick = onClearUnpinned,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "Clear unpinned",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.previewAccent,
                    )
                }
            }
        }

        if (items.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Copied text stays locally here.\nCopy anything to paste or pin it.",
                    textAlign = TextAlign.Center,
                    fontSize = 13.sp,
                    color = theme.toolbarIcon.copy(alpha = 0.65f),
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                items(items, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = theme.toolbarPillBg,
                        border = BorderStroke(
                            width = if (item.isPinned) 1.2.dp else 0.75.dp,
                            color = if (item.isPinned) theme.previewAccent else theme.panelBorder.copy(alpha = 0.6f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onPaste(item) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.text,
                                fontFamily = CourierPrimeFontFamily,
                                fontSize = 12.sp,
                                color = theme.toolbarIcon,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { onTogglePin(item) }) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = if (item.isPinned) "Unpin" else "Pin",
                                    tint = if (item.isPinned) theme.previewAccent else theme.toolbarIcon.copy(alpha = 0.45f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            IconButton(onClick = { onDelete(item) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete clip",
                                    tint = theme.toolbarIcon.copy(alpha = 0.6f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Offline Categorized Emoji Picker with Search + Skin Tone + Recents
// -------------------------------------------------------------------------------------------------

@Composable
fun EmojiPanel(
    settings: KeyboardSettings,
    onEmojiSelected: (String) -> Unit,
    onSkinToneSelected: (String) -> Unit,
    onBackspace: () -> Unit,
    onBack: () -> Unit,
) {
    val theme = settings.activeTheme
    var selectedCategory by remember { mutableStateOf(EmojiCategory.SMILEYS) }
    var searchQuery by remember { mutableStateOf("") }
    var showTones by remember { mutableStateOf(false) }

    val displayed = remember(selectedCategory, searchQuery, settings.recentEmojis, settings.selectedSkinTone) {
        if (searchQuery.isNotBlank()) {
            EmojiCatalog.search(searchQuery, settings.selectedSkinTone)
        } else {
            EmojiCatalog.emojisForCategory(selectedCategory, settings.recentEmojis, settings.selectedSkinTone)
        }
    }

    val panelHeight = settings.keyboardHeightDp.dp.coerceIn(220.dp, 310.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(theme.panelSurface)
            .padding(horizontal = 8.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = theme.toolbarIcon,
                    modifier = Modifier.size(18.dp),
                )
            }
            CompactSearchBar(
                theme = theme,
                query = searchQuery,
                placeholder = "Search emojis…",
                onQueryChange = { searchQuery = it },
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = CircleShape,
                color = theme.toolbarPillBg,
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .clickable { showTones = !showTones },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = "👋${settings.selectedSkinTone}", fontSize = 16.sp)
                }
            }
            IconButton(onClick = onBackspace) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = "Backspace",
                    tint = theme.toolbarIcon,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        AnimatedVisibility(visible = showTones, enter = fadeIn(), exit = fadeOut()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                EmojiCatalog.skinTones.forEach { (mod, label) ->
                    val active = settings.selectedSkinTone == mod
                    Surface(
                        shape = CircleShape,
                        color = if (active) theme.toolbarAccentPillBg.copy(alpha = 0.25f) else theme.toolbarPillBg,
                        border = BorderStroke(if (active) 1.5.dp else 0.5.dp, if (active) theme.previewAccent else theme.panelBorder),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable {
                                onSkinToneSelected(mod)
                                showTones = false
                            },
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = "👍$mod", fontSize = 16.sp)
                        }
                    }
                }
            }
        }

        if (searchQuery.isBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                EmojiCategory.entries.forEach { cat ->
                    val selected = cat == selectedCategory
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) theme.toolbarAccentPillBg else Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedCategory = cat },
                    ) {
                        Text(
                            text = cat.label,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) theme.toolbarAccentIcon else theme.toolbarIcon.copy(alpha = 0.72f),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(8),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            contentPadding = PaddingValues(bottom = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            items(displayed) { emoji ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onEmojiSelected(emoji) },
                ) {
                    Text(text = emoji, fontSize = 22.sp)
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Vintage Sticker & Offline/API GIF Panels (commitContent + FileProvider)
// -------------------------------------------------------------------------------------------------

@Composable
fun StickerPanel(
    settings: KeyboardSettings,
    stickers: List<StickerItem>,
    onSelectSticker: (StickerItem) -> Unit,
    onBack: () -> Unit,
) {
    val theme = settings.activeTheme
    val panelHeight = settings.keyboardHeightDp.dp.coerceIn(220.dp, 310.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(theme.panelSurface)
            .padding(10.dp),
    ) {
        PanelHeader(theme = theme, title = "Typewriter Stickers", onBack = onBack)
        Spacer(modifier = Modifier.height(6.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            items(stickers, key = { it.id }) { sticker ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(sticker.paperColorHex),
                    border = BorderStroke(2.5.dp, Color(sticker.badgeColorHex)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(64.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectSticker(sticker) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = sticker.symbolGlyph,
                            fontSize = 20.sp,
                            color = Color(sticker.badgeColorHex),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = sticker.caption,
                            fontFamily = CourierPrimeFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            letterSpacing = 1.sp,
                            color = Color(sticker.inkColorHex),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GifPanel(
    settings: KeyboardSettings,
    gifRepository: GifRepository,
    onSelectGif: (GifItem) -> Unit,
    onBack: () -> Unit,
) {
    val theme = settings.activeTheme
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<GifItem>>(emptyList()) }

    LaunchedEffect(query) {
        results = gifRepository.searchGifs(query)
    }

    val panelHeight = settings.keyboardHeightDp.dp.coerceIn(220.dp, 310.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(theme.panelSurface)
            .padding(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = theme.toolbarIcon,
                    modifier = Modifier.size(18.dp),
                )
            }
            CompactSearchBar(
                theme = theme,
                query = query,
                placeholder = if (gifRepository.isLiveApiConfigured) "Search GIFs…" else "Filter offline cards…",
                onQueryChange = { query = it },
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = theme.toolbarPillBg,
            ) {
                Text(
                    text = if (gifRepository.isLiveApiConfigured) "LIVE" else "OFFLINE",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = theme.previewAccent,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            items(results, key = { it.id }) { gif ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(gif.accentColorHex),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(66.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectGif(gif) },
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = gif.tag.uppercase(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                        Text(
                            text = gif.previewCaption,
                            fontFamily = CourierPrimeFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Inline Translation Strip (shown above keyboard keys)
// -------------------------------------------------------------------------------------------------

@Composable
fun TranslateBarPanel(
    settings: KeyboardSettings,
    translatorRepository: TranslatorRepository,
    inputText: String,
    sourceLang: TranslateLanguage,
    targetLang: TranslateLanguage,
    onSourceLangChange: (TranslateLanguage) -> Unit,
    onTargetLangChange: (TranslateLanguage) -> Unit,
    onInputTextChange: (String) -> Unit,
    onInsertTranslation: (String) -> Unit,
    onPasteFromClipboard: () -> Unit = {},
    onClose: () -> Unit,
) {
    val theme = settings.activeTheme
    val scope = rememberCoroutineScope()
    var resultText by remember { mutableStateOf("") }
    var isTranslating by remember { mutableStateOf(false) }
    var isOfflineMode by remember { mutableStateOf(false) }
    var foundOfflineMatch by remember { mutableStateOf(true) }
    var showCursor by remember { mutableStateOf(true) }

    // Blink cursor inside the IME-captured translation input bar
    LaunchedEffect(Unit) {
        while (isActive) {
            delay(530L)
            showCursor = !showCursor
        }
    }

    // Live-translate with short debounce so typing feels responsive without spamming the network
    LaunchedEffect(inputText, sourceLang, targetLang) {
        if (inputText.isBlank()) {
            resultText = ""
            isTranslating = false
            foundOfflineMatch = true
            return@LaunchedEffect
        }
        isTranslating = true
        delay(260L)
        val res = translatorRepository.translate(inputText, sourceLang, targetLang)
        resultText = res.translatedText
        isOfflineMode = res.isOfflineFallback
        foundOfflineMatch = res.foundOfflineMatch
        isTranslating = false
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.panelSurface)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = theme.toolbarPillBg,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val list = TranslateLanguage.entries
                            val next = list[(sourceLang.ordinal + 1) % list.size]
                            if (next == targetLang) {
                                onTargetLangChange(sourceLang)
                            }
                            onSourceLangChange(next)
                        },
                ) {
                    Text(
                        text = sourceLang.displayName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.toolbarIcon,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
                IconButton(
                    onClick = {
                        val tmp = sourceLang
                        onSourceLangChange(targetLang)
                        onTargetLangChange(tmp)
                    },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Swap languages",
                        tint = theme.toolbarIcon,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = theme.toolbarAccentPillBg,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            val list = TranslateLanguage.entries
                            val next = list[(targetLang.ordinal + 1) % list.size]
                            if (next == sourceLang) {
                                onSourceLangChange(targetLang)
                            }
                            onTargetLangChange(next)
                        },
                ) {
                    Text(
                        text = targetLang.displayName,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = theme.toolbarAccentIcon,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = theme.toolbarPillBg,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onPasteFromClipboard),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = "Paste text to translate",
                        tint = theme.toolbarIcon,
                        modifier = Modifier
                            .padding(horizontal = 7.dp, vertical = 5.dp)
                            .size(14.dp),
                    )
                }
                Text(
                    text = when {
                        isTranslating -> "Translating…"
                        inputText.isNotBlank() && isOfflineMode -> "Offline"
                        else -> "Live"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (!isTranslating && inputText.isNotBlank() && !isOfflineMode) {
                        Color(0xFF1F6E54)
                    } else {
                        theme.toolbarIcon.copy(alpha = 0.65f)
                    },
                )
            }
        }

        // Direct IME-captured input field: keystrokes from ClackKeys type straight into here
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = theme.toolbarPillBg,
                border = BorderStroke(1.3.dp, theme.previewAccent),
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .testTag("translate_input_box"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = theme.previewAccent,
                        modifier = Modifier.size(15.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        val cursor = if (showCursor) "|" else " "
                        if (inputText.isEmpty()) {
                            Text(
                                text = "${cursor}Type below to translate…",
                                fontSize = 12.sp,
                                color = theme.toolbarIcon.copy(alpha = 0.55f),
                                maxLines = 1,
                            )
                        } else {
                            Text(
                                text = "$inputText$cursor",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = theme.toolbarIcon,
                                maxLines = 1,
                            )
                        }
                    }
                    if (inputText.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear translate input",
                            tint = theme.toolbarIcon.copy(alpha = 0.65f),
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { onInputTextChange("") },
                        )
                    }
                }
            }

            Button(
                onClick = {
                    val toTranslate = inputText.trim()
                    if (toTranslate.isNotEmpty()) {
                        scope.launch {
                            isTranslating = true
                            val res = translatorRepository.translate(toTranslate, sourceLang, targetLang)
                            val finalOut = res.translatedText.ifBlank { toTranslate }
                            isTranslating = false
                            onInsertTranslation(finalOut)
                            onInputTextChange("")
                            onClose()
                        }
                    }
                },
                enabled = inputText.isNotBlank() && !isTranslating,
                colors = ButtonDefaults.buttonColors(containerColor = theme.toolbarAccentPillBg),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("translate_insert_button"),
            ) {
                Text(text = if (isTranslating) "…" else "Insert", fontSize = 12.sp, color = theme.toolbarAccentIcon)
            }
        }

        if (resultText.isNotBlank() || isTranslating) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = theme.toolbarAccentPillBg.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !isTranslating && resultText.isNotBlank()) {
                        onInsertTranslation(resultText)
                        onInputTextChange("")
                        onClose()
                    },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = when {
                            isTranslating && resultText.isBlank() -> "Translating to ${targetLang.displayName}…"
                            !foundOfflineMatch && isOfflineMode -> "$resultText  (connect for full translation)"
                            else -> resultText
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.toolbarIcon,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (!isTranslating && foundOfflineMatch) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tap to insert",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = theme.previewAccent,
                        )
                    }
                }
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Precision Text Editing Cursor Pad Panel
// -------------------------------------------------------------------------------------------------

@Composable
fun TextEditPanel(
    settings: KeyboardSettings,
    isSelectActive: Boolean,
    onToggleSelect: () -> Unit,
    onMoveKey: (keyCode: Int) -> Unit,
    onSelectAll: () -> Unit,
    onCut: () -> Unit,
    onCopy: () -> Unit,
    onPaste: () -> Unit,
    onBack: () -> Unit,
) {
    val theme = settings.activeTheme
    val panelHeight = settings.keyboardHeightDp.dp.coerceIn(220.dp, 310.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(panelHeight)
            .background(theme.panelSurface)
            .padding(10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        PanelHeader(theme = theme, title = "Text Editing", onBack = onBack)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left D-Pad cursor controller with hold-to-repeat
            Column(
                modifier = Modifier.weight(1.35f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                RepeatableArrowButton(
                    theme = theme,
                    icon = Icons.Rounded.KeyboardArrowUp,
                    contentDesc = "Cursor up",
                    onTrigger = { onMoveKey(KeyEvent.KEYCODE_DPAD_UP) },
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RepeatableArrowButton(
                        theme = theme,
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDesc = "Cursor left",
                        onTrigger = { onMoveKey(KeyEvent.KEYCODE_DPAD_LEFT) },
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelectActive) theme.toolbarAccentPillBg else theme.toolbarPillBg,
                        border = BorderStroke(1.dp, if (isSelectActive) theme.toolbarAccentPillBg else theme.panelBorder),
                        modifier = Modifier
                            .size(width = 66.dp, height = 46.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onToggleSelect)
                            .testTag("text_edit_select_toggle"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "SELECT",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelectActive) theme.toolbarAccentIcon else theme.toolbarIcon,
                            )
                        }
                    }
                    RepeatableArrowButton(
                        theme = theme,
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDesc = "Cursor right",
                        onTrigger = { onMoveKey(KeyEvent.KEYCODE_DPAD_RIGHT) },
                    )
                }
                RepeatableArrowButton(
                    theme = theme,
                    icon = Icons.Rounded.KeyboardArrowDown,
                    contentDesc = "Cursor down",
                    onTrigger = { onMoveKey(KeyEvent.KEYCODE_DPAD_DOWN) },
                )
            }

            // Right utility actions: Select All, Cut, Copy, Paste, Home, End
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextEditActionChip(theme, Icons.Rounded.SelectAll, "All", onSelectAll, Modifier.weight(1f))
                    TextEditActionChip(theme, Icons.Rounded.ContentCopy, "Copy", onCopy, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextEditActionChip(theme, Icons.Rounded.ContentCut, "Cut", onCut, Modifier.weight(1f))
                    TextEditActionChip(theme, Icons.Rounded.ContentPaste, "Paste", onPaste, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextEditActionChip(
                        theme = theme,
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        label = "|< Start",
                        onClick = { onMoveKey(KeyEvent.KEYCODE_MOVE_HOME) },
                        modifier = Modifier.weight(1f),
                    )
                    TextEditActionChip(
                        theme = theme,
                        icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        label = "End >|",
                        onClick = { onMoveKey(KeyEvent.KEYCODE_MOVE_END) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun RepeatableArrowButton(
    theme: TypewriterTheme,
    icon: ImageVector,
    contentDesc: String,
    onTrigger: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = theme.toolbarPillBg,
        border = BorderStroke(1.dp, theme.panelBorder.copy(alpha = 0.7f)),
        modifier = Modifier
            .size(48.dp)
            .pointerInput(contentDesc) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    onTrigger()
                    val job: Job = scope.launch {
                        delay(380L)
                        while (isActive) {
                            onTrigger()
                            delay(70L)
                        }
                    }
                    waitForUpOrCancellation()
                    job.cancel()
                }
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = theme.toolbarIcon,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun TextEditActionChip(
    theme: TypewriterTheme,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = theme.toolbarPillBg,
        border = BorderStroke(1.dp, theme.panelBorder.copy(alpha = 0.7f)),
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = theme.toolbarIcon, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(3.dp))
            Text(text = label, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = theme.toolbarIcon, maxLines = 1)
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Interactive Resize Height Overlay (180 dp .. 340 dp)
// -------------------------------------------------------------------------------------------------

@Composable
fun ResizeOverlayPanel(
    settings: KeyboardSettings,
    onHeightPreviewChange: (Float) -> Unit,
    onCommitHeight: (Float) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    val theme = settings.activeTheme
    val density = LocalDensity.current
    var draftHeight by remember(settings.keyboardHeightDp) { mutableFloatStateOf(settings.keyboardHeightDp) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.panelSurface)
            .border(2.dp, theme.previewAccent, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Drag handle adjusting keyboard height vertically
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = { onCommitHeight(draftHeight) },
                        onDragCancel = { onCommitHeight(draftHeight) },
                    ) { change, dragAmount ->
                        change.consume()
                        val deltaDp = with(density) { dragAmount.toDp().value }
                        val updated = (draftHeight - deltaDp).coerceIn(
                            KeyboardSettings.MIN_HEIGHT_DP,
                            KeyboardSettings.MAX_HEIGHT_DP,
                        )
                        draftHeight = updated
                        onHeightPreviewChange(updated)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.DragHandle,
                    contentDescription = "Drag to resize keyboard height",
                    tint = theme.previewAccent,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Drag height • ${draftHeight.roundToInt()} dp",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = theme.toolbarIcon,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = {
                draftHeight = KeyboardSettings.DEFAULT_HEIGHT_DP
                onReset()
            }) {
                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = theme.toolbarIcon, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Reset", color = theme.toolbarIcon, fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = {
                    onCommitHeight(draftHeight)
                    onDone()
                },
                colors = ButtonDefaults.buttonColors(containerColor = theme.toolbarAccentPillBg),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = theme.toolbarAccentIcon, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Done", color = theme.toolbarAccentIcon, fontWeight = FontWeight.Bold)
            }
        }
    }
}

// -------------------------------------------------------------------------------------------------
// Shared Compact Helpers
// -------------------------------------------------------------------------------------------------

@Composable
private fun PanelHeader(
    theme: TypewriterTheme,
    title: String,
    onBack: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to keyboard",
                tint = theme.toolbarIcon,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = title,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = theme.toolbarIcon,
        )
    }
}

@Composable
private fun CompactSearchBar(
    theme: TypewriterTheme,
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = theme.toolbarPillBg,
        border = BorderStroke(0.8.dp, theme.panelBorder.copy(alpha = 0.7f)),
        modifier = modifier.height(36.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = theme.toolbarIcon.copy(alpha = 0.55f),
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        fontSize = 12.sp,
                        color = theme.toolbarIcon.copy(alpha = 0.45f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 12.sp,
                        color = theme.toolbarIcon,
                    ),
                    cursorBrush = SolidColor(theme.previewAccent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (query.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Clear",
                    tint = theme.toolbarIcon.copy(alpha = 0.55f),
                    modifier = Modifier
                        .size(15.dp)
                        .clickable { onQueryChange("") },
                )
            }
        }
    }
}
