package com.example

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Local-only clipboard history manager backed by ClipboardManager.OnPrimaryClipChangedListener.
 * Pinned items are persisted in DataStore via [KeyboardPreferences]; unpinned clips live in memory
 * for maximum privacy and are never transmitted off-device.
 */
class ClipboardRepository(
    context: Context,
    private val preferences: KeyboardPreferences,
    private val scope: CoroutineScope,
) {
    private val clipboardManager: ClipboardManager? =
        context.applicationContext.getSystemService(ClipboardManager::class.java)

    private val _items = MutableStateFlow<List<ClipboardItem>>(emptyList())
    val items: StateFlow<List<ClipboardItem>> = _items.asStateFlow()

    private val maxUnpinnedCount = 24
    private var isListening = false

    private val primaryClipListener = ClipboardManager.OnPrimaryClipChangedListener {
        captureCurrentPrimaryClip()
    }

    fun start(initialPinned: List<ClipboardItem>) {
        mergePinnedFromPreferences(initialPinned)
        if (!isListening) {
            try {
                clipboardManager?.addPrimaryClipChangedListener(primaryClipListener)
                isListening = true
            } catch (_: Throwable) {
                isListening = false
            }
        }
        captureCurrentPrimaryClip()
    }

    fun mergePinnedFromPreferences(pinnedFromPrefs: List<ClipboardItem>) {
        _items.update { current ->
            val unpinned = current.filter { !it.isPinned }
            val pinnedIds = pinnedFromPrefs.map { it.text }.toSet()
            val dedupedUnpinned = unpinned.filter { it.text !in pinnedIds }
            (pinnedFromPrefs.sortedByDescending { it.timestampMs } +
                dedupedUnpinned.sortedByDescending { it.timestampMs })
        }
    }

    fun captureCurrentPrimaryClip() {
        val cm = clipboardManager ?: return
        val clip = try {
            cm.primaryClip
        } catch (_: Throwable) {
            null
        } ?: return

        val desc = clip.description ?: return
        if (!desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) &&
            !desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML)
        ) {
            return
        }

        val text = clip.getItemAt(0)?.coerceToText(null)?.toString()?.trim()
        if (text.isNullOrEmpty() || text.length > 4000) return
        addClipText(text)
    }

    private fun addClipText(text: String) {
        val now = System.currentTimeMillis()
        _items.update { current ->
            val existing = current.firstOrNull { it.text == text }
            if (existing?.isPinned == true) {
                return@update current
            }
            val withoutDuplicate = current.filterNot { it.text == text }
            val pinned = withoutDuplicate.filter { it.isPinned }.sortedByDescending { it.timestampMs }
            val unpinned = (listOf(
                ClipboardItem(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    text = text,
                    timestampMs = now,
                    isPinned = false,
                )
            ) + withoutDuplicate.filter { !it.isPinned }.sortedByDescending { it.timestampMs })
                .take(maxUnpinnedCount)
            pinned + unpinned
        }
    }

    fun togglePin(itemId: String) {
        var updatedPinnedSnapshot: List<ClipboardItem> = emptyList()
        _items.update { current ->
            val mapped = current.map { item ->
                if (item.id == itemId) item.copy(isPinned = !item.isPinned) else item
            }
            val pinned = mapped.filter { it.isPinned }.sortedByDescending { it.timestampMs }
            val unpinned = mapped.filter { !it.isPinned }.sortedByDescending { it.timestampMs }
            updatedPinnedSnapshot = pinned
            pinned + unpinned
        }
        scope.launch {
            preferences.setPinnedClipboardItems(updatedPinnedSnapshot)
        }
    }

    fun deleteItem(itemId: String) {
        var updatedPinnedSnapshot: List<ClipboardItem>? = null
        _items.update { current ->
            val removed = current.firstOrNull { it.id == itemId }
            val remaining = current.filterNot { it.id == itemId }
            if (removed?.isPinned == true) {
                updatedPinnedSnapshot = remaining.filter { it.isPinned }
            }
            remaining
        }
        updatedPinnedSnapshot?.let { pinned ->
            scope.launch { preferences.setPinnedClipboardItems(pinned) }
        }
    }

    fun clearUnpinned() {
        _items.update { current -> current.filter { it.isPinned } }
    }

    fun stop() {
        if (isListening) {
            try {
                clipboardManager?.removePrimaryClipChangedListener(primaryClipListener)
            } catch (_: Throwable) {
            }
            isListening = false
        }
    }
}
