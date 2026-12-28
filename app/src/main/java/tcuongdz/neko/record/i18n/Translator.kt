package tcuongdz.neko.record.i18n

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * Shows the screen text in the language chosen in Settings. Vietnamese is the
 * source text.
 *
 * Two layers, like the Neko Archive website: first the hand-written table in
 * [Bundled], then [OnlineTranslator] for text the table does not have. The
 * online layer needs internet and keeps its answers on disk.
 */
object Translator {
    /** Language code now shown. "vi" means the original text. */
    var target by mutableStateOf("vi")
        private set

    /** Changes each time the language changes, so the screen redraws. */
    var version by mutableIntStateOf(0)
        private set

    /** Kept for the settings screen; bundled translations need no download. */
    var status by mutableStateOf("")
        private set

    /** Every language from the Neko Archive website, source first. */
    fun languages(): List<WorldLanguage> = WorldLanguages

    /** Finds a language by code; null when the code is not in the catalog. */
    fun language(code: String): WorldLanguage? =
        WorldLanguages.firstOrNull { it.code == code }

    fun init(context: Context) {
        OnlineTranslator.init(context)
    }

    /** Called on the main thread when an online translation arrives. */
    fun onRemoteText() {
        version++
    }

    /** "system" follows the phone, otherwise a language code. */
    fun resolve(setting: String): String {
        if (setting != "system") return if (setting in supported) setting else "en"
        val locale = Locale.getDefault()
        val tag = locale.toLanguageTag()
        WorldLanguages.firstOrNull { it.code.equals(tag, ignoreCase = true) }
            ?.let { return it.code }
        if (tag.startsWith("zh")) {
            val traditional = tag.contains("Hant") || tag.contains("TW") ||
                tag.contains("HK") || tag.contains("MO")
            return if (traditional) "zh-TW" else "zh-CN"
        }
        val lang = locale.language
        return WorldLanguages.firstOrNull { it.code.substringBefore('-') == lang }?.code
            ?: "en"
    }

    fun setLanguage(setting: String) {
        val code = resolve(setting)
        if (code == target) return
        target = code
        version++
        // A language without hand-written text warms its cache in the
        // background, like the website translating the whole page.
        if (bundledIndex[code] == null) OnlineTranslator.prefetch(code, Bundled.keys)
    }

    /** Text to show now. Falls back to the original when there is no entry. */
    fun tr(text: String): String {
        @Suppress("UNUSED_VARIABLE") val v = version // subscribe this composition
        if (target == "vi" || text.length < 2) return text
        val index = bundledIndex[target]
        if (index != null) {
            (Bundled[text] ?: BundledMore[text])?.let { return it[index] }
            templated(text, index)?.let { return it }
            if (text.any { it.isDigit() }) {
                val hit = digits.replace(text, "#").let { Bundled[it] ?: BundledMore[it] }
                if (hit != null) {
                    val numbers = digits.findAll(text).map { it.value }.toList()
                    var i = 0
                    return buildString {
                        for (c in hit[index]) {
                            if (c == '#' && i < numbers.size) append(numbers[i++]) else append(c)
                        }
                    }
                }
            }
        }
        // Not written by hand: use the online cache, and ask when it is new.
        OnlineTranslator.cached(target, text)?.let { return it }
        OnlineTranslator.request(target, text)
        return text
    }

    /** Entries whose key has "{}" for a runtime value, longest first so the most exact one wins. */
    private val templates: List<Pair<Regex, Tr>> by lazy {
        (Bundled + BundledMore).filterKeys { "{}" in it }
            .entries.sortedByDescending { it.key.length }
            .map { (key, tr) ->
                val pattern = key.split("{}").joinToString("(.+?)") { Regex.escape(it) }
                Regex(pattern, RegexOption.DOT_MATCHES_ALL) to tr
            }
    }
    private val templateCache = java.util.concurrent.ConcurrentHashMap<String, String>()

    /** Translates text that contains a runtime value, e.g. "Bước 2/5" or "Tải lỗi: timeout". */
    private fun templated(text: String, index: Int): String? {
        val cacheKey = "$index|$text"
        templateCache[cacheKey]?.let { return it.takeIf { r -> r.isNotEmpty() } }
        for ((re, tr) in templates) {
            val m = re.matchEntire(text) ?: continue
            val values = m.groupValues.drop(1)
            var i = 0
            val out = tr[index].split("{}").joinToString("") { it }.let { _ ->
                buildString {
                    val parts = tr[index].split("{}")
                    for ((n, part) in parts.withIndex()) {
                        append(part)
                        if (n < parts.size - 1) append(values.getOrElse(i++) { "" })
                    }
                }
            }
            templateCache[cacheKey] = out
            return out
        }
        templateCache[cacheKey] = ""
        return null
    }

    private val supported = WorldLanguages.map { it.code }.toSet()
    private val bundledIndex = mapOf("en" to 0, "ja" to 1, "ko" to 2, "zh" to 3, "zh-CN" to 3)
    private val digits = Regex("\\d+")
}
