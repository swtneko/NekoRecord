package tcuongdz.neko.record.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json
import tcuongdz.neko.record.util.DisplayInfoReader

/** Keeps the settings in SharedPreferences as one JSON string. */
class SettingsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
    }

    // One shared state for the whole process, so the app, the monitor service and
    // the remote web page always see the same settings.
    private val _state: MutableStateFlow<Settings> = synchronized(Companion) {
        shared ?: MutableStateFlow(load()).also { shared = it }
    }
    val state: StateFlow<Settings> = _state

    val current: Settings get() = _state.value

    fun update(block: (Settings) -> Settings) {
        val next = block(_state.value)
        // Use commit() (synchronous) so the change reaches disk before the app
        // can be killed by the system. apply() queues an async write that can be
        // lost when the process dies right after editing.
        prefs.edit().putString(KEY, json.encodeToString(Settings.serializer(), next)).commit()
        _state.value = next
    }

    private fun load(): Settings {
        val raw = prefs.getString(KEY, null) ?: return defaultSettings()
        // The Neko Archive theme no longer exists. A saved pick falls back to
        // Cute, so the whole settings file still loads.
        val migrated = raw.replace("\"appTheme\":\"ARCHIVE\"", "\"appTheme\":\"CUTE\"")
        return runCatching { json.decodeFromString(Settings.serializer(), migrated) }
            .getOrElse { defaultSettings() }
    }

    /** First run: the default 1080p frame takes the ratio of this phone screen. */
    private fun defaultSettings(): Settings {
        val ratio = DisplayInfoReader.read(appContext).aspectRatio
        return Settings(
            recordQuality = QualitySettings().fittedTo(ratio),
            streamQuality = QualitySettings().fittedTo(ratio)
        )
    }

    /** Small key/value store used by the OAuth flow. */
    fun putString(key: String, value: String?) {
        prefs.edit().putString(key, value).commit()
    }

    fun getString(key: String): String? = prefs.getString(key, null)

    companion object {
        @Volatile private var shared: MutableStateFlow<Settings>? = null
        private const val KEY = "settings_v1"
        const val OAUTH_VERIFIER = "oauth_verifier"
        const val OAUTH_STATE = "oauth_state"
        const val YT_BROADCAST_ID = "yt_broadcast_id"
        const val YT_BROADCAST_STREAM_ID = "yt_broadcast_stream_id"
    }
}
