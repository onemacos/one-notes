package com.example.applenotes.auth

import android.util.Log
import android.webkit.CookieManager
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.request
import io.ktor.http.HttpHeaders

/**
 * The WebView's cookie jar is the single source of truth for iCloud auth.
 *
 * Sign-in happens in our WebView; afterwards every native request reads the
 * jar *live* ([cookieHeader]) and writes back any `Set-Cookie` iCloud returns
 * ([absorb]). iCloud rotates X-APPLE-WEBAUTH-TOKEN and friends on
 * /validate and CloudKit responses — previously we froze the header at
 * sign-in and dropped the rotations, so the session silently went stale and
 * the user got bounced back to login.
 */
/** Where cookies live. Production = the WebView jar; tests swap in memory. */
interface CookieStore {
    fun getCookie(url: String): String?
    fun setCookie(url: String, rawSetCookie: String)
    fun flush()
    fun clear()
}

object WebViewCookieStore : CookieStore {
    override fun getCookie(url: String): String? = CookieManager.getInstance().getCookie(url)
    override fun setCookie(url: String, rawSetCookie: String) = CookieManager.getInstance().setCookie(url, rawSetCookie)
    override fun flush() = CookieManager.getInstance().flush()
    override fun clear() {
        val mgr = CookieManager.getInstance()
        mgr.removeAllCookies(null)
        mgr.flush()
    }
}

class CookieReader {
    fun cookieHeader(): String? = store.getCookie(ICLOUD_ORIGIN)?.takeIf { it.isNotBlank() }

    fun cookieMap(): Map<String, String> {
        val header = cookieHeader() ?: return emptyMap()
        return header.split(";").mapNotNull { part ->
            val trimmed = part.trim()
            val eq = trimmed.indexOf('=')
            if (eq <= 0) null else trimmed.substring(0, eq) to trimmed.substring(eq + 1)
        }.toMap()
    }

    fun hasAuthToken(): Boolean = AUTH_TOKEN in cookieMap()

    /** Store raw Set-Cookie headers from [response] into the WebView jar. */
    fun absorb(response: HttpResponse) {
        val raws = response.headers.getAll(HttpHeaders.SetCookie).orEmpty()
        if (raws.isEmpty()) return
        val url = response.request.url.toString()
        for (raw in raws) {
            // Pass the header through verbatim: Apple's token values contain
            // quotes/colons that a parse → re-render round trip can mangle.
            store.setCookie(url, raw)
        }
        store.flush()
        Log.i("AppleNotesAuth", "absorbed ${raws.size} Set-Cookie from ${response.request.url.host}: " +
            raws.joinToString { it.substringBefore('=') })
    }

    fun flush() = store.flush()

    fun clearAuthCookies() = store.clear()

    companion object {
        /** Replaced in tests with an in-memory store. */
        @Volatile var store: CookieStore = WebViewCookieStore

        const val ICLOUD_ORIGIN = "https://www.icloud.com"
        const val AUTH_TOKEN = "X-APPLE-WEBAUTH-TOKEN"
    }
}

/** iCloud says the web session is no longer valid — the user must sign in again. */
class SessionExpiredException(message: String) : Exception(message)
