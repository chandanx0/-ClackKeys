package com.example

import android.os.SystemClock
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed class UndoAction {
    data class Committed(val text: String) : UndoAction()
    data class Deleted(val deletedText: String) : UndoAction()
    data class Replaced(val previousSelected: String, val replacement: String) : UndoAction()
}

/**
 * Lightweight local undo stack synced with the active [InputConnection].
 * Coalesces rapid single-character typing into word chunks for intuitive Gboard-style Undo,
 * and falls back to Ctrl+Z key events when the stack is empty.
 */
class UndoManager(private val maxEntries: Int = 40) {

    private val stack = ArrayDeque<UndoAction>()
    private var lastCommitTimestampMs = 0L

    private val _canUndo = MutableStateFlow(false)
    val canUndo: StateFlow<Boolean> = _canUndo.asStateFlow()

    fun reset() {
        stack.clear()
        lastCommitTimestampMs = 0L
        _canUndo.value = false
    }

    fun recordCommit(text: String, forceNewEntry: Boolean = false) {
        if (text.isEmpty()) return
        val now = SystemClock.uptimeMillis()
        val shouldCoalesce = !forceNewEntry &&
            text.length == 1 &&
            !text[0].isWhitespace() &&
            (now - lastCommitTimestampMs) < 900L &&
            stack.lastOrNull() is UndoAction.Committed

        if (shouldCoalesce) {
            val prev = stack.removeLast() as UndoAction.Committed
            stack.addLast(UndoAction.Committed(prev.text + text))
        } else {
            push(UndoAction.Committed(text))
        }
        lastCommitTimestampMs = now
        _canUndo.value = stack.isNotEmpty()
    }

    fun recordDelete(deletedText: String) {
        if (deletedText.isEmpty()) return
        val last = stack.lastOrNull()
        val now = SystemClock.uptimeMillis()
        if (last is UndoAction.Deleted && (now - lastCommitTimestampMs) < 600L) {
            stack.removeLast()
            stack.addLast(UndoAction.Deleted(deletedText + last.deletedText))
        } else {
            push(UndoAction.Deleted(deletedText))
        }
        lastCommitTimestampMs = now
        _canUndo.value = stack.isNotEmpty()
    }

    fun recordReplace(previousSelected: String, replacement: String) {
        push(UndoAction.Replaced(previousSelected = previousSelected, replacement = replacement))
        lastCommitTimestampMs = SystemClock.uptimeMillis()
        _canUndo.value = stack.isNotEmpty()
    }

    fun undo(ic: InputConnection?): Boolean {
        if (ic == null) return false
        val action = stack.removeLastOrNull()
        _canUndo.value = stack.isNotEmpty()

        if (action == null) {
            return sendCtrlZFallback(ic)
        }

        return when (action) {
            is UndoAction.Committed -> {
                val before = ic.getTextBeforeCursor(action.text.length, 0)?.toString()
                if (before == action.text) {
                    ic.deleteSurroundingText(action.text.length, 0)
                    true
                } else {
                    sendCtrlZFallback(ic)
                }
            }
            is UndoAction.Deleted -> {
                ic.commitText(action.deletedText, 1)
                true
            }
            is UndoAction.Replaced -> {
                val before = ic.getTextBeforeCursor(action.replacement.length, 0)?.toString()
                if (before == action.replacement) {
                    ic.deleteSurroundingText(action.replacement.length, 0)
                    ic.commitText(action.previousSelected, 1)
                    true
                } else {
                    sendCtrlZFallback(ic)
                }
            }
        }
    }

    private fun push(action: UndoAction) {
        if (stack.size >= maxEntries) {
            stack.removeFirst()
        }
        stack.addLast(action)
    }

    private fun sendCtrlZFallback(ic: InputConnection): Boolean {
        val now = SystemClock.uptimeMillis()
        val down = KeyEvent(
            now,
            now,
            KeyEvent.ACTION_DOWN,
            KeyEvent.KEYCODE_Z,
            0,
            KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON,
        )
        val up = KeyEvent(
            now,
            now,
            KeyEvent.ACTION_UP,
            KeyEvent.KEYCODE_Z,
            0,
            KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON,
        )
        return ic.sendKeyEvent(down) && ic.sendKeyEvent(up)
    }
}
