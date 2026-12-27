package tcuongdz.neko.record.i18n

import android.content.Context
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.Executors

/**
 * Online fallback for text that has no hand-written entry in [Bundled].
 *
 * This follows the Neko Archive website: it asks the free Google Translate
 * endpoint, asks each string only once, and keeps the answer in a cache. On the
 * phone the cache sits on disk, so a translated screen shows at once the next
 * time it opens. Requests run in the background, in small batches.
 *
 * Only text with at least two letters is sent. Links, file paths and @handles
 * stay as they are. After a network error the app waits one minute.
 */
internal object OnlineTranslator {

    private const val PREFS = "i18n_online"
    private const val CACHE_KEY = "cache_v1"
    private const val SEPARATOR = "\n###999###\n"
    private const val BATCH_SIZE = 16
    private const val MAX_ENTRIES_PER_LANGUAGE = 2000
    private const val RETRY_DELAY_MS = 60_000L
    private const val DEBOUNCE_MS = 250L
    private const val FLUSH_DELAY_MS = 1_500L

    private val lock = Any()
    private val cache = HashMap<String, LinkedHashMap<String, String>>()
    private val pending = LinkedHashMap<String, LinkedHashSet<String>>()
    private val sent = HashSet<String>()

    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "neko-translate").apply { isDaemon = true }
    }

    private var prefs: SharedPreferences? = null
    private var pumping = false
    private var working = false
    private var flushQueued = false
    private var retryAt = 0L

    /** Reads the saved cache once; later calls do nothing. */
    fun init(context: Context) {
        if (prefs != null) return
        val store = context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs = store
        readCache(store.getString(CACHE_KEY, null))
    }

    /** The saved translation, or null when there is none yet. */
    fun cached(lang: String, text: String): String? {
        val key = text.trim()
        if (key.isEmpty()) return null
        synchronized(lock) { return cache[lang]?.get(key) }
    }

    /** Asks for a translation in the background. Safe to call often. */
    fun request(lang: String, text: String) {
        val key = text.trim()
        if (!worthSending(key)) return
        if (System.currentTimeMillis() < retryAt) return
        synchronized(lock) {
            if (cache[lang]?.containsKey(key) == true) return
            if (!sent.add(lang + '\u0000' + key)) return
            pending.getOrPut(lang) { LinkedHashSet() }.add(key)
            if (pumping) return
            pumping = true
        }
        main.postDelayed({ pump() }, DEBOUNCE_MS)
    }

    // ------------------------------------------------------------- internals

    private fun pump() {
        val batch: Pair<String, List<String>>
        synchronized(lock) {
            pumping = false
            if (working) return
            val entry = pending.entries.firstOrNull { it.value.isNotEmpty() } ?: return
            val texts = ArrayList<String>(BATCH_SIZE)
            val iterator = entry.value.iterator()
            while (iterator.hasNext() && texts.size < BATCH_SIZE) {
                texts.add(iterator.next())
                iterator.remove()
            }
            if (entry.value.isEmpty()) pending.remove(entry.key)
            working = true
            batch = entry.key to texts
        }
        worker.execute { runBatch(batch.first, batch.second) }
    }

    private fun runBatch(lang: String, texts: List<String>) {
        val answer = runCatching { ask(lang, texts) }
        synchronized(lock) { working = false }
        if (answer.isSuccess) {
            save(lang, texts, answer.getOrDefault(emptyList()))
        } else {
            retryAt = System.currentTimeMillis() + RETRY_DELAY_MS
            synchronized(lock) {
                texts.forEach { sent.remove(lang + '\u0000' + it) }
            }
        }
        scheduleFlush()
        val more = synchronized(lock) { pending.any { it.value.isNotEmpty() } }
        if (more) main.postDelayed({ pump() }, 120L)
    }

    private fun save(lang: String, texts: List<String>, found: List<String>) {
        synchronized(lock) {
            val map = cache.getOrPut(lang) { LinkedHashMap() }
            texts.forEachIndexed { index, source ->
                // An empty answer is stored as the source text, so the app does
                // not ask for the same string again on every redraw.
                map[source] = found.getOrNull(index)?.trim().orEmpty().ifEmpty { source }
            }
            while (map.size > MAX_ENTRIES_PER_LANGUAGE) {
                val oldest = map.keys.firstOrNull() ?: break
                map.remove(oldest)
            }
        }
        main.post { Translator.onRemoteText() }
    }

    private fun ask(lang: String, texts: List<String>): List<String> {
        if (texts.isEmpty()) return emptyList()
        val code = googleCode(lang)
        val body = call(code, texts.joinToString(SEPARATOR))
        val whole = parse(body)
        if (texts.size == 1) return listOf(whole.trim().ifEmpty { texts[0] })
        val parts = whole.split(Regex("\\s*###999###\\s*"))
        if (parts.size == texts.size) {
            return parts.mapIndexed { index, part -> part.trim().ifEmpty { texts[index] } }
        }
        // The endpoint merged or split the batch; ask one by one instead.
        return texts.map { source ->
            runCatching { parse(call(code, source)).trim().ifEmpty { source } }
                .getOrDefault(source)
        }
    }

    private fun call(code: String, text: String): String {
        val url = URL(
            "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=" +
                URLEncoder.encode(code, "UTF-8") +
                "&dt=t&q=" + URLEncoder.encode(text, "UTF-8")
        )
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 6_000
            connection.readTimeout = 6_000
            connection.setRequestProperty("User-Agent", "NekoRecord")
            val status = connection.responseCode
            if (status !in 200..299) throw IllegalStateException("HTTP $status")
            return connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }

    private fun parse(body: String): String {
        val root = JSONArray(body)
        val segments = root.optJSONArray(0) ?: return ""
        val out = StringBuilder()
        for (index in 0 until segments.length()) {
            val segment = segments.optJSONArray(index) ?: continue
            out.append(segment.optString(0, ""))
        }
        return out.toString()
    }

    private fun googleCode(lang: String): String = when (lang) {
        "zh" -> "zh-CN"
        else -> lang
    }

    /** Skips text that should stay as written. */
    private fun worthSending(text: String): Boolean {
        if (text.length < 2 || text.length > 400) return false
        if (text.count { it.isLetter() } < 2) return false
        if (text.contains("://")) return false
        if (text.startsWith("/") || text.startsWith("@")) return false
        if (!text.contains(' ')) {
            // One long token is a package name, a token or a code, not a sentence.
            if (text.count { it.isLetterOrDigit() } > 28) return false
        }
        return true
    }

    // ---------------------------------------------------------- disk cache

    private fun readCache(raw: String?) {
        if (raw.isNullOrBlank()) return
        runCatching {
            val root = JSONObject(raw)
            synchronized(lock) {
                for (lang in root.keys()) {
                    val entries = root.optJSONObject(lang) ?: continue
                    val map = LinkedHashMap<String, String>()
                    for (key in entries.keys()) map[key] = entries.optString(key, "")
                    if (map.isNotEmpty()) cache[lang] = map
                }
            }
        }
    }

    private fun scheduleFlush() {
        synchronized(lock) {
            if (flushQueued) return
            flushQueued = true
        }
        main.postDelayed({ flush() }, FLUSH_DELAY_MS)
    }

    private fun flush() {
        val store = prefs
        val raw = synchronized(lock) {
            flushQueued = false
            val root = JSONObject()
            for ((lang, map) in cache) {
                val entries = JSONObject()
                for ((source, target) in map) entries.put(source, target)
                root.put(lang, entries)
            }
            root.toString()
        }
        if (store == null) return
        runCatching { store.edit().putString(CACHE_KEY, raw).apply() }
    }
}
