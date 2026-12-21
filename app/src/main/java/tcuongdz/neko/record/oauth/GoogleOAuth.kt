package tcuongdz.neko.record.oauth

import android.util.Base64
import kotlinx.coroutines.Dispatchers
import tcuongdz.neko.record.BuildConfig
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Google OAuth 2.0 for installed apps: authorization code flow with PKCE.
 * The redirect comes back to a small server on 127.0.0.1 (loopback).
 */
object GoogleOAuth {

    // Embedded Desktop OAuth client (loopback redirect http://localhost).
    // End users do not need to create or load a client_secret.json file.
    const val DEFAULT_CLIENT_ID = "543754595532-b2tce0t1afsji2oc4cllu03020eqods6.apps.googleusercontent.com"

    // Filled from GOOGLE_CLIENT_SECRET (CI) or local.properties. It is never
    // written in the source tree.
    val DEFAULT_CLIENT_SECRET: String get() = BuildConfig.GOOGLE_CLIENT_SECRET

    const val SCOPE = "https://www.googleapis.com/auth/youtube"

    private const val AUTH_ENDPOINT = "https://accounts.google.com/o/oauth2/v2/auth"
    private const val TOKEN_ENDPOINT = "https://oauth2.googleapis.com/token"

    data class Tokens(
        val accessToken: String?,
        val refreshToken: String?,
        val expiresIn: Long,
        val error: String?
    )

    private fun randomBase64(bytesCount: Int): String {
        val bytes = ByteArray(bytesCount)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    fun newVerifier(): String = randomBase64(48)

    fun newState(): String = randomBase64(16)

    fun challenge(verifier: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
        return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
    }

    fun authUrl(clientId: String, redirectUri: String, verifier: String, state: String): String {
        fun enc(v: String) = URLEncoder.encode(v, "UTF-8")
        return AUTH_ENDPOINT +
            "?client_id=${enc(clientId)}" +
            "&redirect_uri=${enc(redirectUri)}" +
            "&response_type=code" +
            "&scope=${enc(SCOPE)}" +
            "&access_type=offline" +
            "&prompt=consent" +
            "&include_granted_scopes=true" +
            "&code_challenge=${enc(challenge(verifier))}" +
            "&code_challenge_method=S256" +
            "&state=${enc(state)}"
    }

    suspend fun exchangeCode(
        http: OkHttpClient,
        clientId: String,
        clientSecret: String,
        redirectUri: String,
        code: String,
        verifier: String
    ): Tokens = withContext(Dispatchers.IO) {
        val form = FormBody.Builder()
            .add("code", code)
            .add("client_id", clientId)
        if (clientSecret.isNotBlank()) form.add("client_secret", clientSecret)
        form.add("redirect_uri", redirectUri)
            .add("grant_type", "authorization_code")
            .add("code_verifier", verifier)
        post(http, form.build())
    }

    suspend fun refresh(
        http: OkHttpClient,
        clientId: String,
        clientSecret: String,
        refreshToken: String
    ): Tokens = withContext(Dispatchers.IO) {
        val form = FormBody.Builder()
            .add("client_id", clientId)
        if (clientSecret.isNotBlank()) form.add("client_secret", clientSecret)
        form.add("refresh_token", refreshToken)
            .add("grant_type", "refresh_token")
        post(http, form.build())
    }

    private fun post(http: OkHttpClient, form: FormBody): Tokens {
        val request = Request.Builder().url(TOKEN_ENDPOINT).post(form).build()
        return http.newCall(request).execute().use { resp ->
            val text = resp.body?.string().orEmpty()
            val json = runCatching { JSONObject(text) }.getOrNull()
            if (!resp.isSuccessful || json == null) {
                return Tokens(null, null, 0, json?.optString("error_description") ?: "HTTP ${resp.code}")
            }
            Tokens(
                accessToken = json.optString("access_token").takeIf { it.isNotBlank() },
                refreshToken = json.optString("refresh_token").takeIf { it.isNotBlank() },
                expiresIn = json.optLong("expires_in", 3600),
                error = json.optString("error").takeIf { it.isNotBlank() && it != "null" }
            )
        }
    }
}
