package com.antigravity.chinesechange.plugins.l10n

import com.antigravity.chinesechange.core.model.LanguagePackMode
import java.util.Locale

class DictionaryEngine(
    private val builtinMap: Map<String, String> = emptyMap(),
    private val customPackMaps: List<Map<String, String>> = emptyList(),
    private val userOverrides: Map<String, String> = emptyMap(),
    private val languageMode: LanguagePackMode = LanguagePackMode.ZH_CN
) {

    private val exactLookup: Map<String, String>
    private val normalizedLookup: Map<String, String>

    init {
        val exact = HashMap<String, String>(builtinMap.size + 128)
        val normalized = HashMap<String, String>(builtinMap.size + 128)

        fun putLayer(layer: Map<String, String>) {
            for ((k, v) in layer) {
                val cleanKey = k.trim()
                val cleanVal = v.trim()
                if (cleanKey.isEmpty() || cleanVal.isEmpty()) continue
                exact[cleanKey] = cleanVal
                normalized[normalizeKey(cleanKey)] = cleanVal
            }
        }

        // Priority: built-in < custom imported packs < user manual overrides
        putLayer(builtinMap)
        for (pack in customPackMaps) {
            putLayer(pack)
        }
        putLayer(userOverrides)

        exactLookup = exact
        normalizedLookup = normalized
    }

    fun translate(raw: String): String? {
        val text = raw.trim()
        if (text.isEmpty()) return null
        if (isImmuneText(text)) return null

        // 1. Exact lookup
        exactLookup[text]?.let { return it }

        // 2. Normalized whitespace + case-insensitive lookup
        val collapsed = collapseSpaces(text)
        exactLookup[collapsed]?.let { return it }
        normalizedLookup[normalizeKey(collapsed)]?.let { return it }

        // 3. Dynamic counting and relative time rules
        translateDynamicRule(collapsed)?.let { return it }

        return null
    }

    fun isImmuneText(raw: String): Boolean {
        val text = raw.trim()
        if (text.isEmpty()) return true

        // Already contains CJK characters -> never double-translate or corrupt
        if (CJK_REGEX.containsMatchIn(text)) return true

        // Pure numbers, whitespace, or punctuation
        if (ONLY_NUM_PUNCT_REGEX.matches(text)) return true

        // URLs or emails
        if (URL_REGEX.containsMatchIn(text) || EMAIL_REGEX.matches(text)) return true

        // File paths (Unix, Windows, or relative source path with extension)
        if (FILE_PATH_REGEX.containsMatchIn(text) && !text.contains(" ")) return true
        if (WINDOWS_PATH_REGEX.containsMatchIn(text)) return true

        // Unified diff lines or hunk headers
        if (DIFF_HEADER_REGEX.containsMatchIn(text)) return true
        if ((text.startsWith("+ ") || text.startsWith("- ")) && CODE_TOKEN_REGEX.containsMatchIn(text)) {
            return true
        }

        // Shell / CLI commands
        if (CLI_COMMAND_REGEX.matches(text)) return true

        // Stack traces
        if (STACK_TRACE_REGEX.matches(text)) return true

        // JSON / XML / HTML snippets
        if ((text.startsWith("{") && text.endsWith("}")) ||
            (text.startsWith("[") && text.endsWith("]")) ||
            (text.startsWith("<") && text.endsWith(">") && text.length > 3)
        ) {
            return true
        }

        // Hex commit hashes / UUIDs
        if (HEX_HASH_REGEX.matches(text) || UUID_REGEX.matches(text)) return true

        // Single identifier in snake_case, camelCase, or dotted symbol form
        if (!text.contains(" ") && IDENTIFIER_REGEX.matches(text)) return true

        // Multi-line code snippets
        if (text.contains('\n') && CODE_TOKEN_REGEX.containsMatchIn(text)) return true

        // Code syntax lines with braces/semicolons/arrows
        if (STRONG_CODE_LINE_REGEX.containsMatchIn(text)) return true

        return false
    }

    fun shouldSniff(raw: String): Boolean {
        val text = collapseSpaces(raw.trim())
        if (text.length < 2 || text.length > 80) return false
        if (isImmuneText(text)) return false
        if (!ASCII_LETTER_REGEX.containsMatchIn(text)) return false
        if (translate(text) != null) return false
        return true
    }

    private fun translateDynamicRule(text: String): String? {
        val isTw = languageMode == LanguagePackMode.ZH_TW

        FILES_CHANGED_REGEX.matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return if (isTw) "已變更 $n 個檔案" else "已更改 $n 个文件"
        }

        LINES_REGEX.matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return "$n 行"
        }

        STEP_OF_REGEX.matchEntire(text)?.let { m ->
            val cur = m.groupValues[1]
            val total = m.groupValues[2]
            return if (isTw) "第 $cur / $total 步" else "第 $cur / $total 步"
        }

        AGO_FULL_REGEX.matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            val unit = m.groupValues[2].lowercase(Locale.ROOT)
            val zhUnit = when {
                unit.startsWith("sec") -> "秒前"
                unit.startsWith("min") -> if (isTw) "分鐘前" else "分钟前"
                unit.startsWith("hour") -> if (isTw) "小時前" else "小时前"
                unit.startsWith("day") -> "天前"
                unit.startsWith("week") -> if (isTw) "週前" else "周前"
                else -> return@let
            }
            return "$n $zhUnit"
        }

        AGO_SHORT_REGEX.matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            val unit = m.groupValues[2].lowercase(Locale.ROOT)
            val zhUnit = when (unit) {
                "s" -> "秒前"
                "m" -> if (isTw) "分鐘前" else "分钟前"
                "h" -> if (isTw) "小時前" else "小时前"
                "d" -> "天前"
                "w" -> if (isTw) "週前" else "周前"
                else -> return@let
            }
            return "$n $zhUnit"
        }

        DURATION_SHORT_REGEX.matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            val unit = m.groupValues[2].lowercase(Locale.ROOT)
            val zhUnit = when (unit) {
                "ms" -> "毫秒"
                "s" -> "秒"
                "m" -> if (isTw) "分鐘" else "分钟"
                "h" -> if (isTw) "小時" else "小时"
                else -> return@let
            }
            return "$n $zhUnit"
        }

        ITEMS_COUNT_REGEX.matchEntire(text)?.let { m ->
            val n = m.groupValues[1]
            return if (isTw) "$n 個項目" else "$n 个项目"
        }

        return null
    }

    companion object {
        private val CJK_REGEX = Regex("[\\u4E00-\\u9FFF\\u3040-\\u30FF\\uAC00-\\uD7AF]")
        private val ONLY_NUM_PUNCT_REGEX = Regex("^[\\d\\s\\p{P}\\p{S}]+$")
        private val ASCII_LETTER_REGEX = Regex("[A-Za-z]")
        private val MULTI_SPACE_REGEX = Regex("\\s+")

        private val URL_REGEX = Regex("^(https?|ftp|file|ssh)://\\S+", RegexOption.IGNORE_CASE)
        private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
        private val FILE_PATH_REGEX = Regex(
            "(^/[\\w./\\-]+$)|(^[\\w./\\-]+\\.(kt|kts|java|js|mjs|ts|tsx|jsx|py|go|rs|json|xml|yml|yaml|md|gradle|sh|ps1|css|html)$)",
            RegexOption.IGNORE_CASE
        )
        private val WINDOWS_PATH_REGEX = Regex("^[A-Za-z]:\\\\[^\\s]*")
        private val DIFF_HEADER_REGEX = Regex("^(diff --git |@@\\s*-\\d+.*@@|index [0-9a-f]+\\.\\.[0-9a-f]+|--- [a-z]/|\\+\\+\\+ [a-z]/)")
        private val CLI_COMMAND_REGEX = Regex(
            "^(\\$\\s+)?(git|npm|pnpm|yarn|node|python|python3|pip|adb|gradle|\\./gradlew|curl|wget|docker|kubectl|ls|cd|cat|rm|cp|mv|mkdir|chmod|echo|ssh|gh)\\s+.+",
            RegexOption.IGNORE_CASE
        )
        private val STACK_TRACE_REGEX = Regex("^at\\s+[a-zA-Z0-9_.$]+\\([^)]*\\)$")
        private val HEX_HASH_REGEX = Regex("^[0-9a-fA-F]{7,64}$")
        private val UUID_REGEX = Regex(
            "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"
        )
        private val IDENTIFIER_REGEX = Regex(
            "^([a-z]+_[a-z0-9_]+|[a-z][a-z0-9]*[A-Z][A-Za-z0-9]*|[a-zA-Z_][\\w]*\\.[a-zA-Z_][\\w.]*|[a-zA-Z_][\\w]*\\(\\))$"
        )
        private val CODE_TOKEN_REGEX = Regex("(\\b(fun|val|var|const|let|def|class|import|export|return|if|else|for|while|function)\\b|=>|->|==|!=|===|\\{|\\}|;)")
        private val STRONG_CODE_LINE_REGEX = Regex("(^\\s*(fun|val|var|const|let|def|class|import|return)\\s+\\w+|\\{\\s*$|\\}\\s*;|=>|->|::)")

        private val FILES_CHANGED_REGEX = Regex("^(\\d+)\\s+files?\\s+changed$", RegexOption.IGNORE_CASE)
        private val LINES_REGEX = Regex("^(\\d+)\\s+lines?$", RegexOption.IGNORE_CASE)
        private val STEP_OF_REGEX = Regex("^Step\\s+(\\d+)\\s+of\\s+(\\d+)$", RegexOption.IGNORE_CASE)
        private val AGO_FULL_REGEX = Regex("^(\\d+)\\s+(seconds?|minutes?|hours?|days?|weeks?)\\s+ago$", RegexOption.IGNORE_CASE)
        private val AGO_SHORT_REGEX = Regex("^(\\d+)([smhdw])\\s+ago$", RegexOption.IGNORE_CASE)
        private val DURATION_SHORT_REGEX = Regex("^(\\d+)(ms|[smh])$", RegexOption.IGNORE_CASE)
        private val ITEMS_COUNT_REGEX = Regex("^(\\d+)\\s+items?$", RegexOption.IGNORE_CASE)

        fun collapseSpaces(value: String): String = MULTI_SPACE_REGEX.replace(value, " ").trim()

        fun normalizeKey(value: String): String {
            return collapseSpaces(value)
                .lowercase(Locale.ROOT)
                .replace("…", "...")
                .removeSuffix("...")
                .trim()
        }
    }
}
