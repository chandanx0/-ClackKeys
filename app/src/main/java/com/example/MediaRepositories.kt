package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Generates crisp local vintage/typewriter-themed PNG stickers into cacheDir/stickers/ and exposes
 * them through FileProvider for InputConnectionCompat.commitContent().
 */
class StickerRepository(private val context: Context) {

    val catalog: List<StickerItem> = listOf(
        StickerItem("stamp_approved", "Approved", "APPROVED", 0xFF1F6E54, 0xFFFAF3E6, 0xFF1F6E54, "✓"),
        StickerItem("stamp_urgent", "Urgent", "URGENT!", 0xFFC81D3B, 0xFFFDF5F6, 0xFFC81D3B, "★"),
        StickerItem("stamp_noted", "Noted", "NOTED.", 0xFF2B4C7E, 0xFFF3F6FA, 0xFF2B4C7E, "✎"),
        StickerItem("stamp_classic", "Clack!", "CLACK!", 0xFF23262B, 0xFFF6F4F0, 0xFF23262B, "⌨"),
        StickerItem("stamp_draft", "Draft", "DRAFT", 0xFFB58A3A, 0xFFFCF8EE, 0xFF7D5A1C, "✉"),
        StickerItem("stamp_bravo", "Bravo", "BRAVO!", 0xFF932436, 0xFFFAF3E6, 0xFF932436, "♪"),
        StickerItem("stamp_vintage", "Retro", "1958", 0xFF2E5C54, 0xFFEEF6F3, 0xFF1F423C, "◈"),
        StickerItem("stamp_coffee", "Break", "COFFEE", 0xFF5D3A24, 0xFFFAF2E8, 0xFF4A2B18, "☕"),
    )

    suspend fun getOrCreateStickerUri(item: StickerItem): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "stickers").apply { mkdirs() }
        val file = File(dir, "${item.id}.png")
        if (!file.exists() || file.length() == 0L) {
            renderStickerPng(item, file)
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    private fun renderStickerPng(item: StickerItem, outputFile: File) {
        val width = 512
        val height = 256
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = item.paperColorHex.toInt()
            style = Paint.Style.FILL
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = item.badgeColorHex.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 14f
        }
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = item.badgeColorHex.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 4f
            alpha = 180
        }

        val outerRect = RectF(18f, 18f, width - 18f, height - 18f)
        val innerRect = RectF(34f, 34f, width - 34f, height - 34f)
        canvas.drawRoundRect(outerRect, 28f, 28f, paperPaint)
        canvas.drawRoundRect(outerRect, 28f, 28f, borderPaint)
        canvas.drawRoundRect(innerRect, 18f, 18f, innerBorderPaint)

        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = item.badgeColorHex.toInt()
            textSize = 54f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SERIF
        }
        canvas.drawText(item.symbolGlyph, width / 2f, 102f, glyphPaint)

        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = item.inkColorHex.toInt()
            textSize = 58f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            letterSpacing = 0.14f
        }
        canvas.drawText(item.caption, width / 2f, 182f, captionPaint)

        FileOutputStream(outputFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        }
        bitmap.recycle()
    }
}

/**
 * Clean interface ready to plug in Tenor / Klipy API via BuildConfig.TENOR_API_KEY while providing
 * bundled local fallback stamp cards so the GIF drawer works out of the box offline.
 */
interface GifRepository {
    val isLiveApiConfigured: Boolean
    suspend fun searchGifs(query: String): List<GifItem>
    suspend fun getShareableUri(item: GifItem): Uri
}

class OfflineFallbackGifRepository(private val context: Context) : GifRepository {

    override val isLiveApiConfigured: Boolean
        get() = BuildConfig.TENOR_API_KEY.isNotBlank()

    private val localCatalog = listOf(
        GifItem("gif_typing_fast", "Fast Typing", "type", 0xFFC81D3B, "CLACK CLACK CLACK"),
        GifItem("gif_ding", "Carriage Ding", "bell", 0xFFB58A3A, "DING! NEW LINE"),
        GifItem("gif_hello", "Retro Hello", "hello", 0xFF1F6E54, "HELLO, FRIEND."),
        GifItem("gif_thumbs", "Approved", "ok", 0xFF2B4C7E, "LOOKS GOOD!"),
        GifItem("gif_coffee", "Coffee Time", "coffee", 0xFF5D3A24, "FIRST, COFFEE"),
        GifItem("gif_love", "Thank You", "thanks", 0xFF932436, "MUCH APPRECIATED"),
        GifItem("gif_wow", "Plot Twist", "wow", 0xFF3E3B6B, "PLOT TWIST..."),
        GifItem("gif_bye", "Sign Off", "bye", 0xFF2E5C54, "YOURS SINCERELY,"),
    )

    override suspend fun searchGifs(query: String): List<GifItem> = withContext(Dispatchers.IO) {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) {
            localCatalog
        } else {
            localCatalog.filter {
                it.title.lowercase().contains(trimmed) ||
                    it.tag.lowercase().contains(trimmed) ||
                    it.previewCaption.lowercase().contains(trimmed)
            }.ifEmpty { localCatalog }
        }
    }

    override suspend fun getShareableUri(item: GifItem): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "gifs").apply { mkdirs() }
        val file = File(dir, "${item.id}.png")
        if (!file.exists() || file.length() == 0L) {
            renderFallbackCardPng(item, file)
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    private fun renderFallbackCardPng(item: GifItem, outputFile: File) {
        val width = 560
        val height = 280
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = item.accentColorHex.toInt()
            style = Paint.Style.FILL
        }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 6f
            alpha = 180
        }
        canvas.drawRoundRect(RectF(0f, 0f, width.toFloat(), height.toFloat()), 26f, 26f, bgPaint)
        canvas.drawRoundRect(RectF(20f, 20f, width - 20f, height - 20f), 18f, 18f, innerPaint)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            alpha = 200
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            letterSpacing = 0.22f
        }
        canvas.drawText("• ${item.tag.uppercase()} •", width / 2f, 92f, tagPaint)

        val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            textSize = 40f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText(item.previewCaption, width / 2f, 168f, captionPaint)

        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            alpha = 170
            textSize = 20f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.SERIF
        }
        canvas.drawText("ClackKeys Offline Card", width / 2f, 224f, footPaint)

        FileOutputStream(outputFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, stream)
        }
        bitmap.recycle()
    }
}

/**
 * Clean translation repository interface wired for Google ML Kit on-device translation drop-in,
 * backed by an instant local phrase dictionary so the Translate bar works immediately offline.
 */
data class TranslationResult(
    val translatedText: String,
    val isOfflineFallback: Boolean,
)

interface TranslatorRepository {
    suspend fun translate(
        text: String,
        source: TranslateLanguage,
        target: TranslateLanguage,
    ): TranslationResult
}

class OfflineTranslatorRepository : TranslatorRepository {

    private val phrases: Map<Pair<TranslateLanguage, String>, String> = mapOf(
        // Hindi
        (TranslateLanguage.HINDI to "hello") to "नमस्ते",
        (TranslateLanguage.HINDI to "hi") to "नमस्ते",
        (TranslateLanguage.HINDI to "thank you") to "धन्यवाद",
        (TranslateLanguage.HINDI to "thanks") to "धन्यवाद",
        (TranslateLanguage.HINDI to "good morning") to "सुप्रभात",
        (TranslateLanguage.HINDI to "good night") to "शुभ रात्रि",
        (TranslateLanguage.HINDI to "how are you") to "आप कैसे हैं?",
        (TranslateLanguage.HINDI to "yes") to "हाँ",
        (TranslateLanguage.HINDI to "no") to "नहीं",
        (TranslateLanguage.HINDI to "please") to "कृपया",
        (TranslateLanguage.HINDI to "sorry") to "माफ़ कीजिए",
        (TranslateLanguage.HINDI to "ok") to "ठीक है",
        // Odia
        (TranslateLanguage.ODIA to "hello") to "ନମସ୍କାର",
        (TranslateLanguage.ODIA to "hi") to "ନମସ୍କାର",
        (TranslateLanguage.ODIA to "thank you") to "ଧନ୍ୟବାଦ",
        (TranslateLanguage.ODIA to "thanks") to "ଧନ୍ୟବାଦ",
        (TranslateLanguage.ODIA to "good morning") to "ସୁପ୍ରଭାତ",
        (TranslateLanguage.ODIA to "good night") to "ଶୁଭ ରାତ୍ରି",
        (TranslateLanguage.ODIA to "how are you") to "ଆପଣ କେମିତି ଅଛନ୍ତି?",
        (TranslateLanguage.ODIA to "yes") to "ହଁ",
        (TranslateLanguage.ODIA to "no") to "ନା",
        (TranslateLanguage.ODIA to "please") to "ଦୟାକରି",
        (TranslateLanguage.ODIA to "sorry") to "କ୍ଷମା କରିବେ",
        (TranslateLanguage.ODIA to "ok") to "ଠିକ୍ ଅଛି",
        // Spanish
        (TranslateLanguage.SPANISH to "hello") to "Hola",
        (TranslateLanguage.SPANISH to "hi") to "Hola",
        (TranslateLanguage.SPANISH to "thank you") to "Gracias",
        (TranslateLanguage.SPANISH to "thanks") to "Gracias",
        (TranslateLanguage.SPANISH to "good morning") to "Buenos días",
        (TranslateLanguage.SPANISH to "good night") to "Buenas noches",
        (TranslateLanguage.SPANISH to "how are you") to "¿Cómo estás?",
        (TranslateLanguage.SPANISH to "yes") to "Sí",
        (TranslateLanguage.SPANISH to "no") to "No",
        (TranslateLanguage.SPANISH to "please") to "Por favor",
        (TranslateLanguage.SPANISH to "sorry") to "Lo siento",
        (TranslateLanguage.SPANISH to "ok") to "Está bien",
        // French
        (TranslateLanguage.FRENCH to "hello") to "Bonjour",
        (TranslateLanguage.FRENCH to "hi") to "Salut",
        (TranslateLanguage.FRENCH to "thank you") to "Merci",
        (TranslateLanguage.FRENCH to "thanks") to "Merci",
        (TranslateLanguage.FRENCH to "good morning") to "Bonjour",
        (TranslateLanguage.FRENCH to "good night") to "Bonne nuit",
        (TranslateLanguage.FRENCH to "how are you") to "Comment allez-vous ?",
        (TranslateLanguage.FRENCH to "yes") to "Oui",
        (TranslateLanguage.FRENCH to "no") to "Non",
        (TranslateLanguage.FRENCH to "please") to "S'il vous plaît",
        (TranslateLanguage.FRENCH to "sorry") to "Désolé",
        (TranslateLanguage.FRENCH to "ok") to "D'accord",
    )

    override suspend fun translate(
        text: String,
        source: TranslateLanguage,
        target: TranslateLanguage,
    ): TranslationResult = withContext(Dispatchers.Default) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || source == target) {
            return@withContext TranslationResult(trimmed, isOfflineFallback = true)
        }

        val normalized = trimmed.lowercase().trimEnd('.', '!', '?')
        val directMatch = phrases[target to normalized]
        if (directMatch != null) {
            return@withContext TranslationResult(directMatch, isOfflineFallback = true)
        }

        // Reverse lookup when translating back to English from the offline dictionary.
        if (target == TranslateLanguage.ENGLISH) {
            val reverse = phrases.entries.firstOrNull { (key, value) ->
                key.first == source && value.lowercase().trimEnd('.', '!', '?') == normalized
            }?.key?.second
            if (reverse != null) {
                return@withContext TranslationResult(
                    reverse.replaceFirstChar { it.uppercase() },
                    isOfflineFallback = true,
                )
            }
        }

        TranslationResult(
            translatedText = "$trimmed [${target.shortLabel}]",
            isOfflineFallback = true,
        )
    }
}

/**
 * Offline categorized Unicode Emoji catalog with keyword search and skin-tone modifiers.
 */
object EmojiCatalog {

    val skinTones: List<Pair<String, String>> = listOf(
        "" to "Default",
        "\uD83C\uDFFB" to "Light",
        "\uD83C\uDFFC" to "Med-Light",
        "\uD83C\uDFFD" to "Medium",
        "\uD83C\uDFFE" to "Med-Dark",
        "\uD83C\uDFFF" to "Dark",
    )

    private val toneCapableHands = setOf("👍", "👎", "👏", "🙌", "👋", "🤝", "✌️", "🤞", "👌", "✍️", "🙏", "💪")

    val byCategory: Map<EmojiCategory, List<String>> = mapOf(
        EmojiCategory.SMILEYS to listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂",
            "🙂", "😉", "😊", "😇", "🥰", "😍", "🤩", "😘",
            "😋", "😛", "😜", "🤪", "🤨", "🧐", "🤓", "😎",
            "🥳", "😏", "😒", "😞", "😔", "😟", "😕", "🙁",
            "😢", "😭", "😤", "😠", "🤯", "😳", "🤔", "😴",
        ),
        EmojiCategory.GESTURES to listOf(
            "👍", "👎", "👏", "🙌", "👋", "🤝", "✌️", "🤞",
            "👌", "🤌", "🤏", "👈", "👉", "👆", "👇", "☝️",
            "✍️", "🙏", "💪", "🫶", "❤️", "🧡", "💛", "💚",
            "💙", "💜", "🖤", "🤍", "🔥", "✨", "🎉", "💯",
        ),
        EmojiCategory.OBJECTS to listOf(
            "⌨️", "🖨️", "📝", "📄", "📃", "✉️", "📨", "📬",
            "✒️", "🖊️", "🖋️", "✏️", "📌", "📎", "📚", "📖",
            "☕", "🍵", "🕯️", "🕰️", "⏰", "☎️", "📻", "📷",
            "🎵", "🎶", "🔔", "💡", "🔑", "🔒", "🧭", "🎯",
        ),
        EmojiCategory.SYMBOLS to listOf(
            "★", "☆", "✓", "✔", "✕", "✗", "→", "←",
            "↑", "↓", "↔", "↩", "§", "¶", "•", "◦",
            "◆", "◇", "■", "□", "▲", "▼", "♪", "♫",
            "∞", "≈", "≠", "±", "©", "®", "™", "°",
        ),
    )

    private val searchIndex: List<Pair<String, String>> = listOf(
        "smile happy joy laugh" to "😀",
        "laugh cry lol" to "😂",
        "love heart eyes" to "😍",
        "cool sunglasses" to "😎",
        "think hmm" to "🤔",
        "party celebrate" to "🥳",
        "sad tear cry" to "😭",
        "wink" to "😉",
        "ok thumbs up yes good" to "👍",
        "no thumbs down bad" to "👎",
        "clap bravo" to "👏",
        "wave hello bye hi" to "👋",
        "pray please thanks namaste" to "🙏",
        "write pen" to "✍️",
        "fire hot lit" to "🔥",
        "sparkle magic star" to "✨",
        "heart love" to "❤️",
        "keyboard type typewriter" to "⌨️",
        "coffee tea cup" to "☕",
        "bell ding ring" to "🔔",
        "mail letter email" to "✉️",
        "book read" to "📚",
        "music note" to "🎵",
        "clock time" to "🕰️",
        "check done yes" to "✓",
        "star" to "★",
        "arrow right" to "→",
        "arrow left" to "←",
        "key lock" to "🔑",
    )

    fun emojisForCategory(
        category: EmojiCategory,
        recents: List<String>,
        skinTone: String,
    ): List<String> {
        val raw = if (category == EmojiCategory.RECENTS) {
            recents.ifEmpty { byCategory[EmojiCategory.SMILEYS].orEmpty().take(16) }
        } else {
            byCategory[category].orEmpty()
        }
        return if (skinTone.isEmpty()) {
            raw
        } else {
            raw.map { emoji -> if (emoji in toneCapableHands) emoji + skinTone else emoji }
        }
    }

    fun search(query: String, skinTone: String): List<String> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emojisForCategory(EmojiCategory.SMILEYS, emptyList(), skinTone)
        val matched = searchIndex
            .filter { (keywords, _) -> keywords.contains(q) }
            .map { it.second }
            .distinct()
        return matched.map { if (skinTone.isNotEmpty() && it in toneCapableHands) it + skinTone else it }
    }
}
