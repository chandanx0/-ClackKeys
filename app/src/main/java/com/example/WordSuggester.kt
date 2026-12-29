package com.example

/**
 * 100% offline predictive word suggestion helper that formats results in the classic vintage bar
 * style: quoted literal word ("God") followed by top prefix completions (Goddess | Godfather).
 */
object WordSuggester {

    private val dictionary: List<String> = listOf(
        "about", "above", "across", "action", "actually", "address", "after", "again", "against",
        "almost", "already", "always", "amazing", "among", "amount", "animal", "another", "answer",
        "anyone", "anything", "anywhere", "appear", "around", "arrive", "article", "artist", "awesome",
        "back", "balance", "beautiful", "because", "become", "before", "begin", "behind", "believe",
        "benefit", "better", "between", "beyond", "birthday", "black", "board", "books", "border",
        "brass", "breakfast", "bright", "bring", "brother", "build", "building", "business", "button",
        "calendar", "camera", "cancel", "cannot", "capital", "capture", "career", "careful", "carriage",
        "carry", "center", "certain", "chance", "change", "chapter", "character", "check", "chrome",
        "circle", "classic", "clean", "clear", "click", "clipboard", "close", "coffee", "color",
        "comfort", "coming", "comment", "common", "company", "compare", "complete", "computer", "concept",
        "connect", "consider", "contact", "content", "continue", "control", "copy", "corner", "correct",
        "could", "country", "course", "cover", "craft", "create", "creative", "custom", "customer",
        "daily", "dance", "dark", "dashboard", "delete", "deliver", "design", "detail", "device",
        "dialog", "different", "digital", "direct", "discover", "display", "document", "dollar", "double",
        "draft", "drawer", "dream", "drive", "during", "dynamic",
        "early", "earth", "easily", "editor", "effect", "effort", "either", "electric", "elegant",
        "element", "email", "emoji", "enable", "energy", "engine", "engineer", "enjoy", "enough",
        "enter", "entire", "equal", "escape", "evening", "every", "everyone", "everything", "example",
        "excited", "expand", "expect", "experience", "export", "express",
        "fabric", "family", "famous", "faster", "favorite", "feature", "feedback", "feeling", "field",
        "figure", "filter", "final", "finish", "first", "floating", "focus", "follow", "folder",
        "forest", "forever", "forget", "format", "forward", "found", "frame", "friend", "friends",
        "front", "future",
        "gallery", "garden", "gather", "general", "gentle", "gesture", "given", "glass", "global",
        "globe", "goddess", "godfather", "golden", "good", "goodbye", "grace", "gradient", "great",
        "green", "ground", "group", "growth", "guide", "guitar",
        "habit", "handle", "happen", "happy", "hardware", "harmony", "health", "heart", "heavy",
        "hello", "helpful", "heritage", "hidden", "history", "holiday", "home", "honest", "hope",
        "horizon", "hotel", "hours", "house", "human", "hundred",
        "ideal", "image", "imagine", "import", "important", "improve", "include", "index", "india",
        "indian", "inked", "inner", "input", "inside", "inspire", "install", "instant", "instead",
        "interest", "interface", "internet", "invite", "ivory",
        "jacket", "journey", "judge", "just",
        "keep", "keyboard", "keycap", "keypad", "kitchen", "knife", "known",
        "label", "language", "large", "later", "latest", "launch", "layer", "layout", "leader",
        "learn", "leave", "legend", "length", "letter", "letters", "level", "lever", "levers",
        "library", "light", "limit", "linear", "listen", "little", "living", "local", "location",
        "logic", "london", "longer", "looking", "lovely", "lunch",
        "machine", "magic", "mailto", "maker", "manage", "manual", "margin", "market", "master",
        "match", "material", "matter", "maybe", "meaning", "measure", "mechanic", "mechanical", "media",
        "medium", "meeting", "member", "memory", "mention", "message", "metal", "metallic", "method",
        "middle", "midnight", "minimal", "mint", "minute", "mirror", "mobile", "model", "modern",
        "moment", "money", "month", "morning", "mother", "motion", "mountain", "movie", "music",
        "native", "nature", "nearly", "needed", "neither", "network", "never", "normal", "north",
        "noted", "notes", "nothing", "notice", "novel", "number", "numeric",
        "object", "office", "offline", "often", "online", "opacity", "opening", "opinion", "option",
        "orange", "order", "origin", "other", "others", "outside", "overall", "owner",
        "package", "page", "paint", "panel", "paper", "parent", "park", "partial", "partner",
        "party", "passage", "password", "pastel", "paste", "pattern", "pause", "peace", "pencil",
        "people", "perfect", "perform", "period", "permit", "person", "phone", "photo", "phrase",
        "picker", "picture", "piece", "pilot", "pinned", "pixel", "place", "plane", "planet",
        "plastic", "platform", "player", "please", "pocket", "point", "polish", "popular", "portal",
        "portrait", "position", "positive", "possible", "poster", "power", "practice", "prefer", "prepare",
        "present", "press", "pressed", "pretty", "preview", "primary", "print", "privacy", "private",
        "problem", "process", "product", "profile", "program", "project", "promise", "proper", "protect",
        "public", "publish", "purple", "purpose", "puzzle",
        "quality", "quarter", "question", "quick", "quickly", "quiet", "quite", "quote",
        "radio", "radius", "random", "range", "rapid", "rather", "rating", "reader", "ready",
        "really", "reason", "recent", "record", "reduce", "reflect", "region", "regular", "release",
        "relief", "remain", "remark", "remind", "remote", "remove", "render", "repeat", "replace",
        "reply", "report", "request", "require", "reset", "resize", "resolve", "respect", "respond",
        "result", "retro", "return", "reveal", "review", "rhythm", "ribbon", "right", "ripple",
        "river", "robot", "robust", "round", "route", "royal", "rubber", "ruler", "running",
        "safety", "sample", "scale", "scene", "schedule", "scheme", "school", "science", "screen",
        "script", "scroll", "search", "season", "second", "secret", "section", "secure", "select",
        "sender", "senior", "sense", "sensor", "sentence", "series", "serif", "serve", "service",
        "session", "setting", "settings", "shadow", "shape", "share", "sheet", "shield", "shift",
        "shine", "short", "shortcut", "should", "silver", "simple", "simply", "since", "single",
        "sketch", "sleep", "slider", "slightly", "slowly", "small", "smart", "smile", "smooth",
        "social", "socket", "software", "solid", "someone", "something", "sometimes", "sorry", "sound",
        "source", "space", "spacebar", "speak", "special", "speech", "speed", "spirit", "spring",
        "square", "stable", "stack", "stage", "stamp", "standard", "start", "state", "static",
        "status", "steel", "sticker", "still", "stone", "story", "stream", "street", "strength",
        "strike", "string", "strong", "studio", "style", "stylus", "subject", "submit", "subtle",
        "success", "sudden", "suggest", "summer", "sunday", "sunset", "supply", "support", "surface",
        "switch", "symbol", "system",
        "table", "tablet", "tactile", "taking", "target", "taste", "teach", "teacher", "temple",
        "terms", "thank", "thanks", "theme", "themes", "there", "these", "thing", "think",
        "third", "those", "though", "thought", "thread", "three", "through", "throw", "thumb",
        "ticket", "tight", "timber", "timing", "title", "today", "together", "tomorrow", "tonight",
        "toolbar", "topic", "total", "touch", "toward", "track", "trade", "train", "transfer",
        "travel", "trend", "trigger", "triple", "trust", "truth", "trying", "tunnel", "twenty",
        "typebar", "typed", "types", "typewriter", "typing",
        "under", "understand", "unique", "united", "unless", "unlike", "unlock", "update", "upload",
        "upper", "urban", "urgent", "usage", "useful", "using", "usual", "utility",
        "value", "values", "vector", "version", "versus", "vertical", "vibrate", "vibration", "video",
        "vintage", "virtual", "vision", "visual", "voice", "volume",
        "waiting", "walking", "wanted", "watch", "water", "wealth", "weather", "website", "weekend",
        "weight", "welcome", "western", "wheel", "where", "whether", "which", "while", "white",
        "whole", "whose", "widget", "width", "window", "winner", "winter", "within", "without",
        "wonder", "wooden", "word", "words", "worked", "worker", "working", "world", "worry",
        "worse", "worth", "would", "write", "writer", "writing", "written", "wrong",
        "yellow", "yesterday", "young", "yours", "youth",
    )

    private val defaultStarters = listOf("The", "Hello", "Thanks")

    fun suggest(currentWord: String): List<String> {
        val clean = currentWord.trim()
        if (clean.isEmpty()) return defaultStarters

        val lower = clean.lowercase()
        val isCapitalized = clean[0].isUpperCase()

        val completions = dictionary
            .asSequence()
            .filter { it.startsWith(lower) && it != lower }
            .take(4)
            .map { word -> if (isCapitalized) word.replaceFirstChar { it.uppercase() } else word }
            .toList()

        val literalSlot = "\"$clean\""
        val fallbackExtras = listOf(
            clean,
            clean.lowercase(),
            clean.replaceFirstChar { it.uppercase() },
        ).filter { it.lowercase() != lower }

        val merged = (listOf(literalSlot) + completions + fallbackExtras).distinct().take(3)
        return merged.ifEmpty { defaultStarters }
    }
}
