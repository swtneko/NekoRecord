package tcuongdz.neko.record.oauth

import android.content.Intent
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeout

/** Coordinates the browser redirect back into the app during Google sign-in. */
object OAuthRedirect {

    @Volatile
    private var pending: CompletableDeferred<Map<String, String>>? = null

    fun start(): CompletableDeferred<Map<String, String>> {
        val deferred = CompletableDeferred<Map<String, String>>()
        pending = deferred
        return deferred
    }

    /** Returns true if this intent is the OAuth redirect and it was delivered. */
    fun deliver(intent: Intent?): Boolean {
        val uri = intent?.data ?: return false
        if (uri.scheme != REDIRECT_SCHEME || uri.host != REDIRECT_HOST) return false
        val params = uri.queryParameterNames.associateWith { uri.getQueryParameter(it).orEmpty() }
        pending?.complete(params)
        pending = null
        return true
    }

    fun cancel() {
        pending?.cancel()
        pending = null
    }

    suspend fun await(timeoutMs: Long): Map<String, String>? {
        val deferred = pending ?: return null
        return try {
            withTimeout(timeoutMs) { deferred.await() }
        } catch (t: Throwable) {
            null
        }
    }

    const val REDIRECT_URI = "tcuongdz.neko.record://oauth2redirect"
    private const val REDIRECT_SCHEME = "tcuongdz.neko.record"
    private const val REDIRECT_HOST = "oauth2redirect"
}