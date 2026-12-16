package com.psyberition.arcessa.data

/**
 * System > Import / Export (#72): the settings as a small JSON file the user saves or opens through the
 * system file picker. Pure (its own tiny JSON reader and writer), so it is unit tested on every flavor.
 *
 * Never in the file, and never changed by an import: the hidden apps list, the hidden-apps lock and PIN
 * (those live in their own preferences file, which is not read at all), any key that names a PIN or lock,
 * and the history. Rows of the other files that belong to a hidden app (its custom name, its tags) are left
 * out too, and an import keeps whatever is there for hidden apps.
 */
object SettingsBackup {
    const val FORMAT = "arcessa-settings"
    const val VERSION = 1
    const val MIME = "application/json"
    const val FILE_NAME = "arcessa-settings.json"

    /** Set once the user ticks "Don't show again" on the security notice. Never exported. */
    const val PREF_NOTICE_HIDDEN = "import_export_notice_hidden"

    /** The preferences files that hold settings. The hidden-apps lock file is deliberately not one of them. */
    const val MAIN = "arcessa"
    val FILES = listOf(MAIN, "arcessa_app_names", "arcessa_app_tags", "arcessa_tag_names")

    /** Files keyed by app: a hidden app's row is never exported or replaced. */
    private val APP_KEYED = setOf("arcessa_app_names", "arcessa_app_tags")

    /** Keys never exported or imported. */
    val EXCLUDED_KEYS = setOf(AppVisibilityStore.PREF_HIDDEN, HiddenAppsLock.LEGACY_PREF_DEVICE_LOCK, HistoryStore.PREF_HISTORY, PREF_NOTICE_HIDDEN)

    /** True for a key that must never leave the device or be overwritten: the excluded keys, and any key naming a PIN, lock, password or secret. */
    fun isProtected(key: String): Boolean {
        if (key in EXCLUDED_KEYS) return true
        val words = key.lowercase().split('_', '.', '-')
        return words.any { it == "pin" || it == "lock" || it == "password" || it == "secret" || it == "hidden" && words.contains("apps") && words.size == 2 }
    }

    sealed interface Value {
        data class B(val v: Boolean) : Value
        data class I(val v: Int) : Value
        data class L(val v: Long) : Value
        data class F(val v: Float) : Value
        data class S(val v: String) : Value
        data class Strings(val v: Set<String>) : Value

        companion object {
            /** A SharedPreferences value, or null for a type that isn't stored. */
            fun of(raw: Any?): Value? = when (raw) {
                is Boolean -> B(raw)
                is Int -> I(raw)
                is Long -> L(raw)
                is Float -> F(raw)
                is String -> S(raw)
                is Set<*> -> Strings(raw.filterIsInstance<String>().toSet())
                else -> null
            }
        }
    }

    data class Backup(val appVersion: String, val files: Map<String, Map<String, Value>>)

    /**
     * Border (#75): the one-time migration turns a missing [SurfaceStyle.PREF_BORDER] on for a saved Transparent
     * style. So a file always carries the Border its settings show (a missing one is written as the migration
     * would settle it), and an import always leaves Border saved, so the migration never runs on it again and
     * can't flip it. A Border in the file always wins; a missing one is settled from the file's own style,
     * as the old version the file came from would have shown it.
     */

    /** What [file] exports from its current [all] values, given the [hidden] app keys. */
    fun exportable(file: String, all: Map<String, Value>, hidden: Set<String>): Map<String, Value> {
        val out = all.filterKeys { key -> !isProtected(key) && !(file in APP_KEYED && key in hidden) }
            .mapValues { (key, value) -> if (file == MAIN) stripHidden(key, value, hidden) else value }
        if (file != MAIN || out[SurfaceStyle.PREF_BORDER] is Value.B) return out
        return out + (SurfaceStyle.PREF_BORDER to Value.B(SurfaceStyle.migrateBorder(null, (out[PREF_SURFACE_STYLE] as? Value.S)?.v)))
    }

    /** The key of the app-wide Surface style, which the Border migration looks at. */
    private const val PREF_SURFACE_STYLE = "surface_style"

    /** The history exclusion list may name hidden apps; they are left out of the file. */
    private fun stripHidden(key: String, value: Value, hidden: Set<String>): Value =
        if (key == AppVisibilityStore.PREF_EXCLUDED && value is Value.S) Value.S(AppVisibility.encode(AppVisibility.decode(value.v) - hidden)) else value

    /**
     * The writes that turn [current] into the backup's [incoming] for [file]: every value from the file is
     * set, and any other setting is removed (back to its default), except protected keys and hidden apps'
     * rows, which stay exactly as they are. null = remove. A hidden app's history exclusion is kept.
     */
    fun plan(file: String, current: Map<String, Value>, incoming: Map<String, Value>, hidden: Set<String>): Map<String, Value?> {
        fun keep(key: String) = isProtected(key) || (file in APP_KEYED && key in hidden)
        val out = LinkedHashMap<String, Value?>()
        for (key in current.keys) if (!keep(key) && key !in incoming) out[key] = null
        for ((key, value) in incoming) {
            if (keep(key)) continue
            out[key] = if (file == MAIN && key == AppVisibilityStore.PREF_EXCLUDED && value is Value.S) {
                val keptHidden = (current[key] as? Value.S)?.let { AppVisibility.decode(it.v) }.orEmpty() intersect hidden
                Value.S(AppVisibility.encode(AppVisibility.decode(value.v) - hidden + keptHidden))
            } else value
        }
        if (file != MAIN || out[SurfaceStyle.PREF_BORDER] is Value.B) return out
        // No Border in the file (or not a yes/no): settle it from the file's style and save it, so it's never "missing".
        return out + (SurfaceStyle.PREF_BORDER to Value.B(SurfaceStyle.migrateBorder(null, (incoming[PREF_SURFACE_STYLE] as? Value.S)?.v)))
    }

    // ---- JSON ----

    fun encode(backup: Backup): String {
        val sb = StringBuilder()
        sb.append("{\n  \"format\": ").append(quote(FORMAT))
        sb.append(",\n  \"version\": ").append(VERSION)
        sb.append(",\n  \"appVersion\": ").append(quote(backup.appVersion))
        sb.append(",\n  \"files\": {")
        backup.files.entries.forEachIndexed { fi, (file, values) ->
            if (fi > 0) sb.append(',')
            sb.append("\n    ").append(quote(file)).append(": {")
            values.entries.sortedBy { it.key }.forEachIndexed { i, (key, value) ->
                if (i > 0) sb.append(',')
                sb.append("\n      ").append(quote(key)).append(": ").append(encodeValue(value))
            }
            sb.append(if (values.isEmpty()) "}" else "\n    }")
        }
        sb.append("\n  }\n}\n")
        return sb.toString()
    }

    private fun encodeValue(value: Value): String = when (value) {
        is Value.B -> "{\"t\": \"b\", \"v\": " + value.v + "}"
        is Value.I -> "{\"t\": \"i\", \"v\": " + value.v + "}"
        is Value.L -> "{\"t\": \"l\", \"v\": " + value.v + "}"
        is Value.F -> "{\"t\": \"f\", \"v\": " + value.v + "}"
        is Value.S -> "{\"t\": \"s\", \"v\": " + quote(value.v) + "}"
        is Value.Strings -> "{\"t\": \"set\", \"v\": [" + value.v.sorted().joinToString(", ") { quote(it) } + "]}"
    }

    private fun quote(s: String): String {
        val sb = StringBuilder("\"")
        for (c in s) when {
            c == '"' -> sb.append("\\\"")
            c == '\\' -> sb.append("\\\\")
            c == '\n' -> sb.append("\\n")
            c == '\r' -> sb.append("\\r")
            c == '\t' -> sb.append("\\t")
            c < ' ' -> sb.append(String.format("\\u%04x", c.code))
            else -> sb.append(c)
        }
        return sb.append('"').toString()
    }

    /** The backup in [text], or null when it isn't an Arcessa settings file this version can read. */
    fun decode(text: String): Backup? = try {
        decodeOrNull(text)
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun decodeOrNull(text: String): Backup? {
        val root = Json(text).parse() as? Map<*, *> ?: return null
        if (root["format"] != FORMAT) return null
        val version = (root["version"] as? Number)?.toInt() ?: return null
        if (version > VERSION) return null
        val files = root["files"] as? Map<*, *> ?: return null
        return Backup(
            appVersion = root["appVersion"] as? String ?: "",
            files = files.entries.mapNotNull { (file, values) ->
                val name = file as? String ?: return@mapNotNull null
                if (name !in FILES) return@mapNotNull null
                val map = values as? Map<*, *> ?: return null
                // A value this version can't read refuses the whole file, so a damaged file never applies in part.
                name to map.entries.associate { (k, v) ->
                    val key = k as? String ?: return null
                    key to (decodeValue(v) ?: return null)
                }
            }.toMap(),
        )
    }

    private fun decodeValue(raw: Any?): Value? {
        val obj = raw as? Map<*, *> ?: return null
        val v = obj["v"]
        return when (obj["t"]) {
            "b" -> (v as? Boolean)?.let { Value.B(it) }
            "i" -> (v as? Number)?.let { Value.I(it.toInt()) }
            "l" -> (v as? Number)?.let { Value.L(it.toLong()) }
            "f" -> (v as? Number)?.let { Value.F(it.toFloat()) }
            "s" -> (v as? String)?.let { Value.S(it) }
            "set" -> (v as? List<*>)?.let { list -> Value.Strings(list.filterIsInstance<String>().toSet()) }
            else -> null
        }
    }

    /** A minimal JSON reader: objects, arrays, strings, numbers, booleans and null. Throws IllegalArgumentException on bad input. */
    private class Json(private val s: String) {
        private var i = 0

        fun parse(): Any? {
            val v = value()
            ws()
            require(i == s.length) { "trailing data" }
            return v
        }

        private fun ws() { while (i < s.length && s[i].isWhitespace()) i++ }

        private fun value(): Any? {
            ws()
            require(i < s.length) { "unexpected end" }
            return when (val c = s[i]) {
                '{' -> obj()
                '[' -> arr()
                '"' -> str()
                't' -> lit("true", true)
                'f' -> lit("false", false)
                'n' -> lit("null", null)
                else -> if (c == '-' || c.isDigit()) num() else throw IllegalArgumentException("bad value")
            }
        }

        private fun lit(word: String, v: Any?): Any? {
            require(s.startsWith(word, i)) { "bad literal" }
            i += word.length
            return v
        }

        private fun obj(): Map<String, Any?> {
            val out = LinkedHashMap<String, Any?>()
            i++
            ws()
            if (i < s.length && s[i] == '}') { i++; return out }
            while (true) {
                ws()
                require(i < s.length && s[i] == '"') { "key expected" }
                val k = str()
                ws()
                require(i < s.length && s[i] == ':') { "colon expected" }
                i++
                out[k] = value()
                ws()
                require(i < s.length) { "unexpected end" }
                if (s[i] == ',') { i++; continue }
                require(s[i] == '}') { "brace expected" }
                i++
                return out
            }
        }

        private fun arr(): List<Any?> {
            val out = ArrayList<Any?>()
            i++
            ws()
            if (i < s.length && s[i] == ']') { i++; return out }
            while (true) {
                out += value()
                ws()
                require(i < s.length) { "unexpected end" }
                if (s[i] == ',') { i++; continue }
                require(s[i] == ']') { "bracket expected" }
                i++
                return out
            }
        }

        private fun str(): String {
            i++
            val sb = StringBuilder()
            while (true) {
                require(i < s.length) { "unterminated string" }
                val c = s[i++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        require(i < s.length) { "bad escape" }
                        when (val e = s[i++]) {
                            '"', '\\', '/' -> sb.append(e)
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000c')
                            'u' -> {
                                require(i + 4 <= s.length) { "bad unicode" }
                                sb.append(s.substring(i, i + 4).toInt(16).toChar())
                                i += 4
                            }
                            else -> throw IllegalArgumentException("bad escape")
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        private fun num(): Number {
            val start = i
            while (i < s.length && (s[i].isDigit() || s[i] in "+-.eE")) i++
            val t = s.substring(start, i)
            return if (t.any { it in ".eE" }) t.toDouble() else t.toLong()
        }
    }
}
