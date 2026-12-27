package tcuongdz.neko.record.i18n

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator as MlTranslator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Translates the screen text on the phone with Google ML Kit (neural machine
 * translation, offline after a one-time model download). The app text is
 * written in Vietnamese (a few English words), so Vietnamese is the source.
 */
object Translator {
    /** Language code now shown. "vi" means the original text, no translation. */
    var target by mutableStateOf("vi")
        private set

    /** Changes each time new translations arrive, so the screen redraws. */
    var version by mutableIntStateOf(0)
        private set

    /** Short message about the model download, empty when idle. */
    var status by mutableStateOf("")
        private set

    private lateinit var app: Context
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val cache = ConcurrentHashMap<String, String>()
    private val pending = ConcurrentHashMap.newKeySet<String>()
    private var queue = Channel<String>(Channel.UNLIMITED)
    private var job: Job? = null
    @Volatile private var dirty = false
    private val vi = Regex("[ạảãàáâăằắẳẵặẹẻẽèéêềếểễệỉĩìíịọỏõòóôồốổỗộơờớởỡợụủũùúưừứửữựỳýỷỹỵđĐ]")
    private val digits = Regex("\\d+")

    fun init(context: Context) {
        if (!::app.isInitialized) app = context.applicationContext
    }

    /** Every language ML Kit can translate to, with its own name. */
    fun languages(): List<Pair<String, String>> =
        (TranslateLanguage.getAllLanguages() + "vi").distinct().map { code ->
            val loc = Locale.forLanguageTag(code)
            code to loc.getDisplayName(loc).replaceFirstChar { it.uppercase(loc) }
        }.sortedBy { it.second.lowercase() }

    /** "system" follows the phone, otherwise a language code. */
    fun resolve(setting: String): String {
        if (setting != "system") return setting
        val tag = Locale.getDefault().toLanguageTag()
        return TranslateLanguage.fromLanguageTag(tag)
            ?: TranslateLanguage.fromLanguageTag(Locale.getDefault().language)
            ?: "en"
    }

    fun setLanguage(setting: String) {
        val code = resolve(setting)
        if (code == target && job != null) return
        job?.cancel()
        target = code
        cache.clear()
        pending.clear()
        status = ""
        queue = Channel(Channel.UNLIMITED)
        if (code == "vi") {
            job = scope.launch { }
            version++
            return
        }
        loadCache(code)
        version++
        val q = queue
        job = scope.launch { work(code, q) }
    }

    /** Text to show now. Returns the original until its translation is ready. */
    fun tr(text: String): String {
        @Suppress("UNUSED_VARIABLE") val v = version // subscribe this composition
        if (target == "vi" || text.length < 2 || text.none { it.isLetter() }) return text
        if (text.startsWith("http") || '@' in text && ' ' !in text) return text
        val numbers = if ('#' in text) emptyList() else digits.findAll(text).map { it.value }.toList()
        val template = if (numbers.isEmpty()) text else digits.replace(text, "#")
        val src = if (vi.containsMatchIn(template)) "vi" else "en"
        if (src == target) return text
        val hit = cache[template]
        if (hit != null) {
            if (numbers.isEmpty()) return hit
            if (hit.count { it == '#' } != numbers.size) return text
            var i = 0
            return hit.map { if (it == '#') numbers[i++] else it.toString() }.joinToString("")
        }
        if (template.any { it.isLetter() } && pending.add(template)) queue.trySend(template)
        return text
    }

    private suspend fun work(code: String, q: Channel<String>) {
        val clients = HashMap<String, MlTranslator>()
        val ready = HashSet<String>()
        var lastSave = 0L
        val ticker = scope.launch {
            while (true) {
                delay(300)
                if (dirty) {
                    dirty = false
                    version++
                }
            }
        }
        try {
            for (text in q) {
                val src = if (vi.containsMatchIn(text)) "vi" else "en"
                val client = clients.getOrPut(src) {
                    Translation.getClient(
                        TranslatorOptions.Builder().setSourceLanguage(src).setTargetLanguage(code).build()
                    )
                }
                while (src !in ready) {
                    status = "Đang tải gói ngôn ngữ…"
                    try {
                        await(client.downloadModelIfNeeded(DownloadConditions.Builder().build()))
                        ready += src
                        status = ""
                    } catch (e: Exception) {
                        status = "Không tải được gói ngôn ngữ, cần mạng. Đang thử lại…"
                        delay(15_000)
                    }
                }
                try {
                    val out = await(client.translate(text))
                    cache[text] = out
                    dirty = true
                    val now = System.currentTimeMillis()
                    if (now - lastSave > 3000) {
                        lastSave = now
                        saveCache(code)
                    }
                } catch (_: Exception) {
                    // Leave the original text; it is tried again next launch.
                }
                pending.remove(text)
            }
        } finally {
            ticker.cancel()
            saveCache(code)
            clients.values.forEach { runCatching { it.close() } }
        }
    }

    private fun prefs() = app.getSharedPreferences("i18n", Context.MODE_PRIVATE)

    private fun loadCache(code: String) {
        runCatching {
            val raw = prefs().getString("cache_$code", null) ?: return
            val o = JSONObject(raw)
            o.keys().forEach { cache[it] = o.getString(it) }
        }
    }

    private fun saveCache(code: String) {
        runCatching {
            val o = JSONObject()
            cache.forEach { (k, v) -> o.put(k, v) }
            prefs().edit().putString("cache_$code", o.toString()).apply()
        }
    }

    private suspend fun <T> await(task: com.google.android.gms.tasks.Task<T>): T =
        suspendCancellableCoroutine { cont ->
            task.addOnSuccessListener { cont.resume(it) }
            task.addOnFailureListener { cont.resumeWithException(it) }
        }
}
