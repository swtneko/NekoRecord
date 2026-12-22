package tcuongdz.neko.record.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.Json

/** Keeps the settings in SharedPreferences as one JSON string. */
class SettingsRepository(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        decodeDefaults = true
    }

    private val _state = MutableStateFlow(load())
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
        val raw = prefs.getString(KEY, null) ?: return Settings()
        return runCatching { json.decodeFromString(Settings.serializer(), raw) }.getOrElse { Settings() }
    }

    /** Small key/value store used by the OAuth flow. */
    fun putString(key: String, value: String?) {
        prefs.edit().putString(key, value).commit()
    }

    fun getString(key: String): String? = prefs.getString(key, null)

    companion object {
        private const val KEY = "settings_v1"
        const val OAUTH_VERIFIER = "oauth_verifier"
        const val OAUTH_STATE = "oauth_state"
        const val YT_BROADCAST_ID = "yt_broadcast_id"
        const val YT_BROADCAST_STREAM_ID = "yt_broadcast_stream_id"
    }
}
